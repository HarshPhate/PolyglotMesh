package com.polyglotmesh.sandbox;

import com.polyglotmesh.config.ExecutionProperties;
import com.polyglotmesh.dto.ExecutionResponse;
import com.polyglotmesh.model.IsolationMode;
import com.polyglotmesh.model.SupportedLanguage;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * Executes code in an isolated OS child process (with cleared environment, memory cap,
 * dedicated temp directory, and hard process termination) or an ephemeral Docker container
 * when container isolation is explicitly enabled.
 */
@Component
public class ProcessIsolationRunner {

    private static final Pattern PUBLIC_CLASS_PATTERN = Pattern.compile("\\bpublic\\s+class\\s+([A-Za-z_][A-Za-z0-9_]*)");
    private static final Pattern ANY_CLASS_PATTERN = Pattern.compile("\\bclass\\s+([A-Za-z_][A-Za-z0-9_]*)");

    private final ExecutionProperties properties;
    private final ActiveExecutionRegistry registry;

    public ProcessIsolationRunner(ExecutionProperties properties, ActiveExecutionRegistry registry) {
        this.properties = properties;
        this.registry = registry;
    }

    /**
     * Compiles Java source with JDK 21 javac and runs it inside an isolated JVM child process
     * with restricted memory (-Xmx128m), cleared environment variables, and watchdog timeout.
     */
    public ExecutionResponse executeJavaProcess(String requestId, String code, IsolationMode mode) {
        if (mode == IsolationMode.CONTAINER) {
            return executeInContainer(requestId, SupportedLanguage.JAVA, code);
        }

        long startNanos = System.nanoTime();
        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("polyglotmesh-java-");
            PreparedJavaSource prepared = prepareJavaSource(code);
            Path sourceFile = workDir.resolve(prepared.className() + ".java");
            Files.writeString(sourceFile, prepared.source(), StandardCharsets.UTF_8);

            CompilationResult compilation = compileJava(workDir, sourceFile);
            if (!compilation.success()) {
                long elapsedNanos = System.nanoTime() - startNanos;
                return new ExecutionResponse(
                        requestId,
                        SupportedLanguage.JAVA.id(),
                        false,
                        "",
                        compilation.errorMessage(),
                        "SYNTAX_ERROR",
                        TimeUnit.NANOSECONDS.toMillis(elapsedNanos),
                        elapsedNanos,
                        false,
                        IsolationMode.OS_PROCESS.id(),
                        Instant.now()
                );
            }

            List<String> command = List.of(
                    resolveJavaBinary(),
                    "-Xmx128m",
                    "-Xms16m",
                    "-XX:+ExitOnOutOfMemoryError",
                    "-cp",
                    workDir.toAbsolutePath().toString(),
                    prepared.className()
            );

            return runIsolatedCommand(
                    requestId,
                    SupportedLanguage.JAVA,
                    command,
                    workDir,
                    IsolationMode.OS_PROCESS,
                    startNanos
            );
        } catch (IOException ex) {
            long elapsedNanos = System.nanoTime() - startNanos;
            return new ExecutionResponse(
                    requestId,
                    SupportedLanguage.JAVA.id(),
                    false,
                    "",
                    "Failed to prepare isolated Java workspace: " + ex.getMessage(),
                    "RUNTIME_ERROR",
                    TimeUnit.NANOSECONDS.toMillis(elapsedNanos),
                    elapsedNanos,
                    false,
                    IsolationMode.OS_PROCESS.id(),
                    Instant.now()
            );
        } finally {
            deleteDirectoryQuietly(workDir);
        }
    }

    /**
     * Runs code inside an ephemeral hardened Docker container (--network=none, --read-only,
     * --cap-drop=ALL, --memory=256m, --cpus=0.5, --pids-limit=64) when container isolation is enabled.
     */
    public ExecutionResponse executeInContainer(String requestId, SupportedLanguage language, String code) {
        long startNanos = System.nanoTime();
        if (!properties.isContainerIsolationEnabled()) {
            long elapsedNanos = System.nanoTime() - startNanos;
            return new ExecutionResponse(
                    requestId,
                    language.id(),
                    false,
                    "",
                    "Container isolation mode is disabled (CONTAINER_ISOLATION_ENABLED=false). "
                            + "Use graal_context or os_process, or mount the Docker socket with CONTAINER_ISOLATION_ENABLED=true.",
                    "POLICY_ERROR",
                    TimeUnit.NANOSECONDS.toMillis(elapsedNanos),
                    elapsedNanos,
                    false,
                    IsolationMode.CONTAINER.id(),
                    Instant.now()
            );
        }

        if (language != SupportedLanguage.JAVA) {
            long elapsedNanos = System.nanoTime() - startNanos;
            return new ExecutionResponse(
                    requestId,
                    language.id(),
                    false,
                    "",
                    "Ephemeral container mode currently launches JDK 21 workers for Java; "
                            + "Python and JavaScript execute inside hardened in-JVM GraalVM sandboxes.",
                    "POLICY_ERROR",
                    TimeUnit.NANOSECONDS.toMillis(elapsedNanos),
                    elapsedNanos,
                    false,
                    IsolationMode.CONTAINER.id(),
                    Instant.now()
            );
        }

        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("polyglotmesh-container-");
            PreparedJavaSource prepared = prepareJavaSource(code);
            Files.writeString(workDir.resolve(prepared.className() + ".java"), prepared.source(), StandardCharsets.UTF_8);

            List<String> command = List.of(
                    "docker", "run", "--rm",
                    "--network=none",
                    "--read-only",
                    "--cap-drop=ALL",
                    "--security-opt=no-new-privileges:true",
                    "--pids-limit=64",
                    "--memory=256m",
                    "--cpus=0.5",
                    "-v", workDir.toAbsolutePath() + ":/workspace:ro",
                    "--tmpfs", "/tmp:rw,noexec,nosuid,size=32m",
                    properties.getContainerWorkerImage(),
                    "sh", "-c",
                    "cp /workspace/" + prepared.className() + ".java /tmp/ && cd /tmp && javac "
                            + prepared.className() + ".java && java -Xmx128m " + prepared.className()
            );

            return runIsolatedCommand(
                    requestId,
                    language,
                    command,
                    workDir,
                    IsolationMode.CONTAINER,
                    startNanos
            );
        } catch (IOException ex) {
            long elapsedNanos = System.nanoTime() - startNanos;
            return new ExecutionResponse(
                    requestId,
                    language.id(),
                    false,
                    "",
                    "Container sandbox failed to start: " + ex.getMessage(),
                    "RUNTIME_ERROR",
                    TimeUnit.NANOSECONDS.toMillis(elapsedNanos),
                    elapsedNanos,
                    false,
                    IsolationMode.CONTAINER.id(),
                    Instant.now()
            );
        } finally {
            deleteDirectoryQuietly(workDir);
        }
    }

    private ExecutionResponse runIsolatedCommand(
            String requestId,
            SupportedLanguage language,
            List<String> command,
            Path workDir,
            IsolationMode mode,
            long startNanos
    ) {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(workDir.toFile());
        builder.environment().clear();

        BoundedOutputStream stdout = new BoundedOutputStream(properties.getMaxOutputBytes());
        BoundedOutputStream stderr = new BoundedOutputStream(properties.getMaxOutputBytes());
        ActiveExecutionRegistry.ExecutionHandle handle = null;

        try {
            Process process = builder.start();
            handle = registry.registerProcess(requestId, process, properties.getTimeoutMs());

            Thread outReader = streamDrainThread(process.getInputStream(), stdout);
            Thread errReader = streamDrainThread(process.getErrorStream(), stderr);
            outReader.start();
            errReader.start();

            int exitCode = process.waitFor();
            outReader.join(1000L);
            errReader.join(1000L);

            long elapsedNanos = System.nanoTime() - startNanos;
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(elapsedNanos);

            if (handle.isTimedOut()) {
                return new ExecutionResponse(
                        requestId, language.id(), false, stdout.asString().strip(),
                        "Execution timed out after " + properties.getTimeoutMs() + " ms.",
                        "TIMEOUT", elapsedMs, elapsedNanos, true, mode.id(), Instant.now()
                );
            }
            if (handle.isCancelled()) {
                return new ExecutionResponse(
                        requestId, language.id(), false, stdout.asString().strip(),
                        "Execution was cancelled by user.",
                        "CANCELLED", elapsedMs, elapsedNanos, true, mode.id(), Instant.now()
                );
            }

            String outText = stdout.asString().strip();
            String errText = stderr.asString().strip();
            boolean ok = exitCode == 0;

            return new ExecutionResponse(
                    requestId,
                    language.id(),
                    ok,
                    outText,
                    ok ? null : (errText.isEmpty() ? "Process exited with code " + exitCode : errText),
                    ok ? null : "RUNTIME_ERROR",
                    elapsedMs,
                    elapsedNanos,
                    false,
                    mode.id(),
                    Instant.now()
            );
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            long elapsedNanos = System.nanoTime() - startNanos;
            return new ExecutionResponse(
                    requestId, language.id(), false, "",
                    "Execution thread was interrupted.", "CANCELLED",
                    TimeUnit.NANOSECONDS.toMillis(elapsedNanos), elapsedNanos,
                    true, mode.id(), Instant.now()
            );
        } catch (IOException ex) {
            long elapsedNanos = System.nanoTime() - startNanos;
            return new ExecutionResponse(
                    requestId, language.id(), false, "",
                    "Failed to launch isolated process: " + ex.getMessage(),
                    "RUNTIME_ERROR", TimeUnit.NANOSECONDS.toMillis(elapsedNanos), elapsedNanos,
                    false, mode.id(), Instant.now()
            );
        } finally {
            registry.unregister(requestId);
        }
    }

    private Thread streamDrainThread(InputStream stream, BoundedOutputStream target) {
        Thread thread = new Thread(() -> {
            byte[] buf = new byte[4096];
            try {
                int read;
                while ((read = stream.read(buf)) != -1) {
                    target.write(buf, 0, read);
                }
            } catch (IOException ignored) {
                // Stream closed when process exits or is destroyed.
            }
        });
        thread.setDaemon(true);
        return thread;
    }

    private CompilationResult compileJava(Path workDir, Path sourceFile) throws IOException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            return new CompilationResult(false, "JDK compiler (javac) is unavailable in this runtime.");
        }
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
            Iterable<? extends JavaFileObject> units = fileManager.getJavaFileObjectsFromFiles(List.of(sourceFile.toFile()));
            List<String> options = List.of("-d", workDir.toAbsolutePath().toString());
            JavaCompiler.CompilationTask task = compiler.getTask(null, fileManager, diagnostics, options, null, units);
            boolean success = Boolean.TRUE.equals(task.call());
            if (success) {
                return new CompilationResult(true, null);
            }
            StringBuilder errors = new StringBuilder();
            for (Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
                if (diagnostic.getKind() == Diagnostic.Kind.ERROR) {
                    errors.append("Line ").append(diagnostic.getLineNumber())
                            .append(": ").append(diagnostic.getMessage(null)).append('\n');
                }
            }
            return new CompilationResult(false, errors.toString().strip());
        }
    }

    private PreparedJavaSource prepareJavaSource(String rawCode) {
        Matcher publicMatcher = PUBLIC_CLASS_PATTERN.matcher(rawCode);
        if (publicMatcher.find()) {
            return new PreparedJavaSource(publicMatcher.group(1), rawCode);
        }
        Matcher classMatcher = ANY_CLASS_PATTERN.matcher(rawCode);
        if (classMatcher.find()) {
            return new PreparedJavaSource(classMatcher.group(1), rawCode);
        }
        String wrapped = """
                public class Main {
                    public static void main(String[] args) throws Exception {
                %s
                    }
                }
                """.formatted(rawCode.indent(8).stripTrailing());
        return new PreparedJavaSource("Main", wrapped);
    }

    private String resolveJavaBinary() {
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }

    private void deleteDirectoryQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (var walk = Files.walk(dir)) {
            List<Path> paths = new ArrayList<>();
            walk.sorted(Comparator.reverseOrder()).forEach(paths::add);
            for (Path path : paths) {
                Files.deleteIfExists(path);
            }
        } catch (IOException ignored) {
            // Best-effort temp cleanup.
        }
    }

    private record PreparedJavaSource(String className, String source) {
    }

    private record CompilationResult(boolean success, String errorMessage) {
    }
}
