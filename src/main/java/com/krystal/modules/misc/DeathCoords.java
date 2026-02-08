package com.krystal.modules.misc;

import com.krystal.client.KrystalClient;
import com.krystal.gui.NotificationManager;
import com.krystal.modules.Module;
import com.krystal.modules.main.Waypoints;
import net.minecraft.client.MinecraftClient;
import java.awt.Color;

public class DeathCoords extends Module {
    public static boolean autoWaypoint = true;
    public static boolean chatMessage = true;

    private boolean wasDead = false;
    private double deathX, deathY, deathZ;
    private boolean hasPendingDeath = false;

    public DeathCoords() {
        super("Death Coords", "Saves coordinates on death", Category.MISC);
        this.color = new Color(200, 50, 50);
    }

    @Override public boolean hasSettings() { return true; }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null) return;

        boolean isDead = mc.player.isDead();

        // Capture death position
        if (isDead && !wasDead) {
            deathX = mc.player.getX();
            deathY = mc.player.getY();
            deathZ = mc.player.getZ();
            hasPendingDeath = true;
        }

        // Process after respawn
        if (!isDead && wasDead && hasPendingDeath) {
            hasPendingDeath = false;

            String coordText = String.format("Death: %.0f, %.0f, %.0f", deathX, deathY, deathZ);

            if (chatMessage) {
                NotificationManager.notify(coordText, 1); // Chat message
            }

            NotificationManager.notify(coordText, 3); // Bottom screen notification

            if (autoWaypoint) {
                // Auto-add waypoint
                String wpName = "Death " + System.currentTimeMillis() % 10000;
                Waypoints.waypoints.add(new Waypoints.Waypoint(
                    wpName, deathX, deathY, deathZ, 255, 50, 50
                ));
                com.krystal.config.ConfigManager.save();
            }
        }

        wasDead = isDead;
    }
}
