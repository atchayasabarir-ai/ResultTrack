package com.yuvaintern.resulttrack;

import com.yuvaintern.resulttrack.model.Student;
import com.yuvaintern.resulttrack.repo.StudentRepository;
import com.yuvaintern.resulttrack.service.StudentService;
import com.yuvaintern.resulttrack.util.AppLogger;
import com.yuvaintern.resulttrack.util.ResultTrackException;
import com.yuvaintern.resulttrack.util.Validator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Dependency-free test runner. Every test states its input and expected result; the runner
 * records the ACTUAL result, compares the two and writes logs/test-report.csv and
 * docs/TEST-REPORT.md (NASA SWE-065 / SWE-068: document inputs, expected and actual
 * outcomes, evaluate and record the result).
 */
public final class TestRunner {
    private static final class Case {
        String id, level, feature, input, expected, actual, status, detail = "";
    }

    private static final List<Case> CASES = new ArrayList<>();

    private static void t(String id, String level, String feature, String input, String expected, Supplier<String> body) {
        Case c = new Case();
        c.id = id; c.level = level; c.feature = feature; c.input = input; c.expected = expected;
        try {
            c.actual = body.get();
            c.status = expected.equals(c.actual) ? "PASS" : "FAIL";
        } catch (Throwable e) {
            c.actual = "unexpected " + e.getClass().getSimpleName() + ": " + e.getMessage();
            c.status = "FAIL";
        }
        CASES.add(c);
    }

    /** "accepted" if the action succeeds, otherwise the exception type name. */
    private static String outcome(Runnable r) {
        try { r.run(); return "accepted"; } catch (RuntimeException e) { return e.getClass().getSimpleName(); }
    }

    private static Path tmp() {
        try { return Files.createTempDirectory("resulttrack-test"); } catch (IOException e) { throw new IllegalStateException(e); }
    }

    private static StudentService svc(Path dir) { return new StudentService(new StudentRepository(dir)); }

    private static Student student(int... marks) {
        Student s = new Student("T001", "Test Student");
        String[] subjects = {"Maths", "Physics", "Chemistry", "English"};
        for (int i = 0; i < marks.length; i++) { s.setMarks(subjects[i], marks[i]); }
        return s;
    }

    public static void main(String[] args) throws IOException {
        AppLogger.init(Paths.get(System.getenv().getOrDefault("RESULTTRACK_LOG_DIR", "out/test-logs")));
        register();
        report();
    }

    private static void register() {
        // ---- Unit + boundary + negative: Validator.id
        t("TC-001", "Unit/Boundary", "Validator.id", "\"ABC\" (3 chars, lower boundary)", "accepted", () -> outcome(() -> Validator.id("ABC")));
        t("TC-002", "Unit/Boundary", "Validator.id", "\"AB\" (2 chars, below boundary)", "ValidationException", () -> outcome(() -> Validator.id("AB")));
        t("TC-003", "Unit/Boundary", "Validator.id", "12 chars (upper boundary)", "accepted", () -> outcome(() -> Validator.id("ABCDEFGHIJKL")));
        t("TC-004", "Unit/Boundary", "Validator.id", "13 chars (above boundary)", "ValidationException", () -> outcome(() -> Validator.id("ABCDEFGHIJKLM")));
        t("TC-005", "Unit/Negative", "Validator.id", "\"S-01\" (special character)", "ValidationException", () -> outcome(() -> Validator.id("S-01")));
        t("TC-006", "Unit/Negative", "Validator.id", "empty string", "ValidationException", () -> outcome(() -> Validator.id("")));
        t("TC-007", "Unit/Negative", "Validator.id", "null", "ValidationException", () -> outcome(() -> Validator.id(null)));
        t("TC-008", "Unit", "Validator.id", "\" s001 \" (spaces, lower case)", "S001", () -> Validator.id(" s001 "));

        // ---- Validator.name / subject (includes CSV-injection characters)
        t("TC-009", "Unit", "Validator.name", "\"Asha Rao\"", "accepted", () -> outcome(() -> Validator.name("Asha Rao")));
        t("TC-010", "Unit/Negative", "Validator.name", "\"Asha,Rao\" (comma would corrupt CSV)", "ValidationException", () -> outcome(() -> Validator.name("Asha,Rao")));
        t("TC-011", "Unit/Negative", "Validator.name", "\"R2D2\" (digits)", "ValidationException", () -> outcome(() -> Validator.name("R2D2")));
        t("TC-012", "Unit/Negative", "Validator.name", "empty string", "ValidationException", () -> outcome(() -> Validator.name("")));
        t("TC-013", "Unit/Boundary", "Validator.name", "50 chars", "accepted", () -> outcome(() -> Validator.name("A" + "b".repeat(49))));
        t("TC-014", "Unit/Boundary", "Validator.name", "51 chars", "ValidationException", () -> outcome(() -> Validator.name("A" + "b".repeat(50))));
        t("TC-015", "Unit", "Validator.subject", "\"Maths\"", "accepted", () -> outcome(() -> Validator.subject("Maths")));
        t("TC-016", "Unit/Negative", "Validator.subject", "\"Math:1\" (colon would corrupt CSV)", "ValidationException", () -> outcome(() -> Validator.subject("Math:1")));
        t("TC-017", "Unit/Negative", "Validator.subject", "\"Maths;Art\" (semicolon)", "ValidationException", () -> outcome(() -> Validator.subject("Maths;Art")));

        // ---- Validator.marks boundaries
        t("TC-018", "Unit/Boundary", "Validator.marks", "0 (lower boundary)", "accepted", () -> outcome(() -> Validator.marks(0)));
        t("TC-019", "Unit/Boundary", "Validator.marks", "100 (upper boundary)", "accepted", () -> outcome(() -> Validator.marks(100)));
        t("TC-020", "Unit/Boundary", "Validator.marks", "-1", "ValidationException", () -> outcome(() -> Validator.marks(-1)));
        t("TC-021", "Unit/Boundary", "Validator.marks", "101", "ValidationException", () -> outcome(() -> Validator.marks(101)));

        // ---- Student calculations
        t("TC-022", "Unit", "Student.total", "marks 80, 70", "150", () -> String.valueOf(student(80, 70).total()));
        t("TC-023", "Unit", "Student.percentage", "marks 80, 70 (2 subjects)", "75.00", () -> String.format("%.2f", student(80, 70).percentage()));
        t("TC-024", "Unit/Boundary", "Student.grade", "marks 90, 90 (average exactly 90)", "A+", () -> student(90, 90).grade());
        t("TC-025", "Unit/Boundary", "Student.grade", "marks 89, 89 (just below 90)", "A", () -> student(89, 89).grade());
        t("TC-026", "Unit/Boundary", "Student.passed", "marks 35, 35 (exactly pass mark)", "PASS", () -> student(35, 35).resultText());
        t("TC-027", "Unit/Boundary", "Student.passed", "marks 34, 100 (one subject below pass mark)", "FAIL", () -> student(34, 100).resultText());
        t("TC-028", "Unit", "Student.grade", "marks 34, 100 (high average but failed subject)", "F", () -> student(34, 100).grade());
        t("TC-029", "Unit/Edge", "Student.percentage", "no marks recorded", "0.00", () -> String.format("%.2f", student().percentage()));
        t("TC-030", "Unit/Edge", "Student.resultText", "no marks recorded", "NO MARKS", () -> student().resultText());
        t("TC-031", "Unit", "Student.grade", "marks 40, 45 (pass, low average)", "E", () -> student(40, 45).grade());

        // ---- Service: functional, negative, edge
        t("TC-032", "Functional", "StudentService.add/get", "add S001 'Asha Rao' then get", "Asha Rao", () -> {
            StudentService s = svc(tmp()); s.add("S001", "Asha Rao"); return s.get("S001").getName(); });
        t("TC-033", "Negative", "StudentService.add", "add S001 twice (duplicate submission)", "DuplicateStudentException", () -> {
            StudentService s = svc(tmp()); s.add("S001", "Asha Rao"); return outcome(() -> s.add("S001", "Other Name")); });
        t("TC-034", "Negative", "StudentService.add", "add S001 then s001 (case-insensitive duplicate)", "DuplicateStudentException", () -> {
            StudentService s = svc(tmp()); s.add("S001", "Asha Rao"); return outcome(() -> s.add("s001", "Other Name")); });
        t("TC-035", "Negative", "StudentService.get", "get unknown id S999 (missing record)", "StudentNotFoundException", () -> outcome(() -> svc(tmp()).get("S999")));
        t("TC-036", "Functional", "StudentService.setMarks", "set Maths=75 for S001", "75", () -> {
            StudentService s = svc(tmp()); s.add("S001", "Asha Rao"); s.setMarks("S001", "Maths", 75);
            return String.valueOf(s.get("S001").getMarks().get("Maths")); });
        t("TC-037", "Functional", "StudentService.setMarks", "set Maths=75 then Maths=80 (update)", "80", () -> {
            StudentService s = svc(tmp()); s.add("S001", "Asha Rao"); s.setMarks("S001", "Maths", 75); s.setMarks("S001", "Maths", 80);
            return String.valueOf(s.get("S001").getMarks().get("Maths")); });
        t("TC-038", "Negative", "StudentService.setMarks", "marks for unknown student S404", "StudentNotFoundException", () -> outcome(() -> svc(tmp()).setMarks("S404", "Maths", 50)));
        t("TC-039", "Negative", "StudentService.setMarks", "marks=150 rejected and not stored", "ValidationException|0 subjects", () -> {
            StudentService s = svc(tmp()); s.add("S001", "Asha Rao");
            String o = outcome(() -> s.setMarks("S001", "Maths", 150));
            return o + "|" + s.get("S001").getMarks().size() + " subjects"; });
        t("TC-040", "Functional", "StudentService.delete", "add then delete S001, then get", "StudentNotFoundException", () -> {
            StudentService s = svc(tmp()); s.add("S001", "Asha Rao"); s.delete("S001"); return outcome(() -> s.get("S001")); });
        t("TC-041", "Negative", "StudentService.delete", "delete unknown id", "StudentNotFoundException", () -> outcome(() -> svc(tmp()).delete("S777")));
        t("TC-042", "Functional", "StudentService.list", "add S003, S001, S002", "S001,S002,S003", () -> {
            StudentService s = svc(tmp()); s.add("S003", "Cc Cc"); s.add("S001", "Aa Aa"); s.add("S002", "Bb Bb");
            StringBuilder sb = new StringBuilder(); for (Student st : s.list()) { if (sb.length() > 0) sb.append(','); sb.append(st.getId()); }
            return sb.toString(); });
        t("TC-043", "Functional", "StudentService.topper", "S001 avg 60, S002 avg 90", "S002", () -> {
            StudentService s = svc(tmp()); s.add("S001", "Aa Aa"); s.add("S002", "Bb Bb");
            s.setMarks("S001", "Maths", 60); s.setMarks("S002", "Maths", 90); return s.topper().get().getId(); });
        t("TC-044", "Unit/Edge", "StudentService.topper", "students without marks", "none", () -> {
            StudentService s = svc(tmp()); s.add("S001", "Aa Aa"); return s.topper().isPresent() ? "present" : "none"; });
        t("TC-045", "Unit/Edge", "StudentService.topper", "no students at all (empty system)", "none", () -> svc(tmp()).topper().isPresent() ? "present" : "none");

        // ---- Repository: integration with the file system
        t("TC-046", "Integration", "Repository save/load", "add + marks, restart (new service on same dir)", "Asha Rao|92", () -> {
            Path d = tmp(); StudentService a = svc(d); a.add("S001", "Asha Rao"); a.setMarks("S001", "Maths", 92);
            StudentService b = svc(d); return b.get("S001").getName() + "|" + b.get("S001").getMarks().get("Maths"); });
        t("TC-047", "Integration", "Repository load", "data directory does not exist yet", "0 students", () -> svc(tmp().resolve("new/sub")).count() + " students");
        t("TC-048", "Integration/Negative", "Repository load", "corrupt line + one valid line in students.csv", "1 loaded|1 skipped", () -> {
            Path d = tmp();
            try { Files.write(d.resolve("students.csv"), "# header\nS001,Asha Rao,Maths:90\nTHIS IS GARBAGE\n".getBytes(StandardCharsets.UTF_8)); }
            catch (IOException e) { throw new IllegalStateException(e); }
            StudentRepository r = new StudentRepository(d); int n = r.load().size();
            return n + " loaded|" + r.getSkippedLines() + " skipped"; });
        t("TC-049", "Integration/Negative", "Repository load", "line with marks=999 (out-of-range in file)", "0 loaded|1 skipped", () -> {
            Path d = tmp();
            try { Files.write(d.resolve("students.csv"), "S001,Asha Rao,Maths:999\n".getBytes(StandardCharsets.UTF_8)); }
            catch (IOException e) { throw new IllegalStateException(e); }
            StudentRepository r = new StudentRepository(d); int n = r.load().size();
            return n + " loaded|" + r.getSkippedLines() + " skipped"; });
        t("TC-050", "Integration", "Repository save", "delete is persisted across restart", "StudentNotFoundException", () -> {
            Path d = tmp(); StudentService a = svc(d); a.add("S001", "Asha Rao"); a.delete("S001");
            return outcome(() -> svc(d).get("S001")); });
        t("TC-051", "Integration", "Repository save", "no leftover .tmp file after save", "false", () -> {
            Path d = tmp(); svc(d).add("S001", "Asha Rao"); return String.valueOf(Files.exists(d.resolve("students.csv.tmp"))); });
        t("TC-052", "Integration/Negative", "Repository save", "data dir path blocked by a regular file", "StorageException", () -> {
            Path d = tmp();
            try { Files.write(d.resolve("blocked"), new byte[0]); } catch (IOException e) { throw new IllegalStateException(e); }
            return outcome(() -> new StudentRepository(d.resolve("blocked")).save(new ArrayList<>())); });

        // ---- Performance-related behaviour (optimisation): bulk mode defers writes
        t("TC-053", "Functional", "StudentService.setAutoSave(false)", "add with autosave off: file not written until flush", "false|true", () -> {
            Path d = tmp(); StudentService s = svc(d); s.setAutoSave(false); s.add("S001", "Asha Rao");
            boolean before = Files.exists(d.resolve("students.csv")); s.flush();
            return before + "|" + Files.exists(d.resolve("students.csv")); });

        // ---- System level: end-to-end user workflow and runtime entry points
        t("TC-054", "System", "End-to-end workflow", "add, 2 subjects, restart, view result", "S001 PASS A+ 90.00", () -> {
            Path d = tmp(); StudentService a = svc(d); a.add("S001", "Asha Rao"); a.setMarks("S001", "Maths", 92); a.setMarks("S001", "Physics", 88);
            Student s = svc(d).get("S001"); return s.getId() + " " + s.resultText() + " " + s.grade() + " " + String.format("%.2f", s.percentage()); });
        t("TC-055", "System", "Main.health", "health check on a fresh data dir", "0", () -> String.valueOf(Main.health(tmp())));
        t("TC-056", "System/Negative", "Main.health", "health check when data dir is not writable (blocked by file)", "1", () -> {
            Path d = tmp();
            try { Files.write(d.resolve("blocked"), new byte[0]); } catch (IOException e) { throw new IllegalStateException(e); }
            return String.valueOf(Main.health(d.resolve("blocked"))); });
        t("TC-057", "System/Regression", "Main.demo", "run demo twice (idempotent)", "0|3", () -> {
            Path d = tmp(); int a = Main.demo(d); Main.demo(d); return a + "|" + svc(d).count(); });
    }

    private static void report() throws IOException {
        int pass = 0, fail = 0;
        for (Case c : CASES) { if ("PASS".equals(c.status)) pass++; else fail++; }
        String when = LocalDateTime.now().withNano(0).toString();
        String env = "Java " + System.getProperty("java.version") + ", " + System.getProperty("os.name");

        Files.createDirectories(Paths.get("logs"));
        Files.createDirectories(Paths.get("docs"));
        StringBuilder csv = new StringBuilder("test_id,level,feature,input,expected,actual,status\n");
        StringBuilder md = new StringBuilder();
        md.append("# Test Report (generated)\n\n");
        md.append("Generated by `scripts/test.sh` (TestRunner) on ").append(when).append(" | ").append(env).append("\n\n");
        md.append("**Result: ").append(pass).append(" of ").append(CASES.size()).append(" passed, ").append(fail).append(" failed.**\n\n");
        md.append("| Test ID | Level | Feature | Test input | Expected | Actual | Status |\n|---|---|---|---|---|---|---|\n");
        for (Case c : CASES) {
            csv.append(q(c.id)).append(',').append(q(c.level)).append(',').append(q(c.feature)).append(',')
               .append(q(c.input)).append(',').append(q(c.expected)).append(',').append(q(c.actual)).append(',').append(c.status).append('\n');
            md.append("| ").append(c.id).append(" | ").append(c.level).append(" | ").append(c.feature).append(" | ")
              .append(esc(c.input)).append(" | ").append(esc(c.expected)).append(" | ").append(esc(c.actual)).append(" | ").append(c.status).append(" |\n");
        }
        Files.write(Paths.get("logs/test-report.csv"), csv.toString().getBytes(StandardCharsets.UTF_8));
        Files.write(Paths.get("docs/TEST-REPORT.md"), md.toString().getBytes(StandardCharsets.UTF_8));

        for (Case c : CASES) { if (!"PASS".equals(c.status)) System.out.println("FAILED " + c.id + " " + c.feature + " expected=[" + c.expected + "] actual=[" + c.actual + "]"); }
        System.out.println("Tests run: " + CASES.size() + ", Passed: " + pass + ", Failed: " + fail);
        System.exit(fail == 0 ? 0 : 1);
    }

    private static String q(String s) { return "\"" + s.replace("\"", "\"\"") + "\""; }
    private static String esc(String s) { return s.replace("|", "\\|"); }
}
