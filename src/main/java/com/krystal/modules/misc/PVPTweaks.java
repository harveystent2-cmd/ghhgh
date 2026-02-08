package com.krystal.modules.misc;

import com.krystal.modules.Module;
import java.awt.Color;

public class PVPTweaks extends Module {
    public static boolean noParticles = true;
    public static boolean noCameraShake = true;
    public static boolean noFireOverlay = true;
    public static boolean lowFire = true;
    public static boolean noBobbing = true;
    
    // Static access for mixins
    public static boolean isActive = false;
    
    public PVPTweaks() {
        super("PVP Tweaks", "FPS boost & cleaner PVP visuals", Category.MISC);
        this.color = new Color(255, 80, 80);
    }
    
    @Override public boolean hasSettings() { return true; }
    
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; }
    
    @Override
    public void onTick() {
        if (!isEnabled()) return;
        isActive = true;
        
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        if (mc == null || mc.options == null) return;
        
        // Force off view bobbing for smoother gameplay
        if (noBobbing && mc.options.getBobView().getValue()) {
            mc.options.getBobView().setValue(false);
        }
    }
}
