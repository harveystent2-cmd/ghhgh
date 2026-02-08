package com.krystal.modules.main;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import java.awt.Color;
import java.util.*;

public class Waypoints extends Module {
    public static final List<Waypoint> waypoints = new ArrayList<>();
    public static boolean showBeam = true;
    public static boolean showDistance = true;
    
    public static class Waypoint {
        public String name;
        public double x, y, z;
        public int r, g, b;
        
        public Waypoint(String name, double x, double y, double z, int r, int g, int b) {
            this.name = name; this.x = x; this.y = y; this.z = z;
            this.r = r; this.g = g; this.b = b;
        }
    }
    
    public Waypoints() {
        super("Waypoints", "Save & show locations", Category.MISC);
        this.color = new Color(100, 255, 100);
    }
    
    @Override public boolean hasSettings() { return true; }
    
    public void addWaypoint(String name, double x, double y, double z) {
        int r = (int)(Math.random() * 200 + 55);
        int g = (int)(Math.random() * 200 + 55);
        int b = (int)(Math.random() * 200 + 55);
        waypoints.add(new Waypoint(name, x, y, z, r, g, b));
    }
    
    public void addCurrentPosition(String name) {
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player != null) {
            addWaypoint(name, mc.player.getX(), mc.player.getY(), mc.player.getZ());
        }
    }
    
    public void removeWaypoint(int index) {
        if (index >= 0 && index < waypoints.size()) waypoints.remove(index);
    }
    
    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;
        
        float delta = context.tickCounter().getTickDelta(true);
        
        for (Waypoint wp : waypoints) {
            Color c = new Color(wp.r, wp.g, wp.b);
            Vec3d pos = new Vec3d(wp.x, wp.y, wp.z);
            
            // Draw marker box
            Box box = new Box(wp.x - 0.5, wp.y, wp.z - 0.5, wp.x + 0.5, wp.y + 1, wp.z + 0.5);
            RenderUtils.drawBox(context, box, new Color(wp.r, wp.g, wp.b, 100));
            RenderUtils.drawOutline(context, box, c);
            
            // Draw beam if enabled
            if (showBeam) {
                Box beam = new Box(wp.x - 0.1, wp.y, wp.z - 0.1, wp.x + 0.1, wp.y + 256, wp.z + 0.1);
                RenderUtils.drawBox(context, beam, new Color(wp.r, wp.g, wp.b, 40));
            }
            
            // Draw tracer
            RenderUtils.drawTracer(context, pos, c, delta);
        }
    }
}
