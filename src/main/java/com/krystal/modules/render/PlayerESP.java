package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import java.awt.Color;

public class PlayerESP extends Module {
    public boolean showBox = true;
    public boolean showTracers = true;
    
    public PlayerESP() {
        super("Player ESP", "Highlights players", Category.DONUT);
        this.color = new Color(255, 0, 0);
        this.alpha = 100;
    }
    
    @Override public boolean hasSettings() { return true; }
    
    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;
        
        float delta = context.tickCounter().getTickDelta(true);
        
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == mc.player) continue;
            
            double x = player.prevX + (player.getX() - player.prevX) * delta;
            double y = player.prevY + (player.getY() - player.prevY) * delta;
            double z = player.prevZ + (player.getZ() - player.prevZ) * delta;
            
            Box box = new Box(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
            Color c = new Color(color.getRed(), color.getGreen(), color.getBlue(), getRenderAlpha());
            
            if (showBox) {
                if (renderMode == 1) {
                    RenderUtils.drawGlowBox(context, box, c);
                } else {
                    RenderUtils.drawGlowOutline(context, box, color);
                }
            }
            
            if (showTracers) {
                RenderUtils.drawGlowTracer(context, new Vec3d(x, y + 0.9, z), color, delta);
            }
        }
    }
}
