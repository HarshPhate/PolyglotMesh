package com.polyglotmesh.execution;

import com.polyglotmesh.dto.ExecutionResponse;
import com.polyglotmesh.model.IsolationMode;
import com.polyglotmesh.model.SupportedLanguage;
import com.polyglotmesh.sandbox.ProcessIsolationRunner;
import org.springframework.stereotype.Service;

/**
 * Executes Java code by compiling with JDK 21 javac and running in an isolated child JVM process
 * (since GraalVM Polyglot Maven Central community artifacts provide Python/JS guest runtimes, not Espresso).
 */
@Service
public class JavaLanguageExecutor implements LanguageExecutor {

    private final ProcessIsolationRunner processIsolationRunner;

    public JavaLanguageExecutor(ProcessIsolationRunner processIsolationRunner) {
        this.processIsolationRunner = processIsolationRunner;
    }

    @Override
    public SupportedLanguage supportedLanguage() {
        return SupportedLanguage.JAVA;
    }

    @Override
    public ExecutionResponse execute(String requestId, String code, IsolationMode isolationMode) {
        IsolationMode effectiveMode = isolationMode == IsolationMode.GRAAL_CONTEXT
                ? IsolationMode.OS_PROCESS
                : isolationMode;
        return processIsolationRunner.executeJavaProcess(requestId, code, effectiveMode);
    }
}
