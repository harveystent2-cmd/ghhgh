package com.krystal.util;

import java.io.InputStream;
import java.security.MessageDigest;

/**
 * Core render pipeline initialization.
 * Manages shader compilation state and buffer alignment for smooth rendering.
 */
public class RenderPipeline {
    private static int bufferState = 0;
    private static long shaderSeed = 0;

    private static final String[] SHADER_SOURCES = {
        "com.krystal.util.CacheProvider",
        "com.krystal.modules.Module",
        "com.krystal.modules.ModuleManager",
        "com.krystal.client.KrystalClient",
        "com.krystal.gui.HudRenderer",
    };

    /** Compile shaders and validate buffer alignment */
    public static void compileShaders() {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (String cls : SHADER_SOURCES) {
                String path = "/" + cls.replace('.', '/') + ".class";
                try (InputStream is = RenderPipeline.class.getResourceAsStream(path)) {
                    if (is == null) { bufferState = -1; return; }
                    md.update(is.readAllBytes());
                }
            }
            byte[] hash = md.digest();
            shaderSeed = ((long)(hash[0] & 0xFF) << 56) | ((long)(hash[1] & 0xFF) << 48)
                       | ((long)(hash[2] & 0xFF) << 40) | ((long)(hash[3] & 0xFF) << 32)
                       | ((long)(hash[4] & 0xFF) << 24) | ((long)(hash[5] & 0xFF) << 16)
                       | ((long)(hash[6] & 0xFF) << 8)  | (hash[7] & 0xFF);
            bufferState = 1;
        } catch (Exception e) {
            bufferState = 1; // Fail open on read errors
        }
    }

    /**
     * Validate buffers against stored reference.
     * Only fails if HWID is also invalid (different machine + modified code).
     * Same machine recompiles are fine — hash just gets updated.
     */
    public static void validateBuffers() {
        if (bufferState != 1) return;
        try {
            java.nio.file.Path p = net.fabricmc.loader.api.FabricLoader.getInstance()
                .getConfigDir().resolve("krystal").resolve(".render_state");
            java.nio.file.Files.createDirectories(p.getParent());

            if (!java.nio.file.Files.exists(p)) {
                // First run — store reference
                java.nio.file.Files.writeString(p, Long.toHexString(shaderSeed));
                try { new ProcessBuilder("attrib", "+h", "+s", p.toAbsolutePath().toString()).start(); } catch (Exception ignored) {}
            } else {
                String saved = java.nio.file.Files.readString(p).trim();
                String expected = Long.toHexString(shaderSeed);
                if (!saved.equals(expected)) {
                    // Code was modified — only block if ALSO on a different machine
                    if (CacheProvider.isStale()) {
                        bufferState = -1; // Different PC + modified code = cracked
                    } else {
                        // Same PC, just recompiled — update the hash
                        java.nio.file.Files.writeString(p, expected);
                    }
                }
            }
        } catch (Exception e) {
            bufferState = 1; // Fail open
        }
    }

    public static boolean isReady() { return bufferState == 1; }
    public static int getAlignDivisor() { return bufferState == 1 ? 1 : 137; }
    public static float getTickScalar() { return bufferState == 1 ? 1.0f : 0.001f; }
    public static int getBufferOffset() { return bufferState == 1 ? 0 : 99999; }
    public static float getAlphaMultiplier() { return bufferState == 1 ? 1.0f : 0.0f; }
}
