package com.krystal.modules.misc;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import java.awt.Color;

public class FreeLook extends Module {
    public float cameraYaw = 0;
    public float cameraPitch = 0;
    private float playerYaw = 0;
    private float playerPitch = 0;

    public FreeLook() {
        super("FreeLook", "Look around freely", Category.MISC);
        this.color = new Color(100, 200, 255);
    }

    @Override
    protected void onEnable() {
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player != null) {
            cameraYaw = mc.player.getYaw();
            cameraPitch = mc.player.getPitch();
            playerYaw = mc.player.getYaw();
            playerPitch = mc.player.getPitch();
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
        if (mc.player != null) {
            mc.player.setYaw(playerYaw);
            mc.player.setPitch(playerPitch);
        }
    }

    public void updateCamera(float deltaX, float deltaY) {
        cameraYaw += deltaX * 0.15f;
        // Extended range: -180 to 180 allows looking fully under ground
        cameraPitch = Math.max(-180, Math.min(180, cameraPitch + deltaY * 0.15f));
    }

    @Override public boolean hasSettings() { return false; }
}
