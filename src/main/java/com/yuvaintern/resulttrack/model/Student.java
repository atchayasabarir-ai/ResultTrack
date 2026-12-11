package com.yuvaintern.resulttrack.model;

import com.yuvaintern.resulttrack.util.Validator;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** A student and their subject marks; computes total, percentage, grade and pass/fail. */
public final class Student {
    public static final int PASS_MARK = 35;

    private final String id;
    private final String name;
    private final Map<String, Integer> marks = new LinkedHashMap<>();

    public Student(String id, String name) {
        this.id = Validator.id(id);
        this.name = Validator.name(name);
    }

    public String getId() { return id; }
    public String getName() { return name; }

    public void setMarks(String subject, int value) {
        marks.put(Validator.subject(subject), Validator.marks(value));
    }

    public Map<String, Integer> getMarks() { return Collections.unmodifiableMap(marks); }

    public int total() {
        int sum = 0;
        for (int m : marks.values()) { sum += m; }
        return sum;
    }

    public double percentage() {
        return marks.isEmpty() ? 0.0 : total() * 100.0 / (marks.size() * Validator.MAX_MARKS);
    }

    /** Pass requires at least one subject and PASS_MARK or more in every subject. */
    public boolean passed() {
        if (marks.isEmpty()) { return false; }
        for (int m : marks.values()) {
            if (m < PASS_MARK) { return false; }
        }
        return true;
    }

    public String grade() {
        if (marks.isEmpty()) { return "N/A"; }
        if (!passed()) { return "F"; }
        double p = percentage();
        if (p >= 90) { return "A+"; }
        if (p >= 80) { return "A"; }
        if (p >= 70) { return "B"; }
        if (p >= 60) { return "C"; }
        if (p >= 50) { return "D"; }
        return "E";
    }

    public String resultText() {
        if (marks.isEmpty()) { return "NO MARKS"; }
        return passed() ? "PASS" : "FAIL";
    }
}
