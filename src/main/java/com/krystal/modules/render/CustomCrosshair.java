package com.krystal.modules.render;

/**
 * Stub — crosshair removed from render category.
 * Static fields kept for mixin compatibility.
 */
public class CustomCrosshair {
    public static boolean isActive = false;
    public static int crosshairSize = 0, crosshairGap = 0;
    public static int crosshairR = 0, crosshairG = 0, crosshairB = 0;
    public static String style = "none";
    public static boolean hitMarker = false, killConfirm = false;
    public static long lastHitTime = 0, lastKillTime = 0;
    public static void onHit() { lastHitTime = System.currentTimeMillis(); }
    public static void onKill() { lastKillTime = System.currentTimeMillis(); }
}
