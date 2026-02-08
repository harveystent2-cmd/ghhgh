package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.entity.BeehiveBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import java.awt.Color;

public class BeehiveESP extends Module {
    public boolean showTracers = false;
    
    public BeehiveESP() {
        super("Beehive ESP", "Highlights bee nests and hives", Category.DONUT);
        this.color = new Color(255, 200, 50);
        this.alpha = 100;
    }
    
    @Override public boolean hasSettings() { return true; }
    
    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;
        
        float delta = context.tickCounter().getTickDelta(true);
        ChunkPos playerChunk = mc.player.getChunkPos();
        int dist = 6;
        
        for (int cx = playerChunk.x - dist; cx <= playerChunk.x + dist; cx++) {
            for (int cz = playerChunk.z - dist; cz <= playerChunk.z + dist; cz++) {
                WorldChunk chunk = mc.world.getChunk(cx, cz);
                if (chunk == null) continue;
                
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof BeehiveBlockEntity)) continue;
                    
                    BlockPos pos = be.getPos();
                    if (mc.player.squaredDistanceTo(pos.getX(), pos.getY(), pos.getZ()) > 6400) continue;
                    
                    Box box = new Box(pos);
                    Color c = new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
                    
                    if (renderMode == 1) {
                        RenderUtils.drawBox(context, box, c);
                    } else {
                        RenderUtils.drawOutline(context, box, color);
                    }
                    
                    if (showTracers) {
                        RenderUtils.drawTracer(context, Vec3d.ofCenter(pos), color, delta);
                    }
                }
            }
        }
    }
}
