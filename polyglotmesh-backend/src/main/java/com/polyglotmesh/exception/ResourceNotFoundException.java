package com.polyglotmesh.exception;

/**
 * Thrown when a requested domain resource (e.g. Script) does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
