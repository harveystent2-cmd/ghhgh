package com.krystal.modules.combat;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import java.awt.Color;
import java.util.*;

public class TotemCounter extends Module {
    // Track totem pops per player name
    public static final Map<String, Integer> totemPops = new HashMap<>();
    // Track player health to detect totem pop (health jumps from near-0 back up)
    private final Map<Integer, Float> lastHealth = new HashMap<>();

    public TotemCounter() {
        super("Totem Counter", "Counts totem pops per player", Category.COMBAT);
        this.color = new Color(255, 215, 0);
    }

    @Override public boolean hasSettings() { return false; }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;

        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            int id = p.getId();
            float hp = p.getHealth();
            Float prev = lastHealth.get(id);

            if (prev != null && prev <= 2.0f && hp > 10.0f) {
                // Totem pop detected
                String name = p.getName().getString();
                totemPops.merge(name, 1, Integer::sum);
            }
            lastHealth.put(id, hp);
        }
    }

    @Override
    protected void onDisable() { totemPops.clear(); lastHealth.clear(); }

    public static int getPops(String name) { return totemPops.getOrDefault(name, 0); }
}
