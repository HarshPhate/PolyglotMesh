package com.polyglotmesh.execution;

import com.polyglotmesh.config.ExecutionProperties;
import com.polyglotmesh.dto.InteropRequest;
import com.polyglotmesh.dto.InteropResponse;
import com.polyglotmesh.sandbox.BoundedOutputStream;
import com.polyglotmesh.sandbox.SandboxPolicy;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Demonstrates live polyglot data interoperability without JSON serialization:
 * a Java HashMap is passed directly into GraalPy and GraalJS using restricted
 * HostAccess (EXPLICIT + allowMapAccess(true) only).
 */
@Service
public class PolyglotInteropService {

    private static final String DEFAULT_PYTHON_INTEROP = """
            price = shared_data["price"]
            discount = shared_data["discount"]
            discounted_price = round(price * (1.0 - discount / 100.0), 4)
            shared_data["discountedPrice"] = discounted_price
            print(f"Python read Java HashMap -> price={price}, discount={discount}%, discountedPrice={discounted_price}")
            discounted_price
            """;

    private static final String DEFAULT_JS_INTEROP = """
            const discounted = sharedData.discountedPrice;
            const savings = Number((sharedData.price - discounted).toFixed(4));
            sharedData.savings = savings;
            console.log(`JavaScript read shared HashMap -> discountedPrice=${discounted}, savings=${savings}`);
            savings;
            """;

    private final SandboxPolicy sandboxPolicy;
    private final ExecutionProperties properties;

    public PolyglotInteropService(SandboxPolicy sandboxPolicy, ExecutionProperties properties) {
        this.sandboxPolicy = sandboxPolicy;
        this.properties = properties;
    }

    public InteropResponse executeSharedPricingInterop(InteropRequest request) {
        long startNanos = System.nanoTime();

        Map<String, Object> sharedMap = new HashMap<>();
        sharedMap.put("price", request.price());
        sharedMap.put("discount", request.discount());

        Map<String, Object> initialSnapshot = new LinkedHashMap<>(sharedMap);

        String pythonCode = (request.pythonCode() == null || request.pythonCode().isBlank())
                ? DEFAULT_PYTHON_INTEROP
                : request.pythonCode();

        String jsCode = (request.jsCode() == null || request.jsCode().isBlank())
                ? DEFAULT_JS_INTEROP
                : request.jsCode();

        BoundedOutputStream pyOut = new BoundedOutputStream(properties.getMaxOutputBytes());
        BoundedOutputStream pyErr = new BoundedOutputStream(properties.getMaxOutputBytes());
        BoundedOutputStream jsOut = new BoundedOutputStream(properties.getMaxOutputBytes());
        BoundedOutputStream jsErr = new BoundedOutputStream(properties.getMaxOutputBytes());

        try {
            Double pythonDiscountedPrice;
            try (Context pyContext = sandboxPolicy.createRestrictedContext("python", pyOut, pyErr, true)) {
                pyContext.getBindings("python").putMember("shared_data", sharedMap);
                Value pyValue = pyContext.eval("python", pythonCode);
                pythonDiscountedPrice = pyValue.isNumber() ? pyValue.asDouble() : extractDouble(sharedMap.get("discountedPrice"));
            }

            Object jsFinalResult;
            try (Context jsContext = sandboxPolicy.createRestrictedContext("js", jsOut, jsErr, true)) {
                jsContext.getBindings("js").putMember("sharedData", sharedMap);
                Value jsValue = jsContext.eval("js", jsCode);
                jsFinalResult = convertValueToJava(jsValue);
            }

            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            return new InteropResponse(
                    true,
                    initialSnapshot,
                    pythonDiscountedPrice,
                    pyOut.asString().strip(),
                    jsFinalResult,
                    jsOut.asString().strip(),
                    new LinkedHashMap<>(sharedMap),
                    elapsedMs,
                    null,
                    "GraalVM HostAccess.EXPLICIT + allowMapAccess(true) direct Java HashMap sharing (zero JSON serialization)"
            );
        } catch (Exception ex) {
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            return new InteropResponse(
                    false,
                    initialSnapshot,
                    null,
                    pyOut.asString().strip(),
                    null,
                    jsOut.asString().strip(),
                    new LinkedHashMap<>(sharedMap),
                    elapsedMs,
                    ex.getMessage(),
                    "GraalVM HostAccess.EXPLICIT + allowMapAccess(true) direct Java HashMap sharing (zero JSON serialization)"
            );
        }
    }

    private Double extractDouble(Object val) {
        if (val instanceof Number number) {
            return number.doubleValue();
        }
        return null;
    }

    private Object convertValueToJava(Value value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isNumber()) {
            return value.fitsInLong() ? value.asLong() : value.asDouble();
        }
        if (value.isBoolean()) {
            return value.asBoolean();
        }
        if (value.isString()) {
            return value.asString();
        }
        return value.toString();
    }
}
