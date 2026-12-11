package com.yuvaintern.resulttrack.util;

/** Base unchecked exception; nested subclasses give each failure a precise, testable type. */
public class ResultTrackException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ResultTrackException(String message) { super(message); }
    public ResultTrackException(String message, Throwable cause) { super(message, cause); }

    /** Input failed validation (bad id, name, subject or marks). */
    public static class ValidationException extends ResultTrackException {
        private static final long serialVersionUID = 1L;
        public ValidationException(String message) { super(message); }
    }

    /** A student with this id already exists. */
    public static class DuplicateStudentException extends ResultTrackException {
        private static final long serialVersionUID = 1L;
        public DuplicateStudentException(String id) { super("Student already exists: " + id); }
    }

    /** No student with this id. */
    public static class StudentNotFoundException extends ResultTrackException {
        private static final long serialVersionUID = 1L;
        public StudentNotFoundException(String id) { super("Student not found: " + id); }
    }

    /** The data file could not be read or written. */
    public static class StorageException extends ResultTrackException {
        private static final long serialVersionUID = 1L;
        public StorageException(String message, Throwable cause) { super(message, cause); }
    }
}
