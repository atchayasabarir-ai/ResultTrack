package com.yuvaintern.resulttrack.repo;

import com.yuvaintern.resulttrack.model.Student;
import com.yuvaintern.resulttrack.util.AppLogger;
import com.yuvaintern.resulttrack.util.ResultTrackException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * CSV persistence: one line per student, {@code ID,Name,Subject:Marks;Subject:Marks}.
 * Saves write a temp file and then move it over the real file, so a crash mid-write
 * can never leave a half-written data file. Corrupt lines are skipped and logged.
 */
public class StudentRepository {
    private final Path file;
    private int skippedLines;

    public StudentRepository(Path dataDir) {
        this.file = dataDir.resolve("students.csv");
    }

    public int getSkippedLines() { return skippedLines; }

    public Map<String, Student> load() {
        Map<String, Student> result = new TreeMap<>();
        skippedLines = 0;
        if (!Files.exists(file)) { return result; }
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ResultTrackException.StorageException("Cannot read " + file, e);
        }
        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line.trim().isEmpty() || line.startsWith("#")) { continue; }
            try {
                Student s = parse(line);
                result.put(s.getId(), s);
            } catch (RuntimeException e) {
                skippedLines++;
                AppLogger.warn("Skipped corrupt line " + lineNo + " in " + file.getFileName() + ": " + e.getMessage());
            }
        }
        return result;
    }

    private Student parse(String line) {
        String[] parts = line.split(",", 3);
        if (parts.length < 2) { throw new IllegalArgumentException("expected ID,Name[,marks]"); }
        Student s = new Student(parts[0], parts[1]);
        if (parts.length == 3 && !parts[2].trim().isEmpty()) {
            for (String pair : parts[2].split(";")) {
                String[] kv = pair.split(":");
                if (kv.length != 2) { throw new IllegalArgumentException("bad marks entry '" + pair + "'"); }
                s.setMarks(kv[0], Integer.parseInt(kv[1].trim()));
            }
        }
        return s;
    }

    public void save(Collection<Student> students) {
        List<String> out = new ArrayList<>();
        out.add("# ResultTrack data v1: ID,Name,Subject:Marks;Subject:Marks");
        for (Student s : students) {
            StringBuilder sb = new StringBuilder(s.getId()).append(',').append(s.getName()).append(',');
            boolean first = true;
            for (Map.Entry<String, Integer> e : s.getMarks().entrySet()) {
                if (!first) { sb.append(';'); }
                sb.append(e.getKey()).append(':').append(e.getValue());
                first = false;
            }
            out.add(sb.toString());
        }
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(tmp, out, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            AppLogger.error("Save failed for " + file + ": " + e.getMessage());
            throw new ResultTrackException.StorageException("Cannot write " + file, e);
        }
    }
}
