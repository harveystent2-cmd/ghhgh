package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import com.krystal.gui.NotificationManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.TraderLlamaEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import java.awt.Color;
import java.util.HashSet;
import java.util.Set;

public class SuspiciousESP extends Module {
    public boolean showWanderingTrader = true;
    public boolean showLlamas = true;
    public boolean showTracers = true;
    
    private Set<Integer> notifiedEntities = new HashSet<>();
    
    public SuspiciousESP() {
        super("Suspicious ESP", "Highlights suspicious entities", Category.DONUT);
        this.color = new Color(255, 165, 0);
        this.alpha = 100;
        this.notifyMode = 1;
    }
    
    @Override public boolean hasSettings() { return true; }
    
    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;
        
        float delta = context.tickCounter().getTickDelta(true);
        
        for (Entity entity : mc.world.getEntities()) {
            boolean isTarget = false;
            String name = "";
            
            if (showWanderingTrader && entity instanceof WanderingTraderEntity) {
                isTarget = true;
                name = "Wandering Trader";
            }
            if (showLlamas && entity instanceof TraderLlamaEntity) {
                isTarget = true;
                name = "Trader Llama";
            }
            
            if (!isTarget) continue;
            
            if (notifyMode > 0 && !notifiedEntities.contains(entity.getId())) {
                NotificationManager.notify(name + " nearby!", notifyMode);
                notifiedEntities.add(entity.getId());
            }
            
            double x = entity.prevX + (entity.getX() - entity.prevX) * delta;
            double y = entity.prevY + (entity.getY() - entity.prevY) * delta;
            double z = entity.prevZ + (entity.getZ() - entity.prevZ) * delta;
            
            Box box = entity.getBoundingBox();
            box = new Box(x - box.getLengthX()/2, y, z - box.getLengthZ()/2,
                         x + box.getLengthX()/2, y + box.getLengthY(), z + box.getLengthZ()/2);
            
            Color c = new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
            
            if (renderMode == 1) {
                RenderUtils.drawGlowBox(context, box, c);
            } else {
                RenderUtils.drawGlowOutline(context, box, color);
            }
            
            if (showTracers) {
                RenderUtils.drawGlowTracer(context, new Vec3d(x, y + box.getLengthY()/2, z), color, delta);
            }
        }
    }
    
    @Override protected void onDisable() { notifiedEntities.clear(); }
}
