package com.yuvaintern.resulttrack;

import com.yuvaintern.resulttrack.model.Student;
import com.yuvaintern.resulttrack.repo.StudentRepository;
import com.yuvaintern.resulttrack.service.StudentService;
import com.yuvaintern.resulttrack.util.AppLogger;
import com.yuvaintern.resulttrack.util.ResultTrackException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.Scanner;

/**
 * Student Result Management System - entry point.
 *
 * <p>Configuration comes from the environment (twelve-factor style) so the same JAR runs
 * unchanged in dev, staging and production:
 * {@code RESULTTRACK_DATA_DIR} (default "data") and {@code RESULTTRACK_LOG_DIR} (default "logs").
 *
 * <p>Flags: {@code --health}, {@code --demo}, {@code --benchmark}, {@code --version};
 * no flag starts the interactive menu.
 */
public final class Main {
    public static final String VERSION = "1.0.0";

    private Main() { }

    public static void main(String[] args) {
        Path dataDir = Paths.get(System.getenv().getOrDefault("RESULTTRACK_DATA_DIR", "data"));
        AppLogger.init(Paths.get(System.getenv().getOrDefault("RESULTTRACK_LOG_DIR", "logs")));
        String mode = args.length > 0 ? args[0] : "";
        int code;
        switch (mode) {
            case "--version":   System.out.println("ResultTrack " + VERSION); code = 0; break;
            case "--health":    code = health(dataDir); break;
            case "--demo":      code = demo(dataDir); break;
            case "--benchmark": code = benchmark(); break;
            case "":            code = interactive(dataDir); break;
            default:
                System.err.println("Unknown option " + mode + ". Use --health, --demo, --benchmark, --version");
                code = 2;
        }
        System.exit(code);
    }

    /** Production-style health check: runtime version, writable data dir, readable data file. */
    static int health(Path dataDir) {
        try {
            int feature = Runtime.version().feature();
            if (feature < 17) { throw new IllegalStateException("Java 17+ required, found " + feature); }
            Files.createDirectories(dataDir);
            Path probe = Files.createTempFile(dataDir, "probe", ".tmp");
            Files.delete(probe);
            StudentService svc = new StudentService(new StudentRepository(dataDir));
            AppLogger.info("Health check OK");
            System.out.println("HEALTH OK version=" + VERSION + " java=" + feature + " students=" + svc.count());
            return 0;
        } catch (IOException | RuntimeException e) {
            AppLogger.error("Health check FAILED: " + e.getMessage());
            System.out.println("HEALTH FAILED: " + e.getMessage());
            return 1;
        }
    }

    /** Idempotent sample data so a fresh environment can be verified end to end. */
    static int demo(Path dataDir) {
        StudentService svc = new StudentService(new StudentRepository(dataDir));
        String[][] rows = {
            {"S001", "Asha Rao", "Maths", "92", "Physics", "88"},
            {"S002", "Ravi Kumar", "Maths", "58", "Physics", "41"},
            {"S003", "Meena Iyer", "Maths", "30", "Physics", "95"}
        };
        for (String[] r : rows) {
            try {
                svc.add(r[0], r[1]);
            } catch (ResultTrackException.DuplicateStudentException e) {
                System.out.println("(already present) " + r[0]);
            }
            svc.setMarks(r[0], r[2], Integer.parseInt(r[3]));
            svc.setMarks(r[0], r[4], Integer.parseInt(r[5]));
        }
        for (Student s : svc.list()) { System.out.println(format(s)); }
        System.out.println("DEMO OK students=" + svc.count());
        return 0;
    }

    /** Measures per-change saving against bulk saving (the optimisation made in this project). */
    static int benchmark() {
        final int n = 1000;
        try {
            Path tmp = Files.createTempDirectory("resulttrack-bench");
            long perChange = timeLoad(tmp.resolve("a"), n, true);
            long bulk = timeLoad(tmp.resolve("b"), n, false);
            Runtime rt = Runtime.getRuntime();
            long heapMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
            double speedup = bulk == 0 ? 0 : (double) perChange / bulk;
            String line = String.format("BENCHMARK students=%d save_per_change_ms=%d bulk_save_ms=%d speedup=%.1fx heap_mb=%d java=%s os=%s",
                    n, perChange, bulk, speedup, heapMb, Runtime.version().feature(), System.getProperty("os.name"));
            System.out.println(line);
            AppLogger.info(line);
            Path logDir = Paths.get(System.getenv().getOrDefault("RESULTTRACK_LOG_DIR", "logs"));
            Files.createDirectories(logDir);
            Path csv = logDir.resolve("benchmark.csv");
            if (!Files.exists(csv)) {
                Files.write(csv, "timestamp,students,save_per_change_ms,bulk_save_ms,speedup,heap_mb,java,os\n"
                        .getBytes(StandardCharsets.UTF_8));
            }
            String row = String.format("%s,%d,%d,%d,%.1f,%d,%d,%s%n", java.time.LocalDateTime.now().withNano(0),
                    n, perChange, bulk, speedup, heapMb, Runtime.version().feature(), System.getProperty("os.name"));
            Files.write(csv, row.getBytes(StandardCharsets.UTF_8), StandardOpenOption.APPEND);
            return 0;
        } catch (IOException e) {
            System.out.println("BENCHMARK FAILED: " + e.getMessage());
            return 1;
        }
    }

    private static long timeLoad(Path dir, int n, boolean autoSave) {
        StudentService svc = new StudentService(new StudentRepository(dir));
        svc.setAutoSave(autoSave);
        long start = System.nanoTime();
        for (int i = 0; i < n; i++) {
            String id = String.format("B%05d", i);
            svc.add(id, "Bench Student");
            svc.setMarks(id, "Maths", i % 101);
        }
        svc.flush();
        return (System.nanoTime() - start) / 1_000_000;
    }

    private static String format(Student s) {
        return String.format("%-6s %-14s total=%-4d pct=%6.2f grade=%-3s %s %s",
                s.getId(), s.getName(), s.total(), s.percentage(), s.grade(), s.resultText(), s.getMarks());
    }

    // ---------------------------------------------------------------- interactive menu

    private static int interactive(Path dataDir) {
        StudentService svc = new StudentService(new StudentRepository(dataDir));
        Scanner in = new Scanner(System.in, StandardCharsets.UTF_8.name());
        System.out.println("Student Result Management System v" + VERSION);
        while (true) {
            System.out.println("\n1 Add student  2 Set marks  3 View result  4 List  5 Topper  6 Delete  0 Exit");
            String choice = prompt(in, "Choice");
            if (choice == null || "0".equals(choice.trim())) { System.out.println("Goodbye."); return 0; }
            try {
                switch (choice.trim()) {
                    case "1": svc.add(req(in, "Id"), req(in, "Name")); System.out.println("Added."); break;
                    case "2": svc.setMarks(req(in, "Id"), req(in, "Subject"), readInt(in, "Marks (0-100)")); System.out.println("Saved."); break;
                    case "3": System.out.println(format(svc.get(req(in, "Id")))); break;
                    case "4": for (Student s : svc.list()) { System.out.println(format(s)); }
                              if (svc.count() == 0) { System.out.println("(no students)"); } break;
                    case "5": System.out.println(svc.topper().map(Main::format).orElse("(no marks recorded yet)")); break;
                    case "6": svc.delete(req(in, "Id")); System.out.println("Deleted."); break;
                    default:  System.out.println("Unknown choice.");
                }
            } catch (ResultTrackException e) {
                System.out.println("Error: " + e.getMessage());
                AppLogger.warn("User action rejected: " + e.getMessage());
            } catch (EndOfInput e) {
                return 0;
            }
        }
    }

    private static final class EndOfInput extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private static String prompt(Scanner in, String label) {
        System.out.print(label + ": ");
        return in.hasNextLine() ? in.nextLine() : null;
    }

    private static String req(Scanner in, String label) {
        String v = prompt(in, label);
        if (v == null) { throw new EndOfInput(); }
        return v;
    }

    private static int readInt(Scanner in, String label) {
        String v = req(in, label);
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw new ResultTrackException.ValidationException("Marks must be a whole number");
        }
    }
}
