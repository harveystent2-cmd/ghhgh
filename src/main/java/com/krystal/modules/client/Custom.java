package com.krystal.modules.client;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import java.awt.Color;

public class Custom extends Module {
    // Mouse trail
    public static boolean trailEnabled = true;
    public static int trailLength = 20;
    public static int trailR = -1, trailG = -1, trailB = -1;
    public static int trailThickness = 3;
    public static boolean trailFade = true;
    public static boolean trailRainbow = false;

    // JumpESP
    public static boolean jumpESP = true;
    public static int jumpR = 0, jumpG = 200, jumpB = 255;
    public static int jumpSize = 10;

    // Ronin Hat
    public static boolean roninHat = true;
    public static int roninR = 200, roninG = 50, roninB = 50;

    // JumpESP state
    public static boolean wasOnGround = true;
    public static long jumpTime = 0;
    public static double jumpX, jumpY, jumpZ;

    public Custom() {
        super("Custom", "GUI effects, JumpESP & RoninHat", Category.CLIENT);
        this.color = new Color(200, 100, 255);
    }

    @Override public boolean hasSettings() { return true; }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if (jumpESP) {
            boolean onGround = mc.player.isOnGround();
            if (wasOnGround && !onGround) {
                jumpTime = System.currentTimeMillis();
                jumpX = mc.player.getX();
                jumpY = mc.player.getY();
                jumpZ = mc.player.getZ();
            }
            wasOnGround = onGround;
        }
    }

    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;

        // JumpESP: expanding circle under feet
        if (jumpESP && hasJumpEffect()) {
            float progress = getJumpProgress();
            float maxRadius = jumpSize / 10f;
            float radius = progress * maxRadius;
            int alpha = (int)(255 * (1f - progress));
            Color c = new Color(jumpR, jumpG, jumpB, Math.max(10, alpha));
            float lineW = Math.max(1f, 3f * (1f - progress));
            RenderUtils.drawCircle(context, jumpX, jumpY + 0.02, jumpZ, radius, c, lineW);
            // Inner ring for style
            if (progress < 0.7f) {
                float innerR = radius * 0.5f;
                int innerA = (int)(180 * (1f - progress));
                RenderUtils.drawCircle(context, jumpX, jumpY + 0.02, jumpZ, innerR, new Color(jumpR, jumpG, jumpB, Math.max(5, innerA)), lineW * 0.7f);
            }
        }

        // Ronin Hat: wireframe hat on all nearby players
        if (roninHat) {
            Color hatColor = new Color(roninR, roninG, roninB);
            boolean isFirstPerson = mc.options.getPerspective().isFirstPerson();
            
            for (PlayerEntity p : mc.world.getPlayers()) {
                // Skip rendering on self in first person
                if (isFirstPerson && p == mc.player) continue;
                
                if (mc.player.squaredDistanceTo(p) > 2500) continue; // 50 block range
                float tickDelta = context.tickCounter().getTickDelta(true);
                double px = p.prevX + (p.getX() - p.prevX) * tickDelta;
                double py = p.prevY + (p.getY() - p.prevY) * tickDelta;
                double pz = p.prevZ + (p.getZ() - p.prevZ) * tickDelta;
                RenderUtils.drawRoninHat(context, px, py, pz, hatColor);
            }
        }
    }

    public static Color getTrailColor(float progress) {
        if (trailRainbow) {
            float hue = (System.currentTimeMillis() % 3000) / 3000f + progress * 0.3f;
            return Color.getHSBColor(hue % 1f, 0.8f, 1f);
        }
        if (trailR >= 0 && trailG >= 0 && trailB >= 0) return new Color(trailR, trailG, trailB);
        int ac = GuiModule.getAccentColor();
        return new Color((ac >> 16) & 0xFF, (ac >> 8) & 0xFF, ac & 0xFF);
    }

    public static boolean hasJumpEffect() { return jumpESP && (System.currentTimeMillis() - jumpTime) < 600; }
    public static float getJumpProgress() { return Math.min(1f, (System.currentTimeMillis() - jumpTime) / 600f); }
}