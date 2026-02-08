package com.krystal.modules.combat;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import java.awt.Color;

public class AimLock extends Module {
    public static boolean isActive = false;
    public static int smoothness = 5; // 1=instant, 10=very smooth
    public static boolean holdMode = true; // true=hold, false=toggle
    public static float range = 6.0f;
    public static boolean targetPlayers = true;
    public static boolean visibleOnly = true;

    private boolean toggled = false;
    private int aimKey = -1;
    public boolean waitingForAimKey = false;

    public AimLock() {
        super("AimLock", "Humanized aim assist", Category.COMBAT);
        this.color = new Color(255, 50, 100);
    }

    @Override public boolean hasSettings() { return true; }
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; toggled = false; }

    @Override
    public void onTick() {
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.world == null || mc.currentScreen != null) return;

        boolean keyDown = aimKey >= 0 && (aimKey < 8 ?
            GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), aimKey) == GLFW.GLFW_PRESS :
            GLFW.glfwGetKey(mc.getWindow().getHandle(), aimKey) == GLFW.GLFW_PRESS);

        boolean shouldAim;
        if (holdMode) {
            shouldAim = keyDown;
        } else {
            if (keyDown && !toggled) { toggled = true; }
            else if (!keyDown && toggled) { toggled = false; }
            shouldAim = toggled;
        }

        if (!shouldAim) return;

        Entity target = findTarget(mc);
        if (target == null) return;

        aimAt(mc, target);
    }

    private Entity findTarget(MinecraftClient mc) {
        Entity best = null;
        double bestDist = range * range;

        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player) continue;
            if (targetPlayers && !(e instanceof PlayerEntity)) continue;
            if (!e.isAlive()) continue;

            double dist = mc.player.squaredDistanceTo(e);
            if (dist > bestDist) continue;

            if (visibleOnly && !mc.player.canSee(e)) continue;

            bestDist = dist;
            best = e;
        }
        return best;
    }

    private void aimAt(MinecraftClient mc, Entity target) {
        Vec3d eyePos = mc.player.getEyePos();
        Vec3d targetPos = target.getPos().add(0, target.getHeight() * 0.85, 0); // Aim at upper chest

        double dx = targetPos.x - eyePos.x;
        double dy = targetPos.y - eyePos.y;
        double dz = targetPos.z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float)(Math.toDegrees(Math.atan2(-dx, dz)));
        float targetPitch = (float)(Math.toDegrees(-Math.atan2(dy, dist)));

        float currentYaw = mc.player.getYaw();
        float currentPitch = mc.player.getPitch();

        // Smoothing factor: higher = slower/smoother
        float factor = smoothness / 10.0f;
        float speed = 1.0f - (factor * 0.9f); // 0.1 to 1.0

        // Add tiny random jitter for human-like movement
        float jitter = (float)((Math.random() - 0.5) * 0.3 * factor);

        float yawDiff = MathHelper.wrapDegrees(targetYaw - currentYaw);
        float pitchDiff = targetPitch - currentPitch;

        float newYaw = currentYaw + yawDiff * speed + jitter;
        float newPitch = MathHelper.clamp(currentPitch + pitchDiff * speed + jitter * 0.5f, -90, 90);

        mc.player.setYaw(newYaw);
        mc.player.setPitch(newPitch);
    }

    public int getAimKey() { return aimKey; }
    public void setAimKey(int key) { this.aimKey = key; }

    public String getAimKeyName() {
        if (aimKey < 0) return "None";
        if (aimKey >= 0 && aimKey < 8) return "MOUSE" + (aimKey + 1);
        String name = GLFW.glfwGetKeyName(aimKey, 0);
        if (name != null) return name.toUpperCase();
        return "KEY" + aimKey;
    }
}
