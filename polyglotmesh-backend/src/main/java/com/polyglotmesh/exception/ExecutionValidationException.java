package com.polyglotmesh.exception;

/**
 * Thrown when code execution requests fail validation or violate size/policy constraints.
 */
public class ExecutionValidationException extends RuntimeException {

    public ExecutionValidationException(String message) {
        super(message);
    }
}
