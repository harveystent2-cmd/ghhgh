package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.entity.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import java.awt.Color;

public class StorageESP extends Module {
    public boolean showChests = true;
    public boolean showEnderChests = true;
    public boolean showShulkers = true;
    public boolean showBarrels = true;
    public boolean showHoppers = true;
    public boolean showTracers = false;
    
    public StorageESP() {
        super("Storage ESP", "Highlights storage blocks", Category.DONUT);
        this.color = new Color(255, 200, 0);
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
        int dist = Math.min(mc.options.getViewDistance().getValue(), 6);
        
        for (int cx = playerChunk.x - dist; cx <= playerChunk.x + dist; cx++) {
            for (int cz = playerChunk.z - dist; cz <= playerChunk.z + dist; cz++) {
                WorldChunk chunk = mc.world.getChunk(cx, cz);
                if (chunk == null) continue;
                
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!shouldRender(be)) continue;
                    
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
    
    private boolean shouldRender(BlockEntity be) {
        if (showChests && (be instanceof ChestBlockEntity || be instanceof TrappedChestBlockEntity)) return true;
        if (showEnderChests && be instanceof EnderChestBlockEntity) return true;
        if (showShulkers && be instanceof ShulkerBoxBlockEntity) return true;
        if (showBarrels && be instanceof BarrelBlockEntity) return true;
        if (showHoppers && be instanceof HopperBlockEntity) return true;
        return false;
    }
}
