package com.krystal.modules.render;

import com.krystal.modules.Module;
import java.awt.Color;

public class RadarHUD extends Module {
    public static boolean isActive = false;
    public static int radarSize = 110; // bigger default
    public static int radarRange = 60;
    public static boolean showMobs = false;

    public RadarHUD() {
        super("Radar", "Minimap radar showing nearby entities", Category.RENDER);
        this.color = new Color(50, 200, 50);
    }

    @Override public boolean hasSettings() { return true; }
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; }
}
