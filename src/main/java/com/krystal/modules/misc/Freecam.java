package com.krystal.modules.misc;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import java.awt.Color;

public class Freecam extends Module {
    public double camX, camY, camZ;
    public float camYaw, camPitch;
    public static float speed = 2.0f;

    private double playerX, playerY, playerZ;
    private float playerYaw, playerPitch;

    public Freecam() {
        super("Freecam", "Fly-through noclip camera", Category.MISC);
        this.color = new Color(100, 150, 255);
    }

    @Override
    protected void onEnable() {
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player != null) {
            playerX = mc.player.getX();
            playerY = mc.player.getY();
            playerZ = mc.player.getZ();
            playerYaw = mc.player.getYaw();
            playerPitch = mc.player.getPitch();
            camX = playerX;
            camY = playerY + mc.player.getEyeHeight(mc.player.getPose());
            camZ = playerZ;
            camYaw = playerYaw;
            camPitch = playerPitch;
        }
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player != null) {
            mc.player.setYaw(playerYaw);
            mc.player.setPitch(playerPitch);
        }
    }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.currentScreen != null) return;

        // Read mouse look from player
        camYaw = mc.player.getYaw();
        camPitch = mc.player.getPitch();

        long window = mc.getWindow().getHandle();
        double forward = 0, strafe = 0, vertical = 0;

        if (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_W) == GLFW.GLFW_PRESS) forward += 1;
        if (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_S) == GLFW.GLFW_PRESS) forward -= 1;
        if (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_A) == GLFW.GLFW_PRESS) strafe += 1;
        if (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_D) == GLFW.GLFW_PRESS) strafe -= 1;
        if (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_SPACE) == GLFW.GLFW_PRESS) vertical += 1;
        if (GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS) vertical -= 1;

        double yawRad = Math.toRadians(camYaw);
        double pitchRad = Math.toRadians(camPitch);
        double spd = speed * 0.5;

        // Forward/back uses look direction including pitch
        camX += (-Math.sin(yawRad) * forward + Math.cos(yawRad) * strafe) * spd;
        camZ += (Math.cos(yawRad) * forward + Math.sin(yawRad) * strafe) * spd;
        camY += vertical * spd + (-Math.sin(pitchRad) * forward) * spd * 0.5;

        // Freeze the real player
        mc.player.setPosition(playerX, playerY, playerZ);
        mc.player.setVelocity(Vec3d.ZERO);
    }

    @Override public boolean hasSettings() { return true; }
}
