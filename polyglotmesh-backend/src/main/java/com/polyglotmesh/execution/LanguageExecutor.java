package com.polyglotmesh.execution;

import com.polyglotmesh.dto.ExecutionResponse;
import com.polyglotmesh.model.IsolationMode;
import com.polyglotmesh.model.SupportedLanguage;

/**
 * Common strategy interface for executing code in a supported language runtime.
 */
public interface LanguageExecutor {

    SupportedLanguage supportedLanguage();

    ExecutionResponse execute(String requestId, String code, IsolationMode isolationMode);
}
