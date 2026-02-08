package com.krystal.modules.main;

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

public class ChunkBot extends Module {
    public boolean showTracers = true;
    public boolean showChunkOverlay = true; // palette that covers suspicious chunks
    public int scanSpeed = 5;

    private Map<ChunkPos, List<BlockPos>> suspiciousBlocks = new HashMap<>();
    private Map<ChunkPos, Integer> chunkScores = new HashMap<>();
    private Set<ChunkPos> scannedChunks = new HashSet<>();
    private Set<ChunkPos> notifiedChunks = new HashSet<>();

    private static final Set<Block> SUSPICIOUS_BLOCKS = Set.of(
        Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.BARREL, Blocks.SHULKER_BOX,
        Blocks.WHITE_SHULKER_BOX, Blocks.ORANGE_SHULKER_BOX, Blocks.MAGENTA_SHULKER_BOX,
        Blocks.LIGHT_BLUE_SHULKER_BOX, Blocks.YELLOW_SHULKER_BOX, Blocks.LIME_SHULKER_BOX,
        Blocks.PINK_SHULKER_BOX, Blocks.GRAY_SHULKER_BOX, Blocks.LIGHT_GRAY_SHULKER_BOX,
        Blocks.CYAN_SHULKER_BOX, Blocks.PURPLE_SHULKER_BOX, Blocks.BLUE_SHULKER_BOX,
        Blocks.BROWN_SHULKER_BOX, Blocks.GREEN_SHULKER_BOX, Blocks.RED_SHULKER_BOX,
        Blocks.BLACK_SHULKER_BOX,
        Blocks.HOPPER, Blocks.DISPENSER, Blocks.DROPPER, Blocks.OBSERVER,
        Blocks.PISTON, Blocks.STICKY_PISTON, Blocks.REDSTONE_BLOCK,
        Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, Blocks.RESPAWN_ANCHOR,
        Blocks.ENDER_CHEST, Blocks.ENCHANTING_TABLE, Blocks.ANVIL,
        Blocks.CHIPPED_ANVIL, Blocks.DAMAGED_ANVIL, Blocks.BEACON,
        Blocks.FURNACE, Blocks.BLAST_FURNACE, Blocks.SMOKER,
        Blocks.CRAFTING_TABLE, Blocks.SMITHING_TABLE, Blocks.BREWING_STAND,
        Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
        Blocks.POLISHED_ANDESITE, Blocks.POLISHED_DIORITE, Blocks.POLISHED_GRANITE,
        Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES,
        Blocks.SMOOTH_STONE, Blocks.SMOOTH_QUARTZ, Blocks.QUARTZ_BLOCK,
        Blocks.WHITE_BED, Blocks.ORANGE_BED, Blocks.MAGENTA_BED, Blocks.LIGHT_BLUE_BED,
        Blocks.YELLOW_BED, Blocks.LIME_BED, Blocks.PINK_BED, Blocks.GRAY_BED,
        Blocks.LIGHT_GRAY_BED, Blocks.CYAN_BED, Blocks.PURPLE_BED, Blocks.BLUE_BED,
        Blocks.BROWN_BED, Blocks.GREEN_BED, Blocks.RED_BED, Blocks.BLACK_BED,
        Blocks.LECTERN, Blocks.JUKEBOX, Blocks.NOTE_BLOCK,
        Blocks.SPAWNER, Blocks.NETHER_WART, Blocks.SOUL_SAND,
        Blocks.FARMLAND, Blocks.COMPOSTER,
        Blocks.TORCH, Blocks.WALL_TORCH, Blocks.LANTERN, Blocks.SOUL_LANTERN,
        Blocks.SEA_LANTERN, Blocks.GLOWSTONE, Blocks.SHROOMLIGHT
    );

    private static final Set<Block> NATURAL_BLOCKS = Set.of(
        Blocks.STONE, Blocks.DEEPSLATE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE,
        Blocks.TUFF, Blocks.DIRT, Blocks.GRAVEL, Blocks.SAND, Blocks.CLAY,
        Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
        Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE,
        Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE,
        Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE,
        Blocks.WATER, Blocks.LAVA, Blocks.AIR, Blocks.CAVE_AIR, Blocks.BEDROCK,
        Blocks.DRIPSTONE_BLOCK, Blocks.POINTED_DRIPSTONE, Blocks.CALCITE, Blocks.AMETHYST_BLOCK,
        Blocks.MOSS_BLOCK, Blocks.GLOW_LICHEN, Blocks.SCULK, Blocks.SCULK_VEIN
    );

    public ChunkBot() {
        super("ChunkBot", "Finds hidden player bases", Category.DONUT);
        this.color = new Color(255, 50, 50);
        this.alpha = 80;
        this.notifyMode = 1;
    }

    @Override public boolean hasSettings() { return true; }

    @Override
    protected void onEnable() {
        // Instant scan all loaded chunks on enable
        suspiciousBlocks.clear();
        scannedChunks.clear();
        notifiedChunks.clear();
        chunkScores.clear();
        instantScan();
    }

    @Override
    protected void onDisable() {
        suspiciousBlocks.clear();
        scannedChunks.clear();
        notifiedChunks.clear();
        chunkScores.clear();
    }

    private void instantScan() {
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;
        ChunkPos playerChunk = mc.player.getChunkPos();
        int scanRadius = 6;
        for (int cx = playerChunk.x - scanRadius; cx <= playerChunk.x + scanRadius; cx++) {
            for (int cz = playerChunk.z - scanRadius; cz <= playerChunk.z + scanRadius; cz++) {
                ChunkPos cp = new ChunkPos(cx, cz);
                if (!scannedChunks.contains(cp)) {
                    scanChunk(mc, cp);
                    scannedChunks.add(cp);
                }
            }
        }
    }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;

        ChunkPos playerChunk = mc.player.getChunkPos();
        int scanRadius = 6;

        // Scan any new chunks that come into range
        for (int cx = playerChunk.x - scanRadius; cx <= playerChunk.x + scanRadius; cx++) {
            for (int cz = playerChunk.z - scanRadius; cz <= playerChunk.z + scanRadius; cz++) {
                ChunkPos cp = new ChunkPos(cx, cz);
                if (!scannedChunks.contains(cp)) {
                    scanChunk(mc, cp);
                    scannedChunks.add(cp);
                }
            }
        }

        // Cleanup far chunks
        scannedChunks.removeIf(cp ->
            Math.abs(cp.x - playerChunk.x) > scanRadius + 2 ||
            Math.abs(cp.z - playerChunk.z) > scanRadius + 2);
        suspiciousBlocks.entrySet().removeIf(e ->
            Math.abs(e.getKey().x - playerChunk.x) > scanRadius + 2 ||
            Math.abs(e.getKey().z - playerChunk.z) > scanRadius + 2);
        chunkScores.entrySet().removeIf(e ->
            Math.abs(e.getKey().x - playerChunk.x) > scanRadius + 2 ||
            Math.abs(e.getKey().z - playerChunk.z) > scanRadius + 2);
    }

    private void scanChunk(MinecraftClient mc, ChunkPos cp) {
        WorldChunk chunk = mc.world.getChunk(cp.x, cp.z);
        if (chunk == null) return;
        List<BlockPos> found = new ArrayList<>();
        int suspicionScore = 0;
        int startX = cp.getStartX(), startZ = cp.getStartZ();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = mc.world.getBottomY(); y < 62; y++) {
                    BlockPos pos = new BlockPos(startX + x, y, startZ + z);
                    Block block = mc.world.getBlockState(pos).getBlock();
                    if (SUSPICIOUS_BLOCKS.contains(block)) {
                        if (isHiddenUnderground(mc, pos)) {
                            found.add(pos);
                            suspicionScore += getSuspicionValue(block);
                        }
                    }
                }
            }
        }
        int airPocketScore = checkForAirPockets(mc, cp);
        suspicionScore += airPocketScore;

        if (suspicionScore >= 10 && !found.isEmpty()) {
            suspiciousBlocks.put(cp, found);
            chunkScores.put(cp, suspicionScore);
            if (notifyMode > 0 && !notifiedChunks.contains(cp)) {
                String msg = "Base at " + startX + ", " + startZ + " (score: " + suspicionScore + ")";
                NotificationManager.notify(msg, notifyMode);
                notifiedChunks.add(cp);
            }
        }
    }

    private boolean isHiddenUnderground(MinecraftClient mc, BlockPos pos) {
        int n = 0;
        for (BlockPos nb : new BlockPos[]{pos.up(), pos.down(), pos.north(), pos.south(), pos.east(), pos.west()}) {
            Block b = mc.world.getBlockState(nb).getBlock();
            if (NATURAL_BLOCKS.contains(b) || b == Blocks.AIR || b == Blocks.CAVE_AIR) n++;
        }
        return n >= 4;
    }

    private int getSuspicionValue(Block b) {
        if (b == Blocks.BEACON) return 15;
        if (b == Blocks.SPAWNER) return 10;
        if (b == Blocks.ENDER_CHEST) return 8;
        if (b.toString().contains("shulker")) return 8;
        if (b == Blocks.ENCHANTING_TABLE) return 7;
        if (b == Blocks.BREWING_STAND) return 6;
        if (b == Blocks.CHEST || b == Blocks.TRAPPED_CHEST || b == Blocks.BARREL) return 5;
        if (b.toString().contains("bed")) return 5;
        if (b == Blocks.FURNACE || b == Blocks.BLAST_FURNACE || b == Blocks.HOPPER || b == Blocks.DISPENSER) return 4;
        if (b == Blocks.OBSIDIAN || b == Blocks.CRYING_OBSIDIAN) return 3;
        if (b == Blocks.STONE_BRICKS || b == Blocks.DEEPSLATE_BRICKS) return 2;
        if (b == Blocks.TORCH || b == Blocks.LANTERN) return 1;
        return 2;
    }

    private int checkForAirPockets(MinecraftClient mc, ChunkPos cp) {
        int startX = cp.getStartX(), startZ = cp.getStartZ(), score = 0;
        for (int x = 2; x < 14; x += 4) {
            for (int z = 2; z < 14; z += 4) {
                for (int y = mc.world.getBottomY() + 10; y < 50; y += 5) {
                    BlockPos pos = new BlockPos(startX + x, y, startZ + z);
                    int airCount = 0;
                    for (int dx = -1; dx <= 1; dx++)
                        for (int dy = -1; dy <= 1; dy++)
                            for (int dz = -1; dz <= 1; dz++) {
                                Block b = mc.world.getBlockState(pos.add(dx, dy, dz)).getBlock();
                                if (b == Blocks.AIR || b == Blocks.CAVE_AIR) airCount++;
                            }
                    if (airCount >= 20) {
                        Block above = mc.world.getBlockState(pos.up(3)).getBlock();
                        if (above != Blocks.AIR && above != Blocks.CAVE_AIR) score += 3;
                    }
                }
            }
        }
        return score;
    }

    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;
        float delta = context.tickCounter().getTickDelta(true);

        // Draw chunk overlay (translucent palette covering suspicious chunks)
        if (showChunkOverlay) {
            for (Map.Entry<ChunkPos, Integer> entry : chunkScores.entrySet()) {
                ChunkPos cp = entry.getKey();
                int score = entry.getValue();
                int sx = cp.getStartX(), sz = cp.getStartZ();

                // Color intensity based on score
                float intensity = Math.min(1f, score / 80f);
                int r = (int)(255 * intensity), g = (int)(50 * (1f - intensity)), b = 0;
                int a = (int)(30 + 40 * intensity); // Semi-transparent

                // Draw chunk-sized overlay at y=62 (sea level)
                Box chunkBox = new Box(sx, 61.9, sz, sx + 16, 62.0, sz + 16);
                RenderUtils.drawBox(context, chunkBox, new Color(r, g, b, a));
                RenderUtils.drawOutline(context, chunkBox, new Color(r, g, b, Math.min(255, a + 60)));
            }
        }

        // Draw individual block highlights
        for (Map.Entry<ChunkPos, List<BlockPos>> entry : suspiciousBlocks.entrySet()) {
            for (BlockPos pos : entry.getValue()) {
                if (mc.player.squaredDistanceTo(pos.getX(), pos.getY(), pos.getZ()) > 10000) continue;
                Box box = new Box(pos);
                Color c = new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
                if (renderMode == 1) RenderUtils.drawBox(context, box, c);
                else RenderUtils.drawOutline(context, box, color);
                if (showTracers) RenderUtils.drawTracer(context, Vec3d.ofCenter(pos), color, delta);
            }
        }
    }
}
