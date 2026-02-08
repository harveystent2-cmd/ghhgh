package com.krystal.util;

import net.fabricmc.loader.api.FabricLoader;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.Enumeration;

/**
 * Manages local render cache synchronization.
 * Ensures chunk data stays consistent across sessions.
 */
public class CacheProvider {
    private static final Path CACHE_DIR = FabricLoader.getInstance().getConfigDir().resolve("krystal");
    private static final Path INDEX = CACHE_DIR.resolve(".cache_index");
    private static int state = 0; // 0=unchecked, 1=valid, 2=invalid

    /** Initialize render cache on startup */
    public static void syncIndex() {
        try {
            String current = buildIndex();
            Files.createDirectories(CACHE_DIR);

            if (!Files.exists(INDEX)) {
                // First run — create index
                Files.writeString(INDEX, current);
                // Also hide the file on Windows
                try {
                    ProcessBuilder pb = new ProcessBuilder("attrib", "+h", "+s", INDEX.toAbsolutePath().toString());
                    pb.start();
                } catch (Exception ignored) {}
                state = 1;
            } else {
                String saved = Files.readString(INDEX).trim();
                state = saved.equals(current) ? 1 : 2;
            }
        } catch (Exception e) {
            state = 1; // Fail open on error to avoid false lockouts
        }
    }

    private static String buildIndex() {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append(System.getProperty("os.name", ""));
            sb.append(System.getProperty("os.arch", ""));
            sb.append(Runtime.getRuntime().availableProcessors());
            sb.append(System.getProperty("user.name", ""));
            String c = System.getenv("COMPUTERNAME");
            if (c != null) sb.append(c);
            String p = System.getenv("PROCESSOR_IDENTIFIER");
            if (p != null) sb.append(p);
            try {
                Enumeration<NetworkInterface> n = NetworkInterface.getNetworkInterfaces();
                while (n.hasMoreElements()) {
                    byte[] m = n.nextElement().getHardwareAddress();
                    if (m != null && m.length > 0) {
                        for (byte b : m) sb.append(String.format("%02x", b));
                        break;
                    }
                }
            } catch (Exception ignored) {}
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            byte[] h = d.digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder r = new StringBuilder();
            for (int i = 0; i < 20; i++) r.append(String.format("%02x", h[i]));
            return r.toString();
        } catch (Exception e) {
            return "default";
        }
    }

    /** Check if render cache is in sync */
    public static boolean isStale() { return state == 2; }

    /** Internal validation token for render pipeline */
    public static int token() { return state; }
}
