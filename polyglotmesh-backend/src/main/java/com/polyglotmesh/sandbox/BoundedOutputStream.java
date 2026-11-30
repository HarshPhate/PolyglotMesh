package com.polyglotmesh.sandbox;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Thread-safe OutputStream that caps captured bytes to prevent memory exhaustion
 * from infinite print loops or output bombs.
 */
public class BoundedOutputStream extends OutputStream {

    private final int maxBytes;
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private boolean truncated = false;

    public BoundedOutputStream(int maxBytes) {
        this.maxBytes = Math.max(256, maxBytes);
    }

    @Override
    public synchronized void write(int b) {
        if (buffer.size() < maxBytes) {
            buffer.write(b);
        } else {
            truncated = true;
        }
    }

    @Override
    public synchronized void write(byte[] b, int off, int len) {
        if (b == null || len <= 0) {
            return;
        }
        int remaining = maxBytes - buffer.size();
        if (remaining <= 0) {
            truncated = true;
            return;
        }
        int toWrite = Math.min(len, remaining);
        buffer.write(b, off, toWrite);
        if (toWrite < len) {
            truncated = true;
        }
    }

    public synchronized boolean isTruncated() {
        return truncated;
    }

    public synchronized String asString() {
        String text = buffer.toString(StandardCharsets.UTF_8);
        if (truncated) {
            return text + "\n[Output truncated at " + maxBytes + " bytes]";
        }
        return text;
    }
}
