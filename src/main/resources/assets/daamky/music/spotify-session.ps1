param([switch]$Once, [switch]$Artwork, [string]$MediaAction, [string]$SourceId, [long]$PositionMs = 0)
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType=WindowsRuntime]
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType=WindowsRuntime]
$awaitMethod = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.IsGenericMethod -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' } | Select-Object -First 1
function Await-Media($operation, [Type]$resultType) {
    $task = $awaitMethod.MakeGenericMethod($resultType).Invoke($null, @($operation))
    if (-not $task.Wait(3000)) { throw 'Media request timed out' }
    return $task.Result
}
try {
    $manager = Await-Media ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
    if ($MediaAction) {
        $controlled = $manager.GetSessions() | Where-Object { $_.SourceAppUserModelId -eq $SourceId } | Select-Object -First 1
        if ($null -ne $controlled) {
            $operation = switch ($MediaAction) {
                'toggle' { $controlled.TryTogglePlayPauseAsync() }
                'next' { $controlled.TrySkipNextAsync() }
                'previous' { $controlled.TrySkipPreviousAsync() }
                'seek' { $controlled.TryChangePlaybackPositionAsync([long]($PositionMs * 10000)) }
                default { throw 'Unknown media action' }
            }
            $null = Await-Media $operation ([bool])
        }
        exit
    }
    $lastArtworkKey = ''
    $lastArtwork = ''
    $observedCaption = ''
    $confirmedCaption = ''
    $captionSince = [DateTimeOffset]::MinValue
    $captionTrack = ''
    $nextArtworkRetry = [DateTimeOffset]::MinValue
    do {
        try {
            $current = $manager.GetCurrentSession()
            $session = $manager.GetSessions() | Sort-Object @{Expression={ $_.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing' };Descending=$true}, @{Expression={ $_.GetTimelineProperties().LastUpdatedTime };Descending=$true}, @{Expression={ $null -ne $current -and $_.SourceAppUserModelId -eq $current.SourceAppUserModelId };Descending=$true} | Select-Object -First 1
            if ($null -eq $session) { $result = @{status='no_player'} }
            else {
                $media = Await-Media ($session.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
                $timeline = $session.GetTimelineProperties()
                $playing = $session.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'
                $sampled = [DateTimeOffset]::Now
                $position = $timeline.Position.TotalMilliseconds
                if ($playing) { $position += [Math]::Max(0, ($sampled - $timeline.LastUpdatedTime).TotalMilliseconds) }
                $duration = $timeline.EndTime.TotalMilliseconds
                if ($duration -gt 0) { $position = [Math]::Min($position, $duration) }
                $title = $media.Title
                $artist = $media.Artist
                if ([string]::IsNullOrWhiteSpace($artist)) { $artist = $media.AlbumArtist }
                $album = $media.AlbumTitle
                $metadataMatches = $true
                if ($session.SourceAppUserModelId -match '(?i)spotify') {
                    $caption = Get-Process -Name Spotify -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -match '^(.+?) - (.+)$' } | Select-Object -First 1 -ExpandProperty MainWindowTitle
                    if ($caption -ne $observedCaption) {
                        $observedCaption = $caption
                        $captionSince = $sampled
                        $confirmedCaption = ''
                    } elseif (($sampled - $captionSince).TotalMilliseconds -ge 300) { $confirmedCaption = $caption }
                    if ($confirmedCaption -match '^(.+?) - (.+)$') {
                        $captionArtist = $Matches[1].Trim()
                        $captionTitle = $Matches[2].Trim()
                        if ($captionTitle -ne $title -or [string]::IsNullOrWhiteSpace($artist)) {
                            # Spotify can keep publishing the previous SMTC track. Do not attach its artwork/timeline to the new title.
                            $metadataMatches = $false
                            if ($captionTrack -ne $confirmedCaption) {
                                $captionTrack = $confirmedCaption
                            }
                            $artist = $captionArtist
                            $title = $captionTitle
                            $album = ''
                            $duration = 0
                            $position = 0
                        } else { $captionTrack = '' }
                    }
                } else {
                    $observedCaption = ''
                    $confirmedCaption = ''
                    $captionTrack = ''
                }
                if ([string]::IsNullOrWhiteSpace($title)) { $result = @{status='metadata_pending'} }
                else { $result = @{status='ok'; title=$title; artist=$artist; album=$album; duration=$duration; position=$position; sampled=$sampled.ToUnixTimeMilliseconds(); playing=$playing; timingValid=$metadataMatches; source=$session.SourceAppUserModelId} }
            }
            if ($Artwork -and $result.status -eq 'ok') {
                $artKey = "$($result.source)|$($result.title)|$($result.artist)"
                if ($artKey -ne $lastArtworkKey -or [DateTimeOffset]::Now -ge $nextArtworkRetry) {
                    $trackChanged = $artKey -ne $lastArtworkKey
                    if ($trackChanged) { $result.cover = ''; $lastArtwork = '' }
                    $artworkValue = ''
                    try {
                        if ($metadataMatches -and $null -ne $media.Thumbnail) {
                            $null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType=WindowsRuntime]
                            $null = [Windows.Storage.Streams.DataReader, Windows.Storage.Streams, ContentType=WindowsRuntime]
                            $artStream = Await-Media ($media.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
                            $null = [Windows.Storage.Streams.IRandomAccessStream, Windows.Storage.Streams, ContentType=WindowsRuntime]
                            $streamType = [Windows.Storage.Streams.IRandomAccessStream]
                            $artSize = $streamType.GetProperty('Size').GetValue($artStream)
                            if ($artSize -gt 0 -and $artSize -le 2097152) {
                                $inputStream = $streamType.GetMethod('GetInputStreamAt').Invoke($artStream, @([uint64]0))
                                $artReader = [Windows.Storage.Streams.DataReader]::new($inputStream)
                                try {
                                    $null = Await-Media ($artReader.LoadAsync([uint32]$artSize)) ([uint32])
                                    $artBytes = New-Object byte[] ([int]$artSize)
                                    $artReader.ReadBytes($artBytes)
                                    $artworkValue = [Convert]::ToBase64String($artBytes)
                                } finally { ([System.IDisposable]$artReader).Dispose() }
                            }

                        }
                    } catch {}
                    $lastArtworkKey = $artKey
                    if (-not [string]::IsNullOrEmpty($artworkValue) -and $artworkValue -ne $lastArtwork) {
                        $result.cover = $artworkValue
                        $lastArtwork = $artworkValue
                    }
                    $nextArtworkRetry = [DateTimeOffset]::Now.AddSeconds(2)
                }
            }
            [Console]::WriteLine(($result | ConvertTo-Json -Compress))
        } catch { [Console]::WriteLine('{"status":"media_error"}') }
        if (-not $Once) { Start-Sleep -Milliseconds 200 }
    } while (-not $Once)
} catch { [Console]::WriteLine('{"status":"unsupported"}') }
