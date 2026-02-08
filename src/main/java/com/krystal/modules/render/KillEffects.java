package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import java.awt.Color;
import java.util.*;

public class KillEffects extends Module {
    public static int effectType = 0; // 0=lightning, 1=ring, 2=fireworks
    public static final String[] EFFECT_NAMES = {"Lightning", "Ring", "Fireworks"};
    
    // Track entities health to detect kills
    private final Map<Integer, Float> trackedHealth = new HashMap<>();
    
    // Active kill effect positions for ring rendering
    public static final List<long[]> killPositions = new ArrayList<>(); // {x*1000, y*1000, z*1000, time}
    
    public KillEffects() {
        super("Kill Effects", "Visual effects on kills", Category.RENDER);
        this.color = new Color(255, 50, 50);
    }
    
    @Override public boolean hasSettings() { return true; }
    
    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.world == null) return;
        
        // Clean old kill effects
        long now = System.currentTimeMillis();
        killPositions.removeIf(p -> now - p[3] > 2000);
        
        // Track nearby player health
        Map<Integer, Float> newHealth = new HashMap<>();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            if (mc.player.squaredDistanceTo(p) > 400) continue; // 20 block range
            
            float hp = p.getHealth();
            int id = p.getId();
            newHealth.put(id, hp);
            
            Float prevHp = trackedHealth.get(id);
            if (prevHp != null && prevHp > 0 && hp <= 0) {
                // Kill detected!
                triggerKillEffect(mc, p);
            }
        }
        trackedHealth.clear();
        trackedHealth.putAll(newHealth);
    }
    
    private void triggerKillEffect(MinecraftClient mc, LivingEntity target) {
        double x = target.getX();
        double y = target.getY();
        double z = target.getZ();
        
        killPositions.add(new long[]{
            (long)(x * 1000), (long)(y * 1000), (long)(z * 1000), System.currentTimeMillis()
        });
        
        if (mc.world == null) return;
        
        switch (effectType) {
            case 0: // Lightning burst
                for (int i = 0; i < 30; i++) {
                    double ox = (Math.random() - 0.5) * 2;
                    double oy = Math.random() * 2.5;
                    double oz = (Math.random() - 0.5) * 2;
                    mc.world.addParticle(ParticleTypes.ELECTRIC_SPARK, x + ox, y + oy, z + oz, 0, 0.1, 0);
                }
                for (int i = 0; i < 10; i++) {
                    mc.world.addParticle(ParticleTypes.FLASH, x, y + 1, z, 0, 0, 0);
                }
                break;
            case 1: // Ring
                for (int i = 0; i < 40; i++) {
                    double angle = (i / 40.0) * Math.PI * 2;
                    double rx = Math.cos(angle) * 2;
                    double rz = Math.sin(angle) * 2;
                    mc.world.addParticle(ParticleTypes.END_ROD, x + rx, y + 0.1, z + rz, 0, 0.2, 0);
                }
                break;
            case 2: // Fireworks
                for (int i = 0; i < 50; i++) {
                    double ox = (Math.random() - 0.5) * 3;
                    double oy = Math.random() * 3;
                    double oz = (Math.random() - 0.5) * 3;
                    mc.world.addParticle(ParticleTypes.FIREWORK, x + ox, y + oy, z + oz,
                        (Math.random() - 0.5) * 0.3, Math.random() * 0.3, (Math.random() - 0.5) * 0.3);
                }
                break;
        }
    }
}
