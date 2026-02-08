package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import com.krystal.gui.NotificationManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import java.awt.Color;
import java.util.*;

public class BlockESP extends Module {
    public boolean showTracers = false;

    private static final String[] ALL_BLOCKS = {
        "Spawner","Ancient Debris","Netherite Block",
        "Diamond Ore","Deepslate Diamond Ore","Diamond Block",
        "Emerald Ore","Deepslate Emerald Ore","Emerald Block",
        "Gold Ore","Deepslate Gold Ore","Nether Gold Ore","Gold Block",
        "Iron Ore","Deepslate Iron Ore","Iron Block",
        "Lapis Ore","Deepslate Lapis Ore","Lapis Block",
        "Redstone Ore","Deepslate Redstone Ore","Redstone Block",
        "Coal Ore","Deepslate Coal Ore","Coal Block",
        "Copper Ore","Deepslate Copper Ore","Copper Block",
        "Nether Quartz Ore","Quartz Block",
        "Amethyst Cluster","Budding Amethyst",
        "Beacon","Conduit","End Portal Frame",
        "Enchanting Table","Dragon Egg",
        "TNT","Obsidian","Crying Obsidian",
        "Respawn Anchor","Lodestone",
        "Sponge","Wet Sponge",
        "Sculk Catalyst","Sculk Shrieker","Sculk Sensor",
        "Trial Spawner","Vault",
        "Chest","Ender Chest","Trapped Chest",
        "Shulker Box","Barrel","Hopper",
        "Bee Nest","Beehive",
        "Bookshelf","Enchanted Bookshelf",
        "Mob Head","Wither Skeleton Skull"
    };

    private Set<String> enabledBlocks = new HashSet<>();
    private final Map<ChunkPos, List<BlockPos>> cachedBlocks = new HashMap<>();
    private final Set<ChunkPos> scannedChunks = new HashSet<>();
    private final Set<BlockPos> notified = new HashSet<>();
    private long lastScan = 0;

    // Far blocks: blocks detected but too far to render ESP — show arrow instead
    // Stores {x, y, z, time, nameHash} for directional arrows on HUD
    public static final List<double[]> farBlocks = Collections.synchronizedList(new ArrayList<>());

    public BlockESP() {
        super("Block ESP", "Highlights specific blocks", Category.DONUT);
        this.color = new Color(255, 0, 255);
        this.alpha = 100;
        this.notifyMode = 0;
        enabledBlocks.add("Spawner");
        enabledBlocks.add("Ancient Debris");
        enabledBlocks.add("Netherite Block");
    }

    @Override public boolean hasSettings() { return true; }

    public List<String> getFilteredBlocks(String search) {
        List<String> result = new ArrayList<>();
        String s = search.toLowerCase().trim();
        for (String block : ALL_BLOCKS) {
            if (s.isEmpty() || block.toLowerCase().contains(s)) result.add(block);
        }
        return result;
    }

    public boolean isBlockEnabled(String name) { return enabledBlocks.contains(name); }
    public void toggleBlock(String name) {
        if (enabledBlocks.contains(name)) enabledBlocks.remove(name); else enabledBlocks.add(name);
        scannedChunks.clear(); cachedBlocks.clear();
    }
    public Set<String> getEnabledBlocks() { return enabledBlocks; }
    public void clearBlocks() { enabledBlocks.clear(); }
    public void enableBlock(String name) { enabledBlocks.add(name); }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;

        ChunkPos playerChunk = mc.player.getChunkPos();
        int dist = 4;

        scannedChunks.removeIf(cp -> Math.abs(cp.x-playerChunk.x)>dist+2||Math.abs(cp.z-playerChunk.z)>dist+2);
        cachedBlocks.entrySet().removeIf(e -> Math.abs(e.getKey().x-playerChunk.x)>dist+2||Math.abs(e.getKey().z-playerChunk.z)>dist+2);

        for (int cx = playerChunk.x-dist; cx <= playerChunk.x+dist; cx++) {
            for (int cz = playerChunk.z-dist; cz <= playerChunk.z+dist; cz++) {
                ChunkPos cp = new ChunkPos(cx, cz);
                if (!scannedChunks.contains(cp)) {
                    scanChunk(mc, cp);
                    scannedChunks.add(cp);
                    return;
                }
            }
        }

        long now = System.currentTimeMillis();
        if (now - lastScan > 10000) { scannedChunks.clear(); lastScan = now; }

        // Clean old far block arrows (older than 15s)
        farBlocks.removeIf(fb -> now - fb[3] > 15000);
    }

    private void scanChunk(MinecraftClient mc, ChunkPos cp) {
        WorldChunk chunk = mc.world.getChunk(cp.x, cp.z);
        if (chunk == null) return;
        List<BlockPos> found = new ArrayList<>();

        for (BlockEntity be : chunk.getBlockEntities().values()) {
            String name = getBlockEntityName(be);
            if (name != null && enabledBlocks.contains(name)) {
                found.add(be.getPos());
                notifyBlock(be.getPos(), name);
            }
        }

        int startX = cp.getStartX(), startZ = cp.getStartZ();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = mc.world.getBottomY(); y < mc.world.getTopYInclusive(); y++) {
                    BlockPos pos = new BlockPos(startX+x, y, startZ+z);
                    Block b = mc.world.getBlockState(pos).getBlock();
                    String name = getBlockName(b);
                    if (name != null && enabledBlocks.contains(name)) {
                        found.add(pos);
                        notifyBlock(pos, name);
                    }
                }
            }
        }

        if (!found.isEmpty()) cachedBlocks.put(cp, found);
    }

    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;

        float delta = context.tickCounter().getTickDelta(true);
        double renderDistSq = 4096; // 64 blocks squared

        for (List<BlockPos> positions : cachedBlocks.values()) {
            for (BlockPos pos : positions) {
                double distSq = mc.player.squaredDistanceTo(pos.getX(), pos.getY(), pos.getZ());

                if (distSq > renderDistSq) {
                    // Too far to render ESP — add to far blocks for HUD arrow
                    addFarBlock(pos);
                    continue;
                }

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

    private void addFarBlock(BlockPos pos) {
        long now = System.currentTimeMillis();
        // Don't spam — check if already tracked nearby
        synchronized (farBlocks) {
            for (double[] fb : farBlocks) {
                if (Math.abs(fb[0] - pos.getX()) < 5 && Math.abs(fb[2] - pos.getZ()) < 5) {
                    fb[3] = now; // refresh time
                    return;
                }
            }
            farBlocks.add(new double[]{pos.getX(), pos.getY(), pos.getZ(), now});
        }
    }

    private String getBlockEntityName(BlockEntity be) {
        if (be instanceof MobSpawnerBlockEntity) return "Spawner";
        if (be instanceof ChestBlockEntity) return "Chest";
        if (be instanceof TrappedChestBlockEntity) return "Trapped Chest";
        if (be instanceof EnderChestBlockEntity) return "Ender Chest";
        if (be instanceof ShulkerBoxBlockEntity) return "Shulker Box";
        if (be instanceof BarrelBlockEntity) return "Barrel";
        if (be instanceof HopperBlockEntity) return "Hopper";
        if (be instanceof BeaconBlockEntity) return "Beacon";
        if (be instanceof ConduitBlockEntity) return "Conduit";
        if (be instanceof BrewingStandBlockEntity) return "Enchanting Table";
        if (be instanceof BeehiveBlockEntity) return "Beehive";
        return null;
    }

    private String getBlockName(Block b) {
        if(b==Blocks.ANCIENT_DEBRIS)return "Ancient Debris";if(b==Blocks.NETHERITE_BLOCK)return "Netherite Block";
        if(b==Blocks.DIAMOND_ORE)return "Diamond Ore";if(b==Blocks.DEEPSLATE_DIAMOND_ORE)return "Deepslate Diamond Ore";if(b==Blocks.DIAMOND_BLOCK)return "Diamond Block";
        if(b==Blocks.EMERALD_ORE)return "Emerald Ore";if(b==Blocks.DEEPSLATE_EMERALD_ORE)return "Deepslate Emerald Ore";if(b==Blocks.EMERALD_BLOCK)return "Emerald Block";
        if(b==Blocks.GOLD_ORE)return "Gold Ore";if(b==Blocks.DEEPSLATE_GOLD_ORE)return "Deepslate Gold Ore";if(b==Blocks.NETHER_GOLD_ORE)return "Nether Gold Ore";if(b==Blocks.GOLD_BLOCK)return "Gold Block";
        if(b==Blocks.IRON_ORE)return "Iron Ore";if(b==Blocks.DEEPSLATE_IRON_ORE)return "Deepslate Iron Ore";if(b==Blocks.IRON_BLOCK)return "Iron Block";
        if(b==Blocks.LAPIS_ORE)return "Lapis Ore";if(b==Blocks.DEEPSLATE_LAPIS_ORE)return "Deepslate Lapis Ore";if(b==Blocks.LAPIS_BLOCK)return "Lapis Block";
        if(b==Blocks.REDSTONE_ORE)return "Redstone Ore";if(b==Blocks.DEEPSLATE_REDSTONE_ORE)return "Deepslate Redstone Ore";if(b==Blocks.REDSTONE_BLOCK)return "Redstone Block";
        if(b==Blocks.COAL_ORE)return "Coal Ore";if(b==Blocks.DEEPSLATE_COAL_ORE)return "Deepslate Coal Ore";if(b==Blocks.COAL_BLOCK)return "Coal Block";
        if(b==Blocks.COPPER_ORE)return "Copper Ore";if(b==Blocks.DEEPSLATE_COPPER_ORE)return "Deepslate Copper Ore";if(b==Blocks.COPPER_BLOCK)return "Copper Block";
        if(b==Blocks.NETHER_QUARTZ_ORE)return "Nether Quartz Ore";if(b==Blocks.QUARTZ_BLOCK)return "Quartz Block";
        if(b==Blocks.AMETHYST_CLUSTER)return "Amethyst Cluster";if(b==Blocks.BUDDING_AMETHYST)return "Budding Amethyst";
        if(b==Blocks.END_PORTAL_FRAME)return "End Portal Frame";if(b==Blocks.ENCHANTING_TABLE)return "Enchanting Table";if(b==Blocks.DRAGON_EGG)return "Dragon Egg";
        if(b==Blocks.TNT)return "TNT";if(b==Blocks.OBSIDIAN)return "Obsidian";if(b==Blocks.CRYING_OBSIDIAN)return "Crying Obsidian";
        if(b==Blocks.RESPAWN_ANCHOR)return "Respawn Anchor";if(b==Blocks.LODESTONE)return "Lodestone";
        if(b==Blocks.SPONGE)return "Sponge";if(b==Blocks.WET_SPONGE)return "Wet Sponge";
        if(b==Blocks.SCULK_CATALYST)return "Sculk Catalyst";if(b==Blocks.SCULK_SHRIEKER)return "Sculk Shrieker";if(b==Blocks.SCULK_SENSOR)return "Sculk Sensor";
        if(b==Blocks.TRIAL_SPAWNER)return "Trial Spawner";
        if(b==Blocks.BEE_NEST)return "Bee Nest";if(b==Blocks.BEEHIVE)return "Beehive";if(b==Blocks.BOOKSHELF)return "Bookshelf";
        return null;
    }

    private void notifyBlock(BlockPos pos, String name) {
        if (notifyMode > 0 && !notified.contains(pos)) {
            NotificationManager.notify(name + " at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ(), notifyMode);
            notified.add(pos);
        }
    }

    @Override
    protected void onDisable() { notified.clear(); cachedBlocks.clear(); scannedChunks.clear(); farBlocks.clear(); }
}
