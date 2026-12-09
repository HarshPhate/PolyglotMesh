package com.polyglotmesh.execution;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Engine;
import org.graalvm.polyglot.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Phase 1 smoke verifier proving GraalVM Polyglot API, GraalPy, and GraalJS
 * run inside the same JVM process.
 */
@Service
public class Phase1PolyglotVerifier {

    /**
     * Reports installed GraalVM Polyglot engine metadata and languages.
     */
    public Map<String, Object> inspectRuntime() {
        try (Engine engine = Engine.newBuilder()
                .option("engine.WarnInterpreterOnly", "false")
                .build()) {
            return Map.of(
                    "javaVersion", System.getProperty("java.version"),
                    "javaVendor", System.getProperty("java.vendor"),
                    "vmName", System.getProperty("java.vm.name"),
                    "polyglotVersion", engine.getVersion(),
                    "languages", engine.getLanguages().keySet().stream().sorted().toList()
            );
        }
    }

    /**
     * Evaluates a snippet using GraalVM Polyglot Context and captures stdout + result.
     */
    public String evaluateSnippet(String languageId, String code) {
        ByteArrayOutputStream outputBuffer = new ByteArrayOutputStream();
        try (Context context = Context.newBuilder(languageId)
                .option("engine.WarnInterpreterOnly", "false")
                .out(outputBuffer)
                .err(outputBuffer)
                .build()) {
            Value result = context.eval(languageId, code);
            String stdout = outputBuffer.toString(StandardCharsets.UTF_8).strip();
            if (!stdout.isEmpty()) {
                return stdout;
            }
            return result.isNull() ? "" : result.toString();
        }
    }
}
