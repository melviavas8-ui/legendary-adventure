param([Parameter(Mandatory=$true)][string]$Reports)
$ErrorActionPreference = 'Stop'
# Only explicit manifests created for confirmed, terminated crash sessions are read.
# Never enumerate the report folder: legacy errors and old reports stay local.
$state = Join-Path $Reports '.upload'
$queue = Join-Path $state 'queue'
$guard = $null
$client = $null
$work = $null
function Save-State([string]$Path, [string]$Value) {
    $temporary = $Path + '.tmp'
    [System.IO.File]::WriteAllText($temporary, $Value, (New-Object System.Text.UTF8Encoding($false)))
    Move-Item -LiteralPath $temporary -Destination $Path -Force
}
try {
    if (!(Test-Path -LiteralPath $queue -PathType Container)) { exit }
    foreach ($path in @($Reports, $state, $queue)) {
        if ((Get-Item -LiteralPath $path -Force).Attributes -band [System.IO.FileAttributes]::ReparsePoint) { exit }
    }
    try { $guard = [System.IO.File]::Open((Join-Path $state 'upload.lock'), 'OpenOrCreate', 'ReadWrite', 'None') }
    catch { exit } # Another observer is already draining this queue.
    $queueFiles = @(Get-ChildItem -LiteralPath $queue -File -Filter '*.txt' | Where-Object {
        !($_.Attributes -band [System.IO.FileAttributes]::ReparsePoint)
    })
    if ($queueFiles.Count -eq 0) { exit }
    $manifests = @{}
    $selected = @{}
    $completed = @{}
    foreach ($manifest in $queueFiles) {
        $content = [System.IO.File]::ReadAllText($manifest.FullName)
        $names = @($content.Split([char]10) | ForEach-Object { $_.Trim() } | Where-Object { $_ })
        $valid = $names.Count -gt 0
        foreach ($name in $names) {
            if ([System.IO.Path]::GetFileName($name) -ne $name -or $name -notlike 'crash-*.txt' -or $name.Contains(':') -or $name.Contains('/') -or $name.Contains('\')) {
                $valid = $false; continue
            }
            $path = Join-Path $Reports $name
            if (!(Test-Path -LiteralPath $path -PathType Leaf)) { $valid = $false; continue }
            $file = Get-Item -LiteralPath $path -Force
            if ($file.Attributes -band [System.IO.FileAttributes]::ReparsePoint) { $valid = $false; continue }
            $selected[$name] = $file
        }
        $manifests[$manifest.FullName] = @{ Names = $names; Valid = $valid; Content = $content }
    }
    $destination = [System.IO.File]::ReadAllText((Join-Path $state 'webhook.txt')).Trim()
    $uri = [Uri]$destination
    if ($uri.Scheme -ne 'https' -and !($uri.IsLoopback -and $uri.Scheme -eq 'http')) { throw 'Invalid transport' }
    Add-Type -AssemblyName System.Net.Http
    Add-Type -AssemblyName System.IO.Compression
    [System.Net.ServicePointManager]::SecurityProtocol = [System.Net.SecurityProtocolType]::Tls12
    $sha = [System.Security.Cryptography.SHA256]::Create()
    try { $destinationKey = [BitConverter]::ToString($sha.ComputeHash([System.Text.Encoding]::UTF8.GetBytes($destination))).Replace('-', '') }
    finally { $sha.Dispose() }
    $receipts = Join-Path $state $destinationKey.Substring(0, 16)
    [void][System.IO.Directory]::CreateDirectory($receipts)
    $work = Join-Path $state ('work-' + [Guid]::NewGuid().ToString('N'))
    [void][System.IO.Directory]::CreateDirectory($work)
    $handler = New-Object System.Net.Http.HttpClientHandler
    $handler.AllowAutoRedirect = $false
    $client = New-Object System.Net.Http.HttpClient($handler)
    $client.Timeout = [TimeSpan]::FromSeconds(30)
    $client.DefaultRequestHeaders.UserAgent.ParseAdd('DiscordBot (https://daamkydlc.fun, 1.0)')
    $endpoint = $destination + $(if ($uri.Query) { '&wait=true' } else { '?wait=true' })
    $limit = 8 * 1024 * 1024
    $allSent = $true
    $stopSending = $false
    $files = @($selected.Values | Sort-Object Name)
    foreach ($file in $files) {
        if ($stopSending) { break }
        $archive = Join-Path $work 'report.zip'
        $source = $null; $zipStream = $null; $zip = $null
        try {
            # Deny writes while hashing and archiving so a receipt describes exactly what was sent.
            $source = [System.IO.File]::Open($file.FullName, 'Open', 'Read', 'Read')
            $sha = [System.Security.Cryptography.SHA256]::Create()
            try {
                $hash = [BitConverter]::ToString($sha.ComputeHash($source)).Replace('-', '')
                $nameHash = [BitConverter]::ToString($sha.ComputeHash([System.Text.Encoding]::UTF8.GetBytes($file.Name))).Replace('-', '')
            } finally { $sha.Dispose() }
            $receipt = Join-Path $receipts ($nameHash.Substring(0, 16) + '-' + $hash.Substring(0, 32))
            if (Test-Path -LiteralPath ($receipt + '.sent')) { $completed[$file.Name] = $true; continue }
            $source.Position = 0
            $zipStream = [System.IO.File]::Open($archive, 'Create', 'ReadWrite', 'None')
            $zip = New-Object System.IO.Compression.ZipArchive($zipStream, [System.IO.Compression.ZipArchiveMode]::Create, $true)
            $entry = $zip.CreateEntry($file.Name, [System.IO.Compression.CompressionLevel]::Optimal)
            # Stable ZIP bytes let a retry resume acknowledged parts safely.
            $entry.LastWriteTime = [DateTimeOffset]::new(1980, 1, 1, 0, 0, 0, [TimeSpan]::Zero)
            $entryStream = $entry.Open()
            try { $source.CopyTo($entryStream) } finally { $entryStream.Dispose() }
        } catch {
            $allSent = $false
            continue
        } finally {
            if ($zip) { $zip.Dispose() }
            if ($zipStream) { $zipStream.Dispose() }
            if ($source) { $source.Dispose() }
        }
        $archiveReader = [System.IO.File]::OpenRead($archive)
        try {
            $parts = [int][Math]::Ceiling($archiveReader.Length / [double]$limit)
            $fileSent = $true
            for ($part = 1; $part -le $parts; $part++) {
                $partReceipt = $receipt + '.part-' + $part
                if (Test-Path -LiteralPath $partReceipt) {
                    $archiveReader.Position = [Math]::Min($archiveReader.Length, [long]$part * $limit)
                    continue
                }
                $bytes = New-Object byte[] ([int][Math]::Min($limit, $archiveReader.Length - $archiveReader.Position))
                $offset = 0
                while ($offset -lt $bytes.Length) {
                    $read = $archiveReader.Read($bytes, $offset, $bytes.Length - $offset)
                    if ($read -eq 0) { throw 'Incomplete archive' }
                    $offset += $read
                }
                $filename = $file.BaseName + '.zip'
                if ($parts -gt 1) { $filename += '.' + $part.ToString('000') }
                $sent = $false
                for ($attempt = 0; $attempt -lt 4; $attempt++) {
                    $multipart = New-Object System.Net.Http.MultipartFormDataContent
                    $response = $null
                    $delay = [Math]::Pow(2, $attempt)
                    try {
                        $description = 'Daamky crash diagnostics: ' + $file.Name
                        if ($parts -gt 1) { $description += ' (ZIP part ' + $part + '/' + $parts + '; join parts in order before extracting)' }
                        $payload = @{ content = $description; allowed_mentions = @{ parse = @() } } | ConvertTo-Json -Compress -Depth 4
                        $multipart.Add((New-Object System.Net.Http.StringContent($payload, [System.Text.Encoding]::UTF8, 'application/json')), 'payload_json')
                        $attachment = New-Object System.Net.Http.ByteArrayContent(,$bytes)
                        $attachment.Headers.ContentType = New-Object System.Net.Http.Headers.MediaTypeHeaderValue('application/octet-stream')
                        $multipart.Add($attachment, 'files[0]', $filename)
                        $response = $client.PostAsync($endpoint, $multipart).GetAwaiter().GetResult()
                        $status = [int]$response.StatusCode
                        if ($status -ge 200 -and $status -lt 300) { $sent = $true; break }
                        if ($status -eq 429) {
                            try {
                                $body = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult() | ConvertFrom-Json
                                if ($body.retry_after) { $delay = [Math]::Max($delay, [double]$body.retry_after) }
                            } catch {}
                            if ($response.Headers.RetryAfter -and $response.Headers.RetryAfter.Delta) {
                                $delay = [Math]::Max($delay, $response.Headers.RetryAfter.Delta.TotalSeconds)
                            }
                            if ($delay -gt 60) { $stopSending = $true; break }
                        } elseif ($status -lt 500) {
                            # Invalid/deleted destinations must not be hammered with every file.
                            $stopSending = $true; break
                        }
                    } catch {
                        # Do not log exception messages: HTTP exceptions can contain the webhook token.
                    } finally {
                        if ($response) { $response.Dispose() }
                        $multipart.Dispose()
                    }
                    if ($attempt -lt 3) { Start-Sleep -Milliseconds ([int]($delay * 1000)) }
                }
                if (!$sent) { $fileSent = $false; $stopSending = $true; break }
                Save-State $partReceipt 'acknowledged'
            }
            if ($fileSent) {
                Save-State ($receipt + '.sent') ([DateTime]::UtcNow.ToString('o'))
                $completed[$file.Name] = $true
            }
            else { $allSent = $false }
        } finally { $archiveReader.Dispose() }
    }
    foreach ($manifestPath in $manifests.Keys) {
        $manifest = $manifests[$manifestPath]
        $done = $manifest.Valid
        foreach ($name in $manifest.Names) { if (!$completed.ContainsKey($name)) { $done = $false } }
        if ($done -and [System.IO.File]::ReadAllText($manifestPath) -eq $manifest.Content) {
            Remove-Item -LiteralPath $manifestPath -Force
        }
    }
    $allSent = @(Get-ChildItem -LiteralPath $queue -File -Filter '*.txt').Count -eq 0
    [System.IO.File]::WriteAllText((Join-Path $state 'status.txt'), $(if ($allSent -and !$stopSending) { 'Uploaded successfully' } else { 'Pending retry; local reports retained' }))
} catch {
    # Keep manifests and all original reports; retry only after another confirmed crash.
    try { [System.IO.File]::WriteAllText((Join-Path $state 'status.txt'), ('Pending retry; uploader could not complete (' + $_.Exception.GetType().Name + ')')) } catch {}
} finally {
    if ($client) { $client.Dispose() }
    if ($work -and [System.IO.Directory]::Exists($work)) {
        # $work is created above as a direct child of the fixed uploader directory.
        $expected = [System.IO.Path]::GetFullPath($state) + [System.IO.Path]::DirectorySeparatorChar
        if ([System.IO.Path]::GetFullPath($work).StartsWith($expected, [StringComparison]::OrdinalIgnoreCase)) {
            try { [System.IO.Directory]::Delete($work, $true) } catch {}
        }
    }
    if ($guard) { $guard.Dispose() }
}
