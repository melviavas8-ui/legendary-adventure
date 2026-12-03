package klodovka.klaifmvp.diagnostic;

import com.sun.management.HotSpotDiagnosticMXBean;
import com.sun.management.VMOption;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.RandomAccessFile;
import java.io.StringWriter;
import java.lang.ProcessBuilder.Redirect;
import java.lang.Thread.UncaughtExceptionHandler;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class CrashDiagnostics {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss.SSS").withZone(ZoneOffset.UTC);

    private static final ThreadLocal<Boolean> WRITING = ThreadLocal.withInitial(() -> false);

    private static volatile boolean fatal;

    private static final Map<Throwable, Boolean> REPORTED = Collections.synchronizedMap(new WeakHashMap<>());

    private static volatile Thread gameThread;

    private static final Map<Throwable, Boolean> ERRORS_SEEN = Collections.synchronizedMap(new WeakHashMap<>());

    private static final LinkedHashMap<String, Long> RECENT_ERRORS = new LinkedHashMap<>();

    private static final ScheduledExecutorService WRITER = Executors.newSingleThreadScheduledExecutor(var0 -> {
        Thread var1 = new Thread(var0, "Daamky Crash Diagnostics");
        var1.setDaemon(true);
        return var1;
    });

    private static volatile String phase = "Fabric pre-launch";

    private static volatile String clientState = "Minecraft is not initialized yet.";

    private static volatile String nativeStatus = "not configured";

    private static volatile Path session;

    private static volatile String watcherStatus = "not started";

    private static volatile String platform = "";

    private static volatile Path directory;

    private static volatile boolean clean;

    private static byte[] emergencyMemory = new byte[131072];

    public static void gameThread(Thread gameThread2) {
        gameThread = gameThread2;
    }

    private static String threads() {
        StringBuilder textBuilder = new StringBuilder();
        Thread.getAllStackTraces().forEach((thread, stackTraceElements) -> {
            textBuilder.append('\n').append(thread.getName()).append(" [").append(thread.getState()).append("]\n");
            for (StackTraceElement stackTraceElement : stackTraceElements) {
                textBuilder.append("  at ").append(stackTraceElement).append('\n');
            }
        });
        return textBuilder.toString();
    }

    private CrashDiagnostics() {
    }

    public static void recordError(Throwable failure, String var1) {
        if (directory != null && !clean && !isWriting()) {
            if (failure == null || ERRORS_SEEN.put(failure, true) == null) {
                String var2 = var1 + (failure == null ? "" : failure.getClass().getName() + ":" + failure.getMessage());
                if (failure != null && failure.getStackTrace().length > 0) {
                    var2 = var2 + failure.getStackTrace()[0];
                }
                synchronized (RECENT_ERRORS) {
                    long var4 = System.nanoTime();
                    Long var6 = RECENT_ERRORS.get(var2);
                    if (var6 != null && var4 - var6 < TimeUnit.MINUTES.toNanos(1L)) {
                        return;
                    }
                    RECENT_ERRORS.put((String) var2, var4);
                    if (RECENT_ERRORS.size() > 256) {
                        RECENT_ERRORS.remove(RECENT_ERRORS.keySet().iterator().next());
                    }
                }
                StringWriter stringWriter = new StringWriter();
                if (failure != null) {
                    failure.printStackTrace(new PrintWriter(stringWriter));
                }
                CrashLogBuffer.append("Recovered error: " + var1 + "\n", stringWriter.toString());
            }
        }
    }

    public static synchronized void install(Path path) {
        if (directory == null) {
            try {
                directory = path.toAbsolutePath().normalize().resolve("daamky-crash");
                Files.createDirectories(directory.resolve(".sessions"));
                CrashUploadQueue.prepare(directory);
                recoverPreviousSessions();
                gameThread = Thread.currentThread();
                long var1 = ProcessHandle.current().pid();
                session = directory.resolve(".sessions").resolve(var1 + "-" + UUID.randomUUID());
                Files.createDirectories(session);
                Files.writeString(session.resolve("pid.txt"), Long.toString(var1));
                Files.writeString(session.resolve("start.txt"), ProcessHandle.current()
                    .info()
                    .startInstant()
                    .orElse(Instant.now())
                    .toString());
                Path path2 = directory.resolve("native-" + var1 + "-" + UUID.randomUUID() + ".txt");
                Files.writeString(session.resolve("native-path.txt"), path2.toString());
                LinkedHashSet<String> set = new LinkedHashSet();
                set.add(path.toAbsolutePath().resolve("hs_err_pid" + var1 + ".log").toString());
                set.add(Path.of(System.getProperty("user.dir")).resolve("hs_err_pid" + var1 + ".log").toString());
                set.add(Path.of(System.getProperty("java.io.tmpdir")).resolve("hs_err_pid" + var1 + ".log").toString());
                try {
                    HotSpotDiagnosticMXBean platformMXBean = ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class);
                    VMOption vMOption = platformMXBean.getVMOption("ErrorFile");
                    if (vMOption.isWriteable()) {
                        platformMXBean.setVMOption("ErrorFile", path2.toString());
                    }
                    String var7 = platformMXBean.getVMOption("ErrorFile").getValue();
                    if (!var7.isBlank()) {
                        set.add(new File(var7.replace("%p", Long.toString(var1))).getAbsolutePath());
                    }
                    nativeStatus = "JVM ErrorFile: " + (var7.isBlank() ? "default hs_err_pid" + var1 + ".log" : var7) + "; native dump will be copied by the observer";
                } catch (Throwable failure) {
                    nativeStatus = "JVM ErrorFile unavailable: " + failure;
                }
                Files.write(session.resolve("native-candidates.txt"), set, StandardCharsets.UTF_8);
                UncaughtExceptionHandler defaultUncaughtExceptionHandler = Thread.getDefaultUncaughtExceptionHandler();
                Thread.setDefaultUncaughtExceptionHandler((thread, failure2) -> {
                    if (thread == gameThread) {
                        recordUncaughtGameThread(failure2, thread);
                    } else {
                        recordError(failure2, "Uncaught worker exception in " + thread.getName());
                    }
                    if (defaultUncaughtExceptionHandler != null) {
                        defaultUncaughtExceptionHandler.uncaughtException(thread, failure2);
                    } else {
                        failure2.printStackTrace(System.err);
                    }
                });
                snapshot();
                startWatcher(path.toAbsolutePath().normalize(), path2);
                WRITER.scheduleWithFixedDelay(CrashDiagnostics::snapshot, 0L, 10L, TimeUnit.SECONDS);
            } catch (Throwable failure3) {
                System.err.println("Daamky crash diagnostics initialization failed: " + failure3);
            }
        }
    }

    private static void recoverPreviousSessions() throws IOException {
        try (var stream = Files.list(directory.resolve(".sessions"))) {
            for (Path path : stream.filter(path2 -> Files.isDirectory(path2)).toList()) {
                if (!Files.exists(path.resolve("upload-queued.txt")) && !Files.exists(path.resolve("ignored.txt"))) {
                    try {
                        long var3 = Long.parseLong(Files.readString(path.resolve("pid.txt")).trim());
                        var optional = ProcessHandle.of(var3);
                        if (!optional.map(ProcessHandle::isAlive)
                            .orElse(false) || 
                            Files.exists(path.resolve("start.txt")) && 
                            !((ProcessHandle) optional.get()).info()
                            .startInstant()
                            .map(instant -> instant.toString()
                            .equals(readText(path.resolve("start.txt"))))
                            .orElse(true)) {
                            String var6 = previousNativeDump(path);
                            boolean var7 = Files.exists(path.resolve("crash-confirmed.txt"));
                            boolean var8 = Files.exists(path.resolve("uncaught.txt"));
                            if (var6 != null || var7 || var8 && !Files.exists(path.resolve("clean.txt"))) {
                                Path path3 = directory.resolve(readText(path.resolve("reported.txt"))).toAbsolutePath().normalize();
                                if (var6 == null && 
                                    path3.getParent()
                                    .equals(directory) && 
                                    Files.isRegularFile(path3) && 
                                    path3.getFileName()
                                    .toString()
                                    .startsWith("crash-")) {
                                    CrashUploadQueue.queue(path, path3);
                                } else {
                                    Path path4 = path.resolve("recovery.claim");
                                    try {
                                        Files.createFile(path4);
                                    } catch (FileAlreadyExistsException failure) {
                                        continue;
                                    }
                                    Path path5 = directory.resolve("crash-recovered-" + DATE.format(Instant.now()) + "-" + UUID.randomUUID() + ".txt");
                                    String var12 = Files.exists(path.resolve("snapshot.txt")) ? Files.readString(path.resolve("snapshot.txt")) : "No snapshot available.";
                                    String var13 = var6 != null ? var6 : readText(path.resolve("uncaught.txt"));
                                    if (var7 && var13.isBlank()) {
                                        var13 = "Minecraft entered its fatal crash handler.";
                                    }
                                    String var14 = path3.getParent().equals(directory) && Files.isRegularFile(path3) ? readText(path3) : "";
                                    Files.writeString(path5, "=== DAAMKY CONFIRMED CRASH (recovered on next launch) ===\n" + var13 + "\n=== JAVA CRASH REPORT ===\n" + var14 + "\n=== LAST CLIENT SNAPSHOT ===\n" + var12 + "\n=== LAST SAVED LOG TAIL FROM THAT SESSION ===\n" + readText(path.resolve("last-log.txt")) + "\n=== LATEST.LOG TAIL AT RECOVERY ===\n" + logTail(directory.getParent()
                                        .resolve("logs/latest.log")));
                                    Files.writeString(path.resolve("reported.txt"), path5.toString());
                                    CrashUploadQueue.queue(path, path5);
                                }
                            } else {
                                Files.writeString(path.resolve("ignored.txt"), "No confirmed client crash; no report or upload.");
                            }
                        }
                    } catch (Throwable failure2) {
                    }
                }
            }
        }
    }

    public static void clientState(String clientState2) {
        clientState = clientState2;
    }

    private static void startWatcher(Path path, Path path2) {
        if (Boolean.getBoolean("daamky.crash.disableWatchdog")) {
            watcherStatus = "disabled by JVM property";
        } else if (!System.getProperty("os.name", "").startsWith("Windows")) {
            watcherStatus = "next-launch recovery (external observer is Windows only)";
        } else {
            try {
                Path path3 = session.resolve("watchdog.ps1");
                Files.writeString(path3, "param([string]$Game, [string]$Session, [long]$ParentId, [long]$ParentStart, [string]$NativeFile, [string]$UploadScript)\n$ErrorActionPreference = 'Stop'\nfunction Send-CrashReports([string]$Report) {\n    if ($UploadScript -and (Test-Path -LiteralPath $UploadScript -PathType Leaf)) {\n        try {\n            $reports = Join-Path $Game 'daamky-crash'\n            if ([System.IO.Path]::GetDirectoryName([System.IO.Path]::GetFullPath($Report)) -ne [System.IO.Path]::GetFullPath($reports)) { return }\n            if (!(Test-Path -LiteralPath (Join-Path $Session 'upload-queued.txt'))) {\n                $queue = Join-Path $reports '.upload/queue'\n                [void][System.IO.Directory]::CreateDirectory($queue)\n                $manifest = Join-Path $queue ((Split-Path -Leaf $Session) + '.txt')\n                [System.IO.File]::WriteAllText(($manifest + '.tmp'), [System.IO.Path]::GetFileName($Report))\n                Move-Item -LiteralPath ($manifest + '.tmp') -Destination $manifest -Force\n                [System.IO.File]::WriteAllText((Join-Path $Session 'upload-queued.txt'), $Report)\n            }\n            & $UploadScript -Reports $reports\n        } catch { } # Upload failure must not damage the local report.\n    }\n}\nfunction Test-NativeDump([string]$Path) {\n    $stream = $null\n    try {\n        $stream = [System.IO.File]::Open($Path, 'Open', 'Read', 'ReadWrite')\n        $bytes = New-Object byte[] ([int][Math]::Min($stream.Length, 8192))\n        $read = $stream.Read($bytes, 0, $bytes.Length)\n        $header = [System.Text.Encoding]::UTF8.GetString($bytes, 0, $read)\n        return $header.Contains('A fatal error has been detected by the Java Runtime Environment') -or $header.Contains('There is insufficient memory for the Java Runtime Environment to continue')\n    } catch { return $false } finally { if ($stream) { $stream.Dispose() } }\n}\n$exitCode = 'unavailable'\ntry {\n    $parent = [System.Diagnostics.Process]::GetProcessById($ParentId)\n    # Retain the Windows process handle while it is alive so ExitCode\n    # remains readable after termination in Windows PowerShell/.NET.\n    $null = $parent.Handle\n    $actualStart = ([DateTimeOffset]$parent.StartTime.ToUniversalTime()).ToUnixTimeMilliseconds()\n    if ([Math]::Abs($actualStart - $ParentStart) -gt 2000) { exit }\n    $parent.WaitForExit()\n    try { if ($null -ne $parent.ExitCode) { $exitCode = $parent.ExitCode } } catch {}\n} catch [System.ArgumentException] { }\nif (!(Test-NativeDump $NativeFile)) {\n    $candidates = Join-Path $Session 'native-candidates.txt'\n    if (Test-Path -LiteralPath $candidates) {\n        foreach ($candidate in [System.IO.File]::ReadAllLines($candidates)) {\n            if (Test-NativeDump $candidate) {\n                $modified = ([DateTimeOffset][System.IO.File]::GetLastWriteTimeUtc($candidate)).ToUnixTimeMilliseconds()\n                if ($modified -ge ($ParentStart - 2000)) {\n                    [System.IO.File]::Copy($candidate, $NativeFile, $true)\n                    break\n                }\n            }\n            if ($candidate.Contains('%t')) {\n                $found = Get-ChildItem -Path $candidate.Replace('%t', '*') -File -ErrorAction SilentlyContinue | Where-Object { Test-NativeDump $_.FullName } | Sort-Object LastWriteTime -Descending | Select-Object -First 1\n                if ($found -and (([DateTimeOffset]$found.LastWriteTimeUtc).ToUnixTimeMilliseconds() -ge ($ParentStart - 2000))) {\n                    [System.IO.File]::Copy($found.FullName, $NativeFile, $true); break\n                }\n            }\n        }\n    }\n}\n$nativeCrash = Test-NativeDump $NativeFile\nif ($nativeCrash) {\n    $modified = ([DateTimeOffset][System.IO.File]::GetLastWriteTimeUtc($NativeFile)).ToUnixTimeMilliseconds()\n    $nativeCrash = $modified -ge ($ParentStart - 2000)\n}\n$confirmed = Test-Path -LiteralPath (Join-Path $Session 'crash-confirmed.txt')\n$uncaught = Test-Path -LiteralPath (Join-Path $Session 'uncaught.txt')\n$clean = Test-Path -LiteralPath (Join-Path $Session 'clean.txt')\n# Keep evidence even when the VM exits without reaching a Java crash handler.\n# This is local session metadata, never a confirmed crash or upload request.\n$exitEvidence = @(\n    '=== DAAMKY PROCESS EXIT OBSERVATION (not a crash diagnosis) ==='\n    ('Time (UTC): ' + [DateTime]::UtcNow.ToString('o'))\n    ('PID: ' + $ParentId)\n    ('Exit code (signed decimal): ' + $exitCode)\n    ('Clean marker: ' + $clean)\n    ('Native dump: ' + $nativeCrash)\n    ('Crash handler marker: ' + $confirmed)\n    ('Uncaught exception marker: ' + $uncaught)\n    'Exit code alone does not identify the cause. See snapshot.txt and last-log.txt in this session.'\n)\n[System.IO.File]::WriteAllLines((Join-Path $Session 'process-exit.txt'), [string[]]$exitEvidence)\nif (!$nativeCrash -and !$confirmed -and (!$uncaught -or $clean)) {\n    [System.IO.File]::WriteAllText((Join-Path $Session 'ignored.txt'), 'No confirmed client crash; no report or upload.')\n    exit\n}\n$reported = Join-Path $Session 'reported.txt'\nif ((Test-Path -LiteralPath $reported) -and !$nativeCrash) {\n    Send-CrashReports ([System.IO.File]::ReadAllText($reported).Trim())\n    exit\n}\n$claim = Join-Path $Session 'recovery.claim'\ntry { $lock = [System.IO.File]::Open($claim, 'CreateNew', 'Write', 'None'); $lock.Dispose() } catch { exit }\n$folder = Join-Path $Game 'daamky-crash'\n$name = 'crash-process-' + [DateTime]::UtcNow.ToString('yyyy-MM-dd_HH.mm.ss.fff') + '-' + [Guid]::NewGuid().ToString() + '.txt'\n$report = Join-Path $folder $name\n$utf8 = New-Object System.Text.UTF8Encoding($false)\n$writer = New-Object System.IO.StreamWriter($report, $false, $utf8)\ntry {\n    $writer.WriteLine('=== DAAMKY PROCESS EXIT REPORT ===')\n    $writer.WriteLine('Time (UTC): ' + [DateTime]::UtcNow.ToString('o'))\n    $writer.WriteLine('PID: ' + $ParentId + '; Exit code: ' + $exitCode)\n    if ($nativeCrash) {\n        $writer.WriteLine('Reason: native JVM crash. Complete JVM fatal error report follows:')\n        $writer.WriteLine([System.IO.File]::ReadAllText($NativeFile))\n    } elseif ($uncaught) {\n        $writer.WriteLine('Reason: uncaught exception terminated the game thread and the process has exited.')\n        $writer.WriteLine([System.IO.File]::ReadAllText((Join-Path $Session 'uncaught.txt')))\n    } else {\n        $writer.WriteLine('Reason: Minecraft entered its fatal crash handler.')\n    }\n    if (Test-Path -LiteralPath $reported) {\n        $savedReport = [System.IO.File]::ReadAllText($reported).Trim()\n        if (Test-Path -LiteralPath $savedReport -PathType Leaf) {\n            $writer.WriteLine('=== JAVA CRASH REPORT ===')\n            $writer.WriteLine([System.IO.File]::ReadAllText($savedReport))\n        }\n    }\n    $snapshot = Join-Path $Session 'snapshot.txt'\n    $writer.WriteLine('=== LAST CLIENT AND THREAD SNAPSHOT ===')\n    if (Test-Path -LiteralPath $snapshot) { $writer.WriteLine([System.IO.File]::ReadAllText($snapshot)) }\n    $writer.WriteLine('=== LATEST.LOG TAIL ===')\n    $log = Join-Path $Game 'logs/latest.log'\n    try {\n        $stream = [System.IO.File]::Open($log, 'Open', 'Read', 'ReadWrite')\n        try {\n            $count = [int][Math]::Min($stream.Length, 131072)\n            [void]$stream.Seek(-$count, 'End')\n            $bytes = New-Object byte[] $count\n            $read = $stream.Read($bytes, 0, $count)\n            $writer.WriteLine([System.Text.Encoding]::UTF8.GetString($bytes, 0, $read))\n        } finally { $stream.Dispose() }\n    } catch {\n        $writer.WriteLine('Log unavailable: ' + $_)\n        $savedLog = Join-Path $Session 'last-log.txt'\n        if (Test-Path -LiteralPath $savedLog) {\n            $writer.WriteLine('=== LAST SAVED APPLICATION LOG TAIL ===')\n            $writer.WriteLine([System.IO.File]::ReadAllText($savedLog))\n        }\n    }\n} finally { $writer.Dispose() }\n[System.IO.File]::WriteAllText((Join-Path $Session 'reported.txt'), $report, $utf8)\nSend-CrashReports $report\n", StandardCharsets.UTF_8);
                long var3 = ProcessHandle.current().info().startInstant().orElse(Instant.now()).toEpochMilli();
                new ProcessBuilder(
                    "powershell.exe", 
                    "-NoProfile", 
                    "-NonInteractive", 
                    "-WindowStyle", 
                    "Hidden", 
                    "-ExecutionPolicy", 
                    "Bypass", 
                    "-File", 
                    path3.toString(), 
                    "-Game", 
                    path.toString(), 
                    "-Session", 
                    session.toString(), 
                    "-ParentId", 
                    Long.toString(ProcessHandle.current()
                    .pid()), 
                    "-ParentStart", 
                    Long.toString(var3), 
                    "-NativeFile", 
                    path2.toString(), 
                    "-UploadScript", 
                    CrashUploadQueue.scriptPath()).redirectInput(Redirect.from(new File("NUL")))
                    .redirectOutput(session.resolve("observer.log")
                    .toFile())
                    .redirectErrorStream(true)
                    .start();
                watcherStatus = "external Windows observer started";
            } catch (Throwable failure) {
                watcherStatus = "next-launch recovery; observer unavailable: " + failure;
            }
        }
    }

    private static String previousNativeDump(Path path) {
        try {
            ArrayList<Path> paths = new ArrayList();
            String text = readText(path.resolve("native-path.txt"));
            if (!text.isBlank()) {
                paths.add(Path.of(text));
            }
            if (Files.isRegularFile(path.resolve("native-candidates.txt"))) {
                for (String var4 : Files.readAllLines(path.resolve("native-candidates.txt"))) {
                    if (!var4.isBlank() && !var4.contains("%t")) {
                        paths.add(Path.of(var4));
                    }
                }
            }
            Instant instant = Files.isRegularFile(path.resolve("start.txt")) ? Instant.parse(readText(path.resolve("start.txt"))) : Instant.EPOCH;
            for (Path path2 : paths) {
                if (isNativeDump(path2) && !Files.getLastModifiedTime(path2).toInstant().isBefore(instant)) {
                    return new String(Files.readAllBytes(path2), StandardCharsets.UTF_8);
                }
            }
        } catch (Throwable failure) {
        }
        return null;
    }

    private static String logTail(Path path) {
        try {
            String var4;
            try (RandomAccessFile randomAccessFile = new RandomAccessFile(path.toFile(), "r")) {
                int var2 = (int) Math.min(randomAccessFile.length(), 131072L);
                byte[] bytes = new byte[var2];
                randomAccessFile.seek(randomAccessFile.length() - var2);
                randomAccessFile.readFully(bytes);
                var4 = new String(bytes, StandardCharsets.UTF_8);
            }
            return var4;
        } catch (Throwable failure) {
            return "Log unavailable: " + failure + "\n=== CAPTURED APPLICATION LOG TAIL (fallback) ===\n" + CrashLogBuffer.snapshot();
        }
    }

    private static boolean isNativeDump(Path path) {
        try {
            boolean var4;
            try (RandomAccessFile randomAccessFile = new RandomAccessFile(path.toFile(), "r")) {
                byte[] bytes = new byte[(int) Math.min(randomAccessFile.length(), 8192L)];
                randomAccessFile.readFully(bytes);
                String var3 = new String(bytes, StandardCharsets.UTF_8);
                var4 = var3.contains("A fatal error has been detected by the Java Runtime Environment") || 
                    var3.contains("There is insufficient memory for the Java Runtime Environment to continue");
            }
            return var4;
        } catch (Throwable failure) {
            return false;
        }
    }

    public static void markCleanExit() {
        clean = true;
        if (!fatal && session != null) {
            try {
                Files.writeString(session.resolve("clean.txt"), Instant.now().toString());
            } catch (Throwable failure) {
            }
        }
    }

    private static String environment() {
        Runtime runtime = Runtime.getRuntime();
        return "Phase: " + phase + "\nPID: " + ProcessHandle.current()
            .pid() + "\nJava: " + System.getProperty("java.version") + " / " + System.getProperty("java.vendor") + "\nOS: " + System.getProperty("os.name") + " " + System.getProperty("os.version") + " " + System.getProperty("os.arch") + "\nHeap used/max (bytes): " + (runtime.totalMemory() - runtime.freeMemory()) + "/" + runtime.maxMemory() + "\nNative diagnostics: " + nativeStatus + "\nExternal observer: " + watcherStatus + "\n" + platform + "\n" + clientState;
    }

    public static void recordFatal(Throwable failure, String var1, String var2) {
        fatal = true;
        if (failure instanceof OutOfMemoryError) {
            emergencyMemory = null;
        }
        if (session != null) {
            try {
                Files.writeString(session.resolve("crash-confirmed.txt"), "Minecraft fatal crash path");
            } catch (Throwable failure2) {
            }
        }
        Path path = write(failure, var1, var2);
        if (path != null && session != null) {
            try {
                Files.writeString(session.resolve("reported.txt"), path.toString());
            } catch (Throwable failure3) {
            }
        }
    }

    public static boolean isWriting() {
        return WRITING.get();
    }

    private static Path write(Throwable failure, String var1, String var2) {
        if (directory != null && !isWriting()) {
            if (failure != null && REPORTED.put(failure, true) != null) {
                return null;
            } else {
                WRITING.set(true);
                Path path = directory.resolve("crash-" + DATE.format(Instant.now()) + "-" + UUID.randomUUID() + ".txt");
                Path path2;
                try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW)) {
                    bufferedWriter.write("=== DAAMKY CLIENT DIAGNOSTIC REPORT ===\n");
                    bufferedWriter.write("Time (UTC): " + Instant.now() + "\nType: CONFIRMED MINECRAFT CRASH\n");
                    bufferedWriter.write("Context: " + var1 + "\nReporting thread: " + Thread.currentThread().getName() + "\n");
                    bufferedWriter.write("\n=== REASON ===\n");
                    if (failure != null) {
                        Throwable failure2 = failure;
                        Set<Throwable> failures = Collections.newSetFromMap(new IdentityHashMap());
                        while (failure2.getCause() != null && failures.add(failure2) && !failures.contains(failure2.getCause())) {
                            failure2 = failure2.getCause();
                        }
                        bufferedWriter.write("Root cause: " + failure2 + "\n");
                        for (StackTraceElement stackTraceElement : failure2.getStackTrace()) {
                            if (stackTraceElement.getClassName().startsWith("klodovka.klaifmvp.")) {
                                bufferedWriter.write("First Daamky frame (location, not proof of responsibility): " + stackTraceElement + "\n");
                                break;
                            }
                        }
                        bufferedWriter.write("\n=== FULL EXCEPTION / CAUSES / SUPPRESSED ===\n");
                        failure.printStackTrace(new PrintWriter(bufferedWriter));
                    } else {
                        bufferedWriter.write("No Java exception was supplied. The context and logs below are diagnostic evidence, not a confirmed root cause.\n");
                    }
                    bufferedWriter.write("\n=== CLIENT STATE ===\n" + environment() + "\n");
                    bufferedWriter.flush();
                    if (var2 != null) {
                        bufferedWriter.write("\n=== COMPLETE MINECRAFT REPORT ===\n" + var2 + "\n");
                    }
                    if (!(failure instanceof OutOfMemoryError)) {
                        bufferedWriter.write("\n=== THREADS ===\n" + threads());
                    }
                    bufferedWriter.write("\n=== LATEST.LOG TAIL ===\n" + logTail(directory.getParent().resolve("logs/latest.log")));
                    bufferedWriter.flush();
                    return path;
                } catch (Throwable failure3) {
                    System.err.println("Daamky could not finish crash report " + path + ": " + failure3);
                    path2 = Files.isRegularFile(path) ? path : null;
                } finally {
                    WRITING.set(false);
                }
                return path2;
            }
        } else {
            return null;
        }
    }

    public static void phase(String phase2) {
        phase = phase2;
        if (session != null && !clean) {
            WRITER.execute(CrashDiagnostics::snapshot);
        }
    }

    // $VF: Removed empty exception range
    private static void snapshot() {
        if (session != null && !clean && !isWriting()) {
            WRITING.set(true);
            try {
                Path path = session.resolve("snapshot.tmp");
                Files.writeString(path, "Snapshot (UTC): " + Instant.now() + "\n" + environment() + "\n=== LAST THREAD SNAPSHOT ===\n" + threads());
                Files.move(path, session.resolve("snapshot.txt"), StandardCopyOption.REPLACE_EXISTING);
                Files.writeString(session.resolve("last-log.txt"), logTail(directory.getParent().resolve("logs/latest.log")));
            } catch (Throwable failure) {
            } finally {
                WRITING.set(false);
            }
        }
    }

    private static String readText(Path path) {
        try {
            return Files.readString(path).trim();
        } catch (IOException failure) {
            return "";
        }
    }

    public static void platform(String platform2) {
        platform = platform2;
    }

    private static void recordUncaughtGameThread(Throwable failure, Thread thread) {
        if (session != null && !clean) {
            if (failure instanceof OutOfMemoryError) {
                emergencyMemory = null;
            }
            try (PrintWriter printWriter = new PrintWriter(Files.newBufferedWriter(session.resolve("uncaught.txt")))) {
                printWriter.println("Uncaught game-thread exception: " + thread.getName());
                failure.printStackTrace(printWriter);
                printWriter.println(environment());
            } catch (Throwable failure2) {
            }
        }
    }
}
