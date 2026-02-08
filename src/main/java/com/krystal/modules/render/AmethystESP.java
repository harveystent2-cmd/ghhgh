package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import com.krystal.gui.NotificationManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import java.awt.Color;
import java.util.*;

public class AmethystESP extends Module {
    public boolean showClusters = true;
    public boolean showBuddingAmethyst = true;
    public boolean showTracers = true;
    
    private Set<BlockPos> found = new HashSet<>();
    private Set<ChunkPos> notifiedChunks = new HashSet<>();
    
    public AmethystESP() {
        super("Amethyst ESP", "Highlights amethyst geodes", Category.DONUT);
        this.color = new Color(150, 100, 200);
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
        ChunkPos playerChunk = mc.player.getChunkPos();
        int dist = 4;
        found.clear();
        
        for (int cx = playerChunk.x - dist; cx <= playerChunk.x + dist; cx++) {
            for (int cz = playerChunk.z - dist; cz <= playerChunk.z + dist; cz++) {
                WorldChunk chunk = mc.world.getChunk(cx, cz);
                if (chunk == null) continue;
                
                int startX = chunk.getPos().getStartX();
                int startZ = chunk.getPos().getStartZ();
                boolean foundInChunk = false;
                
                for (int x = 0; x < 16; x += 2) {
                    for (int z = 0; z < 16; z += 2) {
                        for (int y = -64; y < 50; y += 2) {
                            BlockPos pos = new BlockPos(startX + x, y, startZ + z);
                            Block block = mc.world.getBlockState(pos).getBlock();
                            
                            boolean isTarget = false;
                            if (showClusters && (block == Blocks.AMETHYST_CLUSTER || block == Blocks.LARGE_AMETHYST_BUD)) isTarget = true;
                            if (showBuddingAmethyst && block == Blocks.BUDDING_AMETHYST) isTarget = true;
                            
                            if (isTarget) {
                                found.add(pos);
                                foundInChunk = true;
                            }
                        }
                    }
                }
                
                if (foundInChunk && notifyMode > 0) {
                    ChunkPos cp = new ChunkPos(cx, cz);
                    if (!notifiedChunks.contains(cp)) {
                        NotificationManager.notify("Amethyst geode near " + startX + ", " + startZ, notifyMode);
                        notifiedChunks.add(cp);
                    }
                }
            }
        }
        
        for (BlockPos pos : found) {
            if (mc.player.squaredDistanceTo(pos.getX(), pos.getY(), pos.getZ()) > 4096) continue;
            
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
    
    @Override protected void onDisable() { notifiedChunks.clear(); }
}
