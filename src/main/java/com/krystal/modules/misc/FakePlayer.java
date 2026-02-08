package com.krystal.modules.misc;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import java.awt.Color;

public class FakePlayer extends Module {
    public static double fakeX, fakeY, fakeZ;
    public static float fakeYaw;
    public static boolean spawned = false;
    public static boolean showHitbox = true;

    private OtherClientPlayerEntity fakeEntity;

    public FakePlayer() {
        super("Fake Player", "Spawns clone of yourself for ESP testing", Category.MISC);
        this.color = new Color(200, 200, 100);
    }

    @Override public boolean hasSettings() { return true; }

    @Override
    protected void onEnable() {
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player != null && mc.world != null) {
            fakeX = mc.player.getX() + 2;
            fakeY = mc.player.getY();
            fakeZ = mc.player.getZ();
            fakeYaw = mc.player.getYaw();
            spawned = true;

            try {
                // Create a real player entity with our skin — ghost only we can see
                fakeEntity = new OtherClientPlayerEntity(mc.world, mc.player.getGameProfile());
                fakeEntity.setId(-1337); // Negative ID to identify as fake
                fakeEntity.setPosition(fakeX, fakeY, fakeZ);
                fakeEntity.setYaw(fakeYaw);
                fakeEntity.setBodyYaw(fakeYaw);
                fakeEntity.setHeadYaw(fakeYaw);
                fakeEntity.prevYaw = fakeYaw;
                fakeEntity.prevBodyYaw = fakeYaw;
                fakeEntity.prevHeadYaw = fakeYaw;
                // Make non-interactable
                fakeEntity.setInvisible(false);
                fakeEntity.setInvulnerable(true);
                fakeEntity.noClip = true;
                mc.world.addEntity(fakeEntity);
            } catch (Exception e) {
                System.err.println("[Krystal] FakePlayer entity spawn failed: " + e.getMessage());
                fakeEntity = null;
            }
        }
    }

    @Override
    protected void onDisable() {
        spawned = false;
        if (fakeEntity != null) {
            try {
                fakeEntity.setRemoved(Entity.RemovalReason.DISCARDED);
            } catch (Exception ignored) {}
            fakeEntity = null;
        }
    }

    @Override
    public void onTick() {
        if (!isEnabled() || !spawned) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null) { onDisable(); return; }

        // Keep the fake entity positioned
        if (fakeEntity != null && !fakeEntity.isRemoved()) {
            fakeEntity.setPosition(fakeX, fakeY, fakeZ);
            fakeEntity.setYaw(fakeYaw);
            fakeEntity.setBodyYaw(fakeYaw);
            fakeEntity.setHeadYaw(fakeYaw);
        }
    }

    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled() || !spawned) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null) return;

        // Fallback box rendering if entity didn't spawn
        if (fakeEntity == null || fakeEntity.isRemoved()) {
            Box body = new Box(fakeX - 0.3, fakeY, fakeZ - 0.3, fakeX + 0.3, fakeY + 1.8, fakeZ + 0.3);
            Box head = new Box(fakeX - 0.25, fakeY + 1.5, fakeZ - 0.25, fakeX + 0.25, fakeY + 2.0, fakeZ + 0.25);

            Module playerEsp = KrystalClient.INSTANCE.getModuleManager().getModule("Player ESP");
            Color fillColor, outlineColor;
            if (playerEsp != null && playerEsp.isEnabled()) {
                Color espColor = playerEsp.getColor();
                fillColor = new Color(espColor.getRed(), espColor.getGreen(), espColor.getBlue(), playerEsp.alpha);
                outlineColor = espColor;
            } else {
                fillColor = new Color(200, 170, 130, 120);
                outlineColor = new Color(255, 255, 255);
            }

            RenderUtils.drawBox(context, body, fillColor);
            RenderUtils.drawBox(context, head, new Color(fillColor.getRed(), fillColor.getGreen(), fillColor.getBlue(), Math.min(255, fillColor.getAlpha() + 20)));
            RenderUtils.drawGlowOutline(context, body, outlineColor);
        }

        // Hitbox overlay
        if (showHitbox) {
            Box hitbox = new Box(fakeX - 0.3, fakeY, fakeZ - 0.3, fakeX + 0.3, fakeY + 1.8, fakeZ + 0.3);
            RenderUtils.drawOutline(context, hitbox, new Color(255, 255, 0));
        }
    }
}
