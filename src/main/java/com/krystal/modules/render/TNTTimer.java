package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import java.awt.Color;
import java.util.*;

public class TNTTimer extends Module {
    public static boolean isActive = false;
    public static boolean showCrystals = true;

    // Track TNT fuse times (entity id -> spawn tick)
    private final Map<Integer, Integer> tntSpawnTick = new HashMap<>();

    public TNTTimer() {
        super("TNT Timer", "Countdown above lit TNT & crystals", Category.RENDER);
        this.color = new Color(255, 80, 50);
    }

    @Override public boolean hasSettings() { return true; }
    @Override protected void onEnable() { isActive = true; tntSpawnTick.clear(); }
    @Override protected void onDisable() { isActive = false; tntSpawnTick.clear(); }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null) return;

        Set<Integer> alive = new HashSet<>();
        for (Entity e : mc.world.getEntities()) {
            if (e instanceof TntEntity) {
                int id = e.getId();
                alive.add(id);
                tntSpawnTick.putIfAbsent(id, mc.world.getTime() > Integer.MAX_VALUE ? 0 : (int) mc.world.getTime());
            }
        }
        tntSpawnTick.entrySet().removeIf(entry -> !alive.contains(entry.getKey()));
    }

    /**
     * Get remaining fuse ticks for a TNT entity.
     * TNT default fuse = 80 ticks (4 seconds).
     */
    public float getFuseSeconds(TntEntity tnt) {
        int fuse = tnt.getFuse();
        return fuse / 20f;
    }

    public Map<Integer, Integer> getTntSpawnTick() { return tntSpawnTick; }
}
