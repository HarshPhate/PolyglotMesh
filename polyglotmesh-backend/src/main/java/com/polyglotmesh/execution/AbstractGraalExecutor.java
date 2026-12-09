package com.polyglotmesh.execution;

import com.polyglotmesh.config.ExecutionProperties;
import com.polyglotmesh.dto.ExecutionResponse;
import com.polyglotmesh.model.IsolationMode;
import com.polyglotmesh.model.SupportedLanguage;
import com.polyglotmesh.sandbox.ActiveExecutionRegistry;
import com.polyglotmesh.sandbox.BoundedOutputStream;
import com.polyglotmesh.sandbox.SandboxPolicy;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.PolyglotException;
import org.graalvm.polyglot.Value;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Shared GraalVM Polyglot execution template handling sandbox creation, bounded stdout/stderr
 * capture, timeout/cancellation registration, and safe error classification.
 */
public abstract class AbstractGraalExecutor implements LanguageExecutor {

    private final SandboxPolicy sandboxPolicy;
    private final ActiveExecutionRegistry executionRegistry;
    private final ExecutionProperties properties;

    protected AbstractGraalExecutor(
            SandboxPolicy sandboxPolicy,
            ActiveExecutionRegistry executionRegistry,
            ExecutionProperties properties
    ) {
        this.sandboxPolicy = sandboxPolicy;
        this.executionRegistry = executionRegistry;
        this.properties = properties;
    }

    @Override
    public ExecutionResponse execute(String requestId, String code, IsolationMode isolationMode) {
        if (isolationMode == IsolationMode.CONTAINER) {
            return new ExecutionResponse(
                    requestId,
                    supportedLanguage().id(),
                    false,
                    "",
                    "Container isolation mode is not active for in-JVM Polyglot runtimes; "
                            + "GraalVM contexts execute with IOAccess.NONE, EnvironmentAccess.NONE, "
                            + "statement limits, and host lookup disabled.",
                    "POLICY_ERROR",
                    0L,
                    0L,
                    false,
                    isolationMode.id(),
                    Instant.now()
            );
        }

        SupportedLanguage language = supportedLanguage();
        BoundedOutputStream stdout = new BoundedOutputStream(properties.getMaxOutputBytes());
        BoundedOutputStream stderr = new BoundedOutputStream(properties.getMaxOutputBytes());

        long startNanos = System.nanoTime();
        ActiveExecutionRegistry.ExecutionHandle handle = null;

        try (Context context = sandboxPolicy.createRestrictedContext(language.id(), stdout, stderr, false)) {
            handle = executionRegistry.registerContext(requestId, context, properties.getTimeoutMs());

            Value evalResult = context.eval(language.id(), code);
            long elapsedNanos = System.nanoTime() - startNanos;
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(elapsedNanos);

            String combinedOutput = buildOutput(stdout.asString(), evalResult);
            String errOutput = stderr.asString().strip();

            return new ExecutionResponse(
                    requestId,
                    language.id(),
                    true,
                    combinedOutput,
                    errOutput.isEmpty() ? null : errOutput,
                    null,
                    elapsedMs,
                    elapsedNanos,
                    false,
                    IsolationMode.GRAAL_CONTEXT.id(),
                    Instant.now()
            );
        } catch (PolyglotException ex) {
            long elapsedNanos = System.nanoTime() - startNanos;
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(elapsedNanos);
            return mapPolyglotException(requestId, language, ex, handle, stdout, stderr, elapsedMs, elapsedNanos);
        } catch (Exception ex) {
            long elapsedNanos = System.nanoTime() - startNanos;
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(elapsedNanos);
            return new ExecutionResponse(
                    requestId,
                    language.id(),
                    false,
                    stdout.asString().strip(),
                    "Execution failed: " + sanitizeMessage(ex.getMessage()),
                    "RUNTIME_ERROR",
                    elapsedMs,
                    elapsedNanos,
                    false,
                    IsolationMode.GRAAL_CONTEXT.id(),
                    Instant.now()
            );
        } finally {
            executionRegistry.unregister(requestId);
        }
    }

    private ExecutionResponse mapPolyglotException(
            String requestId,
            SupportedLanguage language,
            PolyglotException ex,
            ActiveExecutionRegistry.ExecutionHandle handle,
            BoundedOutputStream stdout,
            BoundedOutputStream stderr,
            long elapsedMs,
            long elapsedNanos
    ) {
        String partialOut = stdout.asString().strip();
        String errStream = stderr.asString().strip();

        if (handle != null && handle.isTimedOut()) {
            return new ExecutionResponse(
                    requestId, language.id(), false, partialOut,
                    "Execution timed out after " + properties.getTimeoutMs() + " ms.",
                    "TIMEOUT", elapsedMs, elapsedNanos, true,
                    IsolationMode.GRAAL_CONTEXT.id(), Instant.now()
            );
        }

        if (ex.isCancelled() || (handle != null && handle.isCancelled())) {
            boolean resourceExhausted = ex.isResourceExhausted();
            String errorType = resourceExhausted ? "RESOURCE_LIMIT" : "CANCELLED";
            String message = resourceExhausted
                    ? "Execution terminated: exceeded statement limit (" + properties.getStatementLimit() + ")."
                    : "Execution was cancelled.";
            return new ExecutionResponse(
                    requestId, language.id(), false, partialOut,
                    message, errorType, elapsedMs, elapsedNanos, true,
                    IsolationMode.GRAAL_CONTEXT.id(), Instant.now()
            );
        }

        if (ex.isResourceExhausted()) {
            return new ExecutionResponse(
                    requestId, language.id(), false, partialOut,
                    "Resource limit exceeded: " + sanitizeMessage(ex.getMessage()),
                    "RESOURCE_LIMIT", elapsedMs, elapsedNanos, false,
                    IsolationMode.GRAAL_CONTEXT.id(), Instant.now()
            );
        }

        String errorType = ex.isSyntaxError() ? "SYNTAX_ERROR" : "RUNTIME_ERROR";
        String detail = sanitizeMessage(ex.getMessage());
        if (ex.getSourceLocation() != null) {
            detail = "Line " + ex.getSourceLocation().getStartLine() + ": " + detail;
        }
        if (!errStream.isEmpty() && !detail.contains(errStream)) {
            detail = errStream + "\n" + detail;
        }

        return new ExecutionResponse(
                requestId, language.id(), false, partialOut,
                detail, errorType, elapsedMs, elapsedNanos, false,
                IsolationMode.GRAAL_CONTEXT.id(), Instant.now()
        );
    }

    private String buildOutput(String stdoutText, Value evalResult) {
        String trimmedOut = stdoutText == null ? "" : stdoutText.strip();
        if (!trimmedOut.isEmpty()) {
            return trimmedOut;
        }
        if (evalResult == null || evalResult.isNull()) {
            return "";
        }
        return evalResult.toString();
    }

    private String sanitizeMessage(String message) {
        if (message == null || message.isBlank()) {
            return "Unknown execution error.";
        }
        return message.strip();
    }
}
