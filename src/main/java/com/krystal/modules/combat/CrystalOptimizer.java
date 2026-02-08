package com.krystal.modules.combat;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import java.awt.Color;
import java.util.Comparator;
import java.util.List;

public class CrystalOptimizer extends Module {
    public int activateKey = GLFW.GLFW_KEY_R;
    public boolean waitingForKey = false;
    public boolean autoBreak = true;
    public boolean autoPlace = true;
    public int placeDelay = 0;  // ticks between places (0 = every tick)
    public int breakDelay = 0;  // ticks between breaks (0 = every tick)
    public double placeRange = 4.5;
    public double breakRange = 4.5;
    public boolean facePlace = false;
    public boolean antiSuicide = true;
    public double minHealth = 4.0; // don't place if would kill self below this

    private boolean keyWasPressed = false;
    private boolean active = false;
    private int placeTimer = 0;
    private int breakTimer = 0;
    private int previousSlot = -1;

    public CrystalOptimizer() {
        super("Crystal Optimizer", "Fast crystal PvP automation", Category.COMBAT);
        this.color = new Color(200, 50, 255);
    }

    @Override public boolean hasSettings() { return true; }

    @Override
    protected void onDisable() {
        active = false;
        placeTimer = 0;
        breakTimer = 0;
    }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;

        // Toggle active state with key
        long window = mc.getWindow().getHandle();
        boolean keyPressed;
        if (activateKey >= GLFW.GLFW_MOUSE_BUTTON_1 && activateKey <= GLFW.GLFW_MOUSE_BUTTON_8) {
            keyPressed = GLFW.glfwGetMouseButton(window, activateKey) == GLFW.GLFW_PRESS;
        } else {
            keyPressed = GLFW.glfwGetKey(window, activateKey) == GLFW.GLFW_PRESS;
        }

        // Hold mode: active while key held
        active = keyPressed;

        if (!active) {
            keyWasPressed = keyPressed;
            return;
        }
        keyWasPressed = keyPressed;

        // Anti-suicide check
        if (antiSuicide && mc.player.getHealth() <= minHealth) return;

        // Break crystals first (speed priority)
        if (autoBreak) {
            if (breakTimer <= 0) {
                if (breakNearestCrystal(mc)) {
                    breakTimer = breakDelay;
                }
            } else {
                breakTimer--;
            }
        }

        // Then place crystals
        if (autoPlace) {
            if (placeTimer <= 0) {
                if (placeCrystal(mc)) {
                    placeTimer = placeDelay;
                }
            } else {
                placeTimer--;
            }
        }
    }

    private boolean breakNearestCrystal(MinecraftClient mc) {
        double rangeSq = breakRange * breakRange;
        EndCrystalEntity nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof EndCrystalEntity crystal)) continue;
            double dist = mc.player.squaredDistanceTo(crystal);
            if (dist > rangeSq) continue;
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = crystal;
            }
        }

        if (nearest != null) {
            mc.interactionManager.attackEntity(mc.player, nearest);
            mc.player.swingHand(Hand.MAIN_HAND);
            return true;
        }
        return false;
    }

    private boolean placeCrystal(MinecraftClient mc) {
        // Find crystal slot
        int crystalSlot = -1;
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == Items.END_CRYSTAL) {
                crystalSlot = i;
                break;
            }
        }
        // Also check offhand
        boolean offhand = mc.player.getOffHandStack().getItem() == Items.END_CRYSTAL;
        if (crystalSlot == -1 && !offhand) return false;

        // Find best obsidian/bedrock placement
        BlockPos bestPos = null;
        double bestDist = Double.MAX_VALUE;

        BlockPos playerPos = mc.player.getBlockPos();
        int range = (int) Math.ceil(placeRange);

        for (int x = -range; x <= range; x++) {
            for (int y = -range; y <= range; y++) {
                for (int z = -range; z <= range; z++) {
                    BlockPos pos = playerPos.add(x, y, z);
                    if (!canPlaceCrystal(mc, pos)) continue;

                    double dist = mc.player.squaredDistanceTo(Vec3d.ofCenter(pos));
                    if (dist > placeRange * placeRange) continue;

                    if (dist < bestDist) {
                        bestDist = dist;
                        bestPos = pos;
                    }
                }
            }
        }

        if (bestPos == null) return false;

        // Switch to crystal if needed
        Hand useHand;
        if (offhand) {
            useHand = Hand.OFF_HAND;
        } else {
            if (mc.player.getInventory().selectedSlot != crystalSlot) {
                previousSlot = mc.player.getInventory().selectedSlot;
                mc.player.getInventory().selectedSlot = crystalSlot;
            }
            useHand = Hand.MAIN_HAND;
        }

        // Place crystal
        Vec3d hitVec = Vec3d.ofCenter(bestPos).add(0, 0.5, 0);
        BlockHitResult hitResult = new BlockHitResult(hitVec, Direction.UP, bestPos, false);
        mc.interactionManager.interactBlock(mc.player, useHand, hitResult);

        return true;
    }

    private boolean canPlaceCrystal(MinecraftClient mc, BlockPos pos) {
        BlockState state = mc.world.getBlockState(pos);

        // Must be obsidian or bedrock
        if (state.getBlock() != Blocks.OBSIDIAN && state.getBlock() != Blocks.BEDROCK) return false;

        // Space above must be clear
        BlockPos above = pos.up();
        if (!mc.world.getBlockState(above).isAir()) return false;

        // Two blocks above must also be clear (crystal is 2 blocks tall)
        BlockPos above2 = pos.up(2);
        if (!mc.world.getBlockState(above2).isAir()) return false;

        // Check no existing entities in the way
        Box crystalBox = new Box(above);
        List<Entity> entities = mc.world.getOtherEntities(null, crystalBox);
        if (!entities.isEmpty()) return false;

        return true;
    }

    public String getActivateKeyName() {
        if (activateKey >= GLFW.GLFW_MOUSE_BUTTON_1 && activateKey <= GLFW.GLFW_MOUSE_BUTTON_8) {
            return "MOUSE" + (activateKey - GLFW.GLFW_MOUSE_BUTTON_1 + 1);
        }
        String name = GLFW.glfwGetKeyName(activateKey, 0);
        if (name != null) return name.toUpperCase();
        switch (activateKey) {
            case GLFW.GLFW_KEY_SPACE: return "SPACE";
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "LCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT: return "LALT";
            case GLFW.GLFW_KEY_TAB: return "TAB";
            case GLFW.GLFW_KEY_CAPS_LOCK: return "CAPS";
            default: return "KEY" + activateKey;
        }
    }

    public boolean isActive() { return active && isEnabled(); }
}
