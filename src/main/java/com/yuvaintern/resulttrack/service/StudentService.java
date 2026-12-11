package com.yuvaintern.resulttrack.service;

import com.yuvaintern.resulttrack.model.Student;
import com.yuvaintern.resulttrack.repo.StudentRepository;
import com.yuvaintern.resulttrack.util.AppLogger;
import com.yuvaintern.resulttrack.util.ResultTrackException;
import com.yuvaintern.resulttrack.util.Validator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Business logic. Every change is validated, applied in memory, then persisted. */
public class StudentService {
    private final StudentRepository repo;
    private final Map<String, Student> students;
    private boolean autoSave = true;

    public StudentService(StudentRepository repo) {
        this.repo = repo;
        this.students = repo.load();
        AppLogger.info("Loaded " + students.size() + " student(s), skipped " + repo.getSkippedLines() + " corrupt line(s)");
    }

    /** Disable per-change saving for bulk imports; call {@link #flush()} afterwards. */
    public void setAutoSave(boolean autoSave) { this.autoSave = autoSave; }

    public void flush() { repo.save(students.values()); }

    private void persist() { if (autoSave) { flush(); } }

    public Student add(String id, String name) {
        Student s = new Student(id, name);
        if (students.containsKey(s.getId())) {
            AppLogger.warn("Duplicate add rejected: " + s.getId());
            throw new ResultTrackException.DuplicateStudentException(s.getId());
        }
        students.put(s.getId(), s);
        persist();
        AppLogger.info("Added student " + s.getId());
        return s;
    }

    public Student get(String id) {
        String key = Validator.id(id);
        Student s = students.get(key);
        if (s == null) { throw new ResultTrackException.StudentNotFoundException(key); }
        return s;
    }

    public void setMarks(String id, String subject, int marks) {
        Student s = get(id);
        s.setMarks(subject, marks);
        persist();
        AppLogger.info("Marks set for " + s.getId() + " subject=" + subject.trim());
    }

    public void delete(String id) {
        Student s = get(id);
        students.remove(s.getId());
        persist();
        AppLogger.info("Deleted student " + s.getId());
    }

    public List<Student> list() { return new ArrayList<>(students.values()); }

    public int count() { return students.size(); }

    /** Highest percentage among students who have marks; empty if none. */
    public Optional<Student> topper() {
        Student best = null;
        for (Student s : students.values()) {
            if (s.getMarks().isEmpty()) { continue; }
            if (best == null || s.percentage() > best.percentage()) { best = s; }
        }
        return Optional.ofNullable(best);
    }
}
