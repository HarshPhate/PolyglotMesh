package com.polyglotmesh.model;

import com.polyglotmesh.exception.ExecutionValidationException;

import java.util.Locale;

/**
 * Supported languages in the PolyglotMesh execution platform.
 */
public enum SupportedLanguage {
    PYTHON("python", "GraalPy (Python 3)"),
    JS("js", "GraalJS (ECMAScript)"),
    JAVA("java", "JDK 21 Isolated Sandbox");

    private final String id;
    private final String runtimeLabel;

    SupportedLanguage(String id, String runtimeLabel) {
        this.id = id;
        this.runtimeLabel = runtimeLabel;
    }

    public String id() {
        return id;
    }

    public String runtimeLabel() {
        return runtimeLabel;
    }

    public static SupportedLanguage fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ExecutionValidationException("Language must not be blank.");
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "python", "py", "graalpy" -> PYTHON;
            case "js", "javascript", "ecmascript", "graaljs" -> JS;
            case "java" -> JAVA;
            default -> throw new ExecutionValidationException(
                    "Unsupported language '" + raw + "'. Supported languages: python, js, java."
            );
        };
    }
}
