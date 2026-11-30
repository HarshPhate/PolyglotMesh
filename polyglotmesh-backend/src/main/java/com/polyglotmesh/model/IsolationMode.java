package com.polyglotmesh.model;

import com.polyglotmesh.exception.ExecutionValidationException;

import java.util.Locale;

/**
 * Execution isolation strategies supported by PolyglotMesh.
 */
public enum IsolationMode {
    GRAAL_CONTEXT("graal_context"),
    OS_PROCESS("os_process"),
    CONTAINER("container");

    private final String id;

    IsolationMode(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static IsolationMode fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return GRAAL_CONTEXT;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "graal_context", "graal", "context" -> GRAAL_CONTEXT;
            case "os_process", "process" -> OS_PROCESS;
            case "container", "docker" -> CONTAINER;
            default -> throw new ExecutionValidationException(
                    "Unsupported isolationMode '" + raw + "'. Allowed: graal_context, os_process, container."
            );
        };
    }
}
