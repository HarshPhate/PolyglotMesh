package com.polyglotmesh.execution;

import com.polyglotmesh.config.ExecutionProperties;
import com.polyglotmesh.model.SupportedLanguage;
import com.polyglotmesh.sandbox.ActiveExecutionRegistry;
import com.polyglotmesh.sandbox.SandboxPolicy;
import org.springframework.stereotype.Service;

/**
 * Executes ECMAScript/JavaScript code using GraalJS inside a sandboxed GraalVM Context.
 */
@Service
public class JavaScriptLanguageExecutor extends AbstractGraalExecutor {

    public JavaScriptLanguageExecutor(
            SandboxPolicy sandboxPolicy,
            ActiveExecutionRegistry executionRegistry,
            ExecutionProperties properties
    ) {
        super(sandboxPolicy, executionRegistry, properties);
    }

    @Override
    public SupportedLanguage supportedLanguage() {
        return SupportedLanguage.JS;
    }
}
