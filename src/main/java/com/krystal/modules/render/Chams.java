package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.modules.misc.FakePlayer;
import com.krystal.render.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import java.awt.Color;

public class Chams extends Module {
    public static boolean isActive = false;
    public static int glowR = 255, glowG = 0, glowB = 100;
    public static int chamsAlpha = 120;

    public Chams() {
        super("Chams", "Players visible through walls", Category.RENDER);
        this.color = new Color(255, 0, 100);
    }

    @Override public boolean hasSettings() { return true; }
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; }

    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;

        float tickDelta = context.tickCounter().getTickDelta(true);

        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            if (mc.player.squaredDistanceTo(p) > 10000) continue;

            double px = p.prevX + (p.getX() - p.prevX) * tickDelta;
            double py = p.prevY + (p.getY() - p.prevY) * tickDelta;
            double pz = p.prevZ + (p.getZ() - p.prevZ) * tickDelta;

            renderChamsAt(context, px, py, pz);
        }

        // Also render on fake player
        if (FakePlayer.spawned) {
            renderChamsAt(context, FakePlayer.fakeX, FakePlayer.fakeY, FakePlayer.fakeZ);
        }
    }

    private void renderChamsAt(WorldRenderContext context, double px, double py, double pz) {
        // Body box
        Box body = new Box(px - 0.3, py, pz - 0.3, px + 0.3, py + 1.8, pz + 0.3);
        // Head box
        Box head = new Box(px - 0.25, py + 1.5, pz - 0.25, px + 0.25, py + 2.0, pz + 0.25);

        Color fill = new Color(glowR, glowG, glowB, chamsAlpha);
        Color outline = new Color(glowR, glowG, glowB, 220);

        // Filled boxes render through walls (depth test disabled in drawBox)
        RenderUtils.drawBox(context, body, fill);
        RenderUtils.drawBox(context, head, fill);
        // Glow outlines for visibility
        RenderUtils.drawGlowOutline(context, body, outline);
    }
}
