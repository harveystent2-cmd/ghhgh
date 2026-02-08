package com.krystal.modules.combat;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import java.awt.Color;

public class DoubleAnchor extends Module {
    public static boolean autoMode = true;
    public static float placeRange = 4.5f;
    public static int delay = 2; // ticks between actions

    private int tickCounter = 0;
    private int stage = 0; // 0=find spot, 1=place, 2=charge, 3=explode

    public DoubleAnchor() {
        super("DoubleAnchor", "Auto place+charge+detonate anchors", Category.COMBAT);
        this.color = new Color(180, 0, 200);
    }

    @Override public boolean hasSettings() { return true; }

    @Override protected void onDisable() {
        stage = 0;
        tickCounter = 0;
    }

    @Override
    public void onTick() {
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.world.getDimension().respawnAnchorWorks()) return; // Only works in overworld/end

        if (++tickCounter < delay) return;
        tickCounter = 0;

        // Find nearest enemy
        PlayerEntity target = findTarget(mc);
        if (target == null) return;

        // Find placement position near target
        BlockPos targetPos = target.getBlockPos();
        BlockPos placePos = findPlacePos(mc, targetPos);
        if (placePos == null) return;

        var blockState = mc.world.getBlockState(placePos);

        if (blockState.getBlock() == Blocks.RESPAWN_ANCHOR) {
            // Anchor exists — check charge level
            int charges = blockState.get(RespawnAnchorBlock.CHARGES);
            if (charges == 0) {
                // Need to charge it — switch to glowstone
                int slot = findItem(mc, Items.GLOWSTONE);
                if (slot >= 0) {
                    mc.player.getInventory().selectedSlot = slot;
                    interactBlock(mc, placePos);
                }
            } else {
                // Charged — detonate it (right click without glowstone)
                int safeSlot = findNonGlowstone(mc);
                if (safeSlot >= 0) mc.player.getInventory().selectedSlot = safeSlot;
                interactBlock(mc, placePos);
                stage = 0;
            }
        } else if (blockState.isAir() || blockState.isReplaceable()) {
            // Place anchor
            int slot = findItem(mc, Items.RESPAWN_ANCHOR);
            if (slot >= 0) {
                mc.player.getInventory().selectedSlot = slot;
                interactBlock(mc, placePos);
            }
        }
    }

    private PlayerEntity findTarget(MinecraftClient mc) {
        PlayerEntity best = null;
        double bestDist = placeRange * placeRange * 4;
        for (var e : mc.world.getPlayers()) {
            if (e == mc.player || !e.isAlive()) continue;
            double d = mc.player.squaredDistanceTo(e);
            if (d < bestDist) { bestDist = d; best = e; }
        }
        return best;
    }

    private BlockPos findPlacePos(MinecraftClient mc, BlockPos target) {
        // Try positions near the target
        BlockPos[] candidates = {
            target, target.up(), target.north(), target.south(), target.east(), target.west()
        };
        for (BlockPos pos : candidates) {
            if (mc.player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > placeRange * placeRange)
                continue;
            var state = mc.world.getBlockState(pos);
            if (state.getBlock() == Blocks.RESPAWN_ANCHOR) return pos;
            if (state.isAir() || state.isReplaceable()) return pos;
        }
        return null;
    }

    private int findItem(MinecraftClient mc, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == item) return i;
        }
        return -1;
    }

    private int findNonGlowstone(MinecraftClient mc) {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() != Items.GLOWSTONE) return i;
        }
        return 0;
    }

    private void interactBlock(MinecraftClient mc, BlockPos pos) {
        BlockHitResult hit = new BlockHitResult(
            Vec3d.ofCenter(pos), Direction.UP, pos, false
        );
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
    }
}
