package com.krystal.modules.combat;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import java.awt.Color;
import java.util.*;

public class PearlTracker extends Module {
    private final Map<Integer, List<double[]>> pearlTrails = new HashMap<>();
    private final Map<Integer, Long> pearlLandTime = new HashMap<>();

    public PearlTracker() {
        super("Pearl Tracker", "Tracks ender pearl paths", Category.COMBAT);
        this.color = new Color(128, 0, 255);
    }

    @Override public boolean hasSettings() { return false; }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null) return;

        Set<Integer> alive = new HashSet<>();
        for (Entity e : mc.world.getEntities()) {
            if (e instanceof EnderPearlEntity) {
                int id = e.getId();
                alive.add(id);
                pearlLandTime.remove(id);
                List<double[]> trail = pearlTrails.computeIfAbsent(id, k -> new ArrayList<>());
                trail.add(new double[]{e.getX(), e.getY(), e.getZ()});
                if (trail.size() > 200) trail.remove(0);
            }
        }

        // Mark landed pearls for cleanup after 3 seconds
        long now = System.currentTimeMillis();
        for (int id : new ArrayList<>(pearlTrails.keySet())) {
            if (!alive.contains(id)) {
                pearlLandTime.putIfAbsent(id, now);
                if (now - pearlLandTime.get(id) > 3000) {
                    pearlTrails.remove(id);
                    pearlLandTime.remove(id);
                }
            }
        }
    }

    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;

        Color c = new Color(128, 0, 255);
        for (List<double[]> trail : pearlTrails.values()) {
            if (trail.size() < 2) continue;

            // Draw landing marker at last position
            double[] last = trail.get(trail.size() - 1);
            Box marker = new Box(last[0] - 0.25, last[1], last[2] - 0.25, last[0] + 0.25, last[1] + 0.25, last[2] + 0.25);
            RenderUtils.drawBox(context, marker, new Color(128, 0, 255, 80));
            RenderUtils.drawOutline(context, marker, c);

            // Draw tracer to landing
            float delta = context.tickCounter().getTickDelta(true);
            RenderUtils.drawTracer(context, new Vec3d(last[0], last[1], last[2]), c, delta);
        }
    }

    @Override
    protected void onDisable() { pearlTrails.clear(); pearlLandTime.clear(); }
}
