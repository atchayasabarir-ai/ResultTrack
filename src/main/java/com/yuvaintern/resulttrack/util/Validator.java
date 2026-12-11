package com.yuvaintern.resulttrack.util;

import com.yuvaintern.resulttrack.util.ResultTrackException.ValidationException;
import java.util.regex.Pattern;

/**
 * Central input validation. Whitelist patterns also keep the CSV storage format
 * safe, because ',', ';' and ':' can never appear in a stored field.
 */
public final class Validator {
    public static final int MIN_MARKS = 0;
    public static final int MAX_MARKS = 100;

    private static final Pattern ID = Pattern.compile("^[A-Za-z0-9]{3,12}$");
    private static final Pattern NAME = Pattern.compile("^[A-Za-z][A-Za-z .'-]{1,49}$");
    private static final Pattern SUBJECT = Pattern.compile("^[A-Za-z][A-Za-z ]{1,29}$");

    private Validator() { }

    /** Returns the id normalised to upper case. */
    public static String id(String value) {
        if (value == null || !ID.matcher(value.trim()).matches()) {
            throw new ValidationException("Student id must be 3-12 letters/digits");
        }
        return value.trim().toUpperCase();
    }

    public static String name(String value) {
        if (value == null || !NAME.matcher(value.trim()).matches()) {
            throw new ValidationException("Name must be 2-50 characters: letters, spaces, . ' -");
        }
        return value.trim();
    }

    public static String subject(String value) {
        if (value == null || !SUBJECT.matcher(value.trim()).matches()) {
            throw new ValidationException("Subject must be 2-30 letters/spaces");
        }
        return value.trim();
    }

    public static int marks(int value) {
        if (value < MIN_MARKS || value > MAX_MARKS) {
            throw new ValidationException("Marks must be between " + MIN_MARKS + " and " + MAX_MARKS);
        }
        return value;
    }
}
