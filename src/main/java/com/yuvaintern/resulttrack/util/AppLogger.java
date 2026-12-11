package com.yuvaintern.resulttrack.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Minimal file logger. Output goes to {@code <RESULTTRACK_LOG_DIR>/app.log} using the same
 * "date [LEVEL] message" format as the deployment scripts, so one grep reads both.
 * Logging must never crash the application, so I/O errors are swallowed.
 */
public final class AppLogger {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static Path logFile;

    private AppLogger() { }

    public static synchronized void init(Path dir) {
        try {
            Files.createDirectories(dir);
            logFile = dir.resolve("app.log");
        } catch (IOException e) {
            logFile = null;
        }
    }

    public static void info(String msg)  { write("INFO", msg); }
    public static void warn(String msg)  { write("WARN", msg); }
    public static void error(String msg) { write("ERROR", msg); }

    private static synchronized void write(String level, String msg) {
        if (logFile == null) {
            init(Paths.get(System.getenv().getOrDefault("RESULTTRACK_LOG_DIR", "logs")));
            if (logFile == null) { return; }
        }
        String line = LocalDateTime.now().format(FMT) + " [" + level + "] " + msg + System.lineSeparator();
        try {
            Files.write(logFile, line.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // logging is best-effort
        }
    }
}
