package com.krystal.modules.combat;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import java.awt.Color;

public class TargetHUD extends Module {
    public PlayerEntity target = null;
    public float targetHealth = 0f;
    public float animHealth = 0f;
    public long lastHitTime = 0;
    public static boolean showArmor = true;
    public static boolean showHeldItem = true;
    
    public TargetHUD() {
        super("Target HUD", "Shows target info in combat", Category.COMBAT);
        this.color = new Color(255, 100, 100);
    }
    
    @Override public boolean hasSettings() { return true; }
    
    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.world == null) { target = null; return; }
        
        // Find closest player within 6 blocks that we recently hit or is hitting us
        PlayerEntity closest = null;
        double closestDist = 36.0; // 6 blocks squared
        
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            double dist = mc.player.squaredDistanceTo(p);
            if (dist < closestDist) {
                closestDist = dist;
                closest = p;
            }
        }
        
        if (closest != null) {
            target = closest;
            targetHealth = closest.getHealth();
            lastHitTime = System.currentTimeMillis();
        }
        
        // Fade out after 5 seconds of no nearby target
        if (System.currentTimeMillis() - lastHitTime > 5000) {
            target = null;
        }
        
        // Smooth health bar
        if (target != null) {
            animHealth += (targetHealth - animHealth) * 0.15f;
        }
    }
}
