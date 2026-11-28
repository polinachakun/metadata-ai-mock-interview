package com.metalite;

public final class Errors {
    private Errors() {}

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String msg) { super(msg); }
    }

    public static class PermissionDeniedException extends RuntimeException {
        public PermissionDeniedException(String msg) { super(msg); }
    }

    /** Values don't match the template (unknown field, wrong type, missing required field). */
    public static class ValidationException extends RuntimeException {
        public ValidationException(String msg) { super(msg); }
    }

    /** Optimistic-locking failure: the caller's version is stale, or the instance already exists. */
    public static class ConflictException extends RuntimeException {
        public ConflictException(String msg) { super(msg); }
    }
}
