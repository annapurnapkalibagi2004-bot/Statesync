package com.statesync.exception;

import java.util.Map;

public class ConflictDetectedException extends RuntimeException {
    private final Map<String, Object> conflictDetails;

    public ConflictDetectedException(String message, Map<String, Object> conflictDetails) {
        super(message);
        this.conflictDetails = conflictDetails;
    }

    public Map<String, Object> getConflictDetails() {
        return conflictDetails;
    }
}
