package com.polyglotmesh.execution;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class Phase1PolyglotVerificationTest {

    private final Phase1PolyglotVerifier verifier = new Phase1PolyglotVerifier();

    @Test
    void shouldDetectPythonAndJavaScriptRuntimes() {
        Map<String, Object> runtime = verifier.inspectRuntime();

        @SuppressWarnings("unchecked")
        List<String> languages = (List<String>) runtime.get("languages");

        assertThat(languages).contains("python", "js");
    }

    @Test
    void shouldExecuteSimplePythonPrintStatement() {
        String output = verifier.evaluateSnippet("python", "print('Hello from GraalPy!')");

        assertThat(output).isEqualTo("Hello from GraalPy!");
    }

    @Test
    void shouldExecuteJavaScriptExpression() {
        String output = verifier.evaluateSnippet("js", "(10 + 20) * 2");

        assertThat(output).isEqualTo("60");
    }
}
