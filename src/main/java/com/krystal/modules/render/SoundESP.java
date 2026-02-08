package com.krystal.modules.render;

import com.krystal.modules.Module;
import java.awt.Color;
import java.util.*;

public class SoundESP extends Module {
    public static boolean isActive = false;
    public static boolean showFootsteps = true;
    public static boolean showExplosions = true;
    public static boolean showChests = true;
    
    // Recent sound events: {x, y, z, time, type(0=step,1=explode,2=chest)}
    public static final List<double[]> recentSounds = Collections.synchronizedList(new ArrayList<>());
    
    public SoundESP() {
        super("Sound ESP", "Shows sound directions on screen", Category.DONUT);
        this.color = new Color(100, 255, 200);
    }
    
    @Override public boolean hasSettings() { return true; }
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; recentSounds.clear(); }
    
    @Override
    public void onTick() {
        if (!isEnabled()) return;
        long now = System.currentTimeMillis();
        recentSounds.removeIf(s -> now - s[3] > 3000);
    }
    
    public static void addSound(double x, double y, double z, int type) {
        if (!isActive) return;
        if (type == 0 && !showFootsteps) return;
        if (type == 1 && !showExplosions) return;
        if (type == 2 && !showChests) return;
        recentSounds.add(new double[]{x, y, z, System.currentTimeMillis(), type});
    }
}
