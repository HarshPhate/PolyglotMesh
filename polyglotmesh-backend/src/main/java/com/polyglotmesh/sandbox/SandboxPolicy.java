package com.polyglotmesh.sandbox;

import com.polyglotmesh.config.ExecutionProperties;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.EnvironmentAccess;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.PolyglotAccess;
import org.graalvm.polyglot.ResourceLimits;
import org.graalvm.polyglot.io.IOAccess;
import org.springframework.stereotype.Component;

import java.io.OutputStream;

/**
 * Builds strictly sandboxed GraalVM Polyglot Context instances without relying on
 * the deprecated Java Security Manager.
 */
@Component
public class SandboxPolicy {

    private final ExecutionProperties properties;
    private final HostAccess strictHostAccess;
    private final HostAccess interopMapHostAccess;

    public SandboxPolicy(ExecutionProperties properties) {
        this.properties = properties;
        this.strictHostAccess = HostAccess.EXPLICIT;
        this.interopMapHostAccess = HostAccess.newBuilder(HostAccess.EXPLICIT)
                .allowMapAccess(true)
                .allowListAccess(true)
                .build();
    }

    /**
     * Creates a restricted Context with zero host class lookup, zero host filesystem/network I/O,
     * zero environment variable access, zero thread/process spawning, and a statement execution cap.
     */
    public Context createRestrictedContext(
            String languageId,
            OutputStream stdout,
            OutputStream stderr,
            boolean allowSharedMapAccess
    ) {
        ResourceLimits limits = ResourceLimits.newBuilder()
                .statementLimit(properties.getStatementLimit(), null)
                .build();

        HostAccess hostAccess = allowSharedMapAccess ? interopMapHostAccess : strictHostAccess;

        return Context.newBuilder(languageId)
                .allowAllAccess(false)
                .allowHostAccess(hostAccess)
                .allowHostClassLookup(className -> false)
                .allowHostClassLoading(false)
                .allowCreateThread(false)
                .allowCreateProcess(false)
                .allowNativeAccess(false)
                .allowPolyglotAccess(PolyglotAccess.NONE)
                .allowIO(IOAccess.NONE)
                .allowEnvironmentAccess(EnvironmentAccess.NONE)
                .resourceLimits(limits)
                .option("engine.WarnInterpreterOnly", "false")
                .out(stdout)
                .err(stderr)
                .build();
    }
}
