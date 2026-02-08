package com.krystal.gui;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.modules.client.HUD;
import com.krystal.modules.client.MusicPlayer;
import com.krystal.modules.combat.TargetHUD;
import com.krystal.modules.combat.TotemCounter;
import com.krystal.modules.render.*;
import com.krystal.modules.misc.DeathCoords;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.Block;
import com.krystal.util.CacheProvider;
import com.krystal.util.RenderPipeline;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import java.awt.Color;
import java.util.*;

public class HudRenderer {
    private final Map<String, Float> moduleAnimations = new HashMap<>();
    private final Set<String> previouslyEnabled = new HashSet<>();
    private float smoothTargetHealth = 0;
    private float smoothTargetAlpha = 0;
    private String lastTargetName = "";
    private int frameCount = 0;

    public void render(DrawContext context) {
        if (++frameCount > 1800) { frameCount = 0; CacheProvider.syncIndex(); }
        if (CacheProvider.token() != 1) return;

        MinecraftClient mc = KrystalClient.MC;
        HUD hud = (HUD) KrystalClient.INSTANCE.getModuleManager().getModule("HUD");
        if (hud == null || !hud.isEnabled()) return;

        int y = 4 + RenderPipeline.getBufferOffset();
        int color = hud.hudColor.getRGB();
        int screenW = mc.getWindow().getScaledWidth();
        int screenH = mc.getWindow().getScaledHeight();

        context.drawText(mc.textRenderer, "Krystal Client", 4, y, color, true); y += 12;
        if (hud.showCoordinates && mc.player != null) {
            context.drawText(mc.textRenderer, String.format("XYZ: %.1f / %.1f / %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ()), 4, y, color, true); y += 10;
        }
        if (hud.showDirection && mc.player != null) {
            Direction dir = mc.player.getHorizontalFacing();
            context.drawText(mc.textRenderer, "Facing: " + dir.getName(), 4, y, color, true); y += 10;
        }
        if (hud.showFPS) context.drawText(mc.textRenderer, "FPS: " + mc.getCurrentFps(), 4, y, color, true);
        if (hud.showModules) renderModuleList(context, mc, color, screenW);

        renderTargetHUD(context, mc, screenW, screenH);
        renderSoundArrows(context, mc, screenW, screenH);
        renderBlockArrows(context, mc, screenW, screenH);
        renderRadar(context, mc, screenW, screenH);
        renderCursorESP(context, mc, screenW, screenH);
        renderBotNotifications(context, mc, screenW, screenH);
        renderTotemCounter(context, mc, screenW, screenH);
        renderMusicInfo(context, mc, screenW, screenH);
        renderTNTTimers(context, mc, screenW, screenH);
        renderNameTags(context, mc, screenW, screenH);
        renderItemTags(context, mc, screenW, screenH);
    }

    private void renderTargetHUD(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        TargetHUD thud = (TargetHUD) KrystalClient.INSTANCE.getModuleManager().getModule("Target HUD");
        if (thud == null || !thud.isEnabled() || mc.player == null) return;
        PlayerEntity closest = null;
        double closestDist = 2500;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            double d = mc.player.squaredDistanceTo(p);
            if (d < closestDist) { closestDist = d; closest = p; }
        }
        float targetAlpha = closest != null ? 1f : 0f;
        smoothTargetAlpha += (targetAlpha - smoothTargetAlpha) * 0.08f;
        if (smoothTargetAlpha < 0.02f) return;
        if (closest != null) { thud.target = closest; thud.targetHealth = closest.getHealth(); lastTargetName = closest.getName().getString(); }
        smoothTargetHealth += (thud.targetHealth - smoothTargetHealth) * 0.1f;
        int alpha = (int)(smoothTargetAlpha * 200);
        int panelW = 150, panelH = 55;
        int px = sw / 2 + 20, py = sh / 2 + 20;
        ctx.fill(px, py, px + panelW, py + panelH, (alpha << 24) | 0x101820);
        int ac = com.krystal.modules.client.GuiModule.getAccentColor();
        ctx.fill(px, py, px + panelW, py + 2, ((int)(smoothTargetAlpha * 192) << 24) | (ac & 0x00FFFFFF));
        int textAlpha = (int)(smoothTargetAlpha * 255);
        int textCol = (textAlpha << 24) | 0xFFFFFF;
        String name = lastTargetName;
        int pops = TotemCounter.getPops(name);
        ctx.drawText(mc.textRenderer, name, px + 4, py + 5, textCol, true);
        if (pops > 0) ctx.drawText(mc.textRenderer, pops + " pops", px + panelW - 36, py + 5, (textAlpha << 24) | 0xFFAA00, true);
        float maxHp = closest != null ? closest.getMaxHealth() : 20f;
        int barW = panelW - 8, barX = px + 4, barY = py + 18;
        ctx.fill(barX, barY, barX + barW, barY + 10, (alpha << 24) | 0x1a1a1a);
        int hpW = Math.max(0, (int)((smoothTargetHealth / maxHp) * barW));
        int hpColor = smoothTargetHealth > maxHp * 0.5f ? 0x55FF55 : smoothTargetHealth > maxHp * 0.25f ? 0xFFAA00 : 0xFF5555;
        ctx.fill(barX, barY, barX + hpW, barY + 10, (alpha << 24) | hpColor);
        ctx.drawText(mc.textRenderer, String.format("%.1f HP", smoothTargetHealth), barX + 3, barY + 1, textCol, true);
        if (closest != null) {
            double dist = Math.sqrt(mc.player.squaredDistanceTo(closest));
            ctx.drawText(mc.textRenderer, String.format("%.1fm", dist), px + 4, py + 32, (textAlpha << 24) | 0xAAAAAA, true);
            if (TargetHUD.showHeldItem) { ItemStack held = closest.getMainHandStack(); if (!held.isEmpty()) ctx.drawItem(held, px + panelW - 20, py + 32); }
            if (TargetHUD.showArmor) { for (int i = 0; i < 4; i++) { ItemStack armor = closest.getInventory().getArmorStack(3 - i); if (!armor.isEmpty()) ctx.drawItem(armor, px + 50 + i * 18, py + 36); } }
        }
    }

    private void renderSoundArrows(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        if (!SoundESP.isActive || mc.player == null) return;
        int cx = sw / 2, cy = sh / 2;
        float playerYaw = mc.player.getYaw();
        synchronized (SoundESP.recentSounds) {
            for (double[] sound : SoundESP.recentSounds) {
                double dx = sound[0] - mc.player.getX(), dz = sound[2] - mc.player.getZ();
                if (dx * dx + dz * dz < 4) continue;
                float angle = (float)(Math.atan2(dz, dx) * 180 / Math.PI) - playerYaw - 90;
                float rad = (float) Math.toRadians(angle);
                int arrowDist = Math.min(80, sh / 3);
                int ax = cx + (int)(Math.cos(rad) * arrowDist), ay = cy + (int)(Math.sin(rad) * arrowDist);
                long age = System.currentTimeMillis() - (long) sound[3];
                float fade = 1f - age / 3000f;
                int alpha = Math.max(20, (int)(200 * fade));
                int type = (int) sound[4];
                int col = type == 0 ? (alpha << 24) | 0x55FF55 : type == 1 ? (alpha << 24) | 0xFF5555 : (alpha << 24) | 0xFFAA00;
                ctx.fill(ax - 2, ay - 2, ax + 3, ay + 3, col);
            }
        }
    }

    private void renderBlockArrows(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        Module blockEsp = KrystalClient.INSTANCE.getModuleManager().getModule("Block ESP");
        if (blockEsp == null || !blockEsp.isEnabled() || mc.player == null) return;
        int cx = sw / 2, cy = sh / 2;
        float playerYaw = mc.player.getYaw();
        int ac = com.krystal.modules.client.GuiModule.getAccentColor();
        synchronized (BlockESP.farBlocks) {
            for (double[] fb : BlockESP.farBlocks) {
                double dx = fb[0] - mc.player.getX(), dz = fb[2] - mc.player.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                float angle = (float)(Math.atan2(dz, dx) * 180 / Math.PI) - playerYaw - 90;
                float rad = (float) Math.toRadians(angle);
                int edgePad = 30, maxX = sw / 2 - edgePad, maxY = sh / 2 - edgePad;
                float cos = (float) Math.cos(rad), sin = (float) Math.sin(rad);
                float scale = Math.min(Math.abs(maxX / (cos + 0.001f)), Math.abs(maxY / (sin + 0.001f)));
                scale = Math.min(scale, Math.min(maxX, maxY));
                int ax = cx + (int)(cos * scale), ay = cy + (int)(sin * scale);
                long age = System.currentTimeMillis() - (long) fb[3];
                float fade = Math.min(1f, 1f - (age - 10000) / 5000f);
                if (fade < 0.05f) continue;
                int alpha = (int)(220 * Math.min(1f, fade));
                int col = (alpha << 24) | (ac & 0x00FFFFFF);
                ctx.fill(ax - 2, ay - 2, ax + 3, ay + 3, col);
                String distTxt = (int)dist + "m";
                int tw = mc.textRenderer.getWidth(distTxt);
                ctx.drawText(mc.textRenderer, distTxt, ax - tw / 2, ay + 8, col, true);
            }
        }
    }

    // ── Smooth circular Radar ──
    private void renderRadar(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        if (!RadarHUD.isActive || mc.player == null || mc.world == null) return;
        int size = RadarHUD.radarSize;
        int radarX = 10, radarY = sh - size - 10;
        int cx = radarX + size / 2, cy = radarY + size / 2;
        float range = RadarHUD.radarRange;
        int radius = size / 2;

        // Smooth circular background (draw full circle efficiently)
        for (int y = radarY; y < radarY + size; y++) {
            float dy = y - cy + 0.5f;
            float halfW = (float) Math.sqrt(Math.max(0, radius * radius - dy * dy));
            int x1 = (int)(cx - halfW), x2 = (int)(cx + halfW);
            float edgeDist = Math.abs(dy) / radius;
            int a = (int)(0x68 * (1f - edgeDist * 0.3f));
            ctx.fill(x1, y, x2, y + 1, (a << 24) | 0x0a1420);
        }

        // Smooth outer ring (more points for smoother circle)
        for (int i = 0; i < 200; i++) {
            float a = (float)(i * Math.PI * 2 / 200);
            float bxf = cx + (float)(Math.cos(a) * radius);
            float byf = cy + (float)(Math.sin(a) * radius);
            int bx = (int) bxf, by = (int) byf;
            ctx.fill(bx, by, bx + 1, by + 1, 0x5000CCFF);
        }

        // Inner rings - dotted style
        for (float ring = 0.33f; ring < 1f; ring += 0.33f) {
            for (int i = 0; i < 100; i++) {
                float a = (float)(i * Math.PI * 2 / 100);
                int bx = cx + (int)(Math.cos(a) * radius * ring);
                int by = cy + (int)(Math.sin(a) * radius * ring);
                ctx.fill(bx, by, bx + 1, by + 1, 0x12FFFFFF);
            }
        }

        // Soft crosshairs (faded)
        for (int i = -radius + 6; i < radius - 6; i++) {
            float fade = 1f - Math.abs(i) / (float)(radius - 6);
            fade *= fade; // quadratic falloff
            int a = (int)(0x10 * fade);
            ctx.fill(cx + i, cy, cx + i + 1, cy + 1, (a << 24) | 0xFFFFFF);
            ctx.fill(cx, cy + i, cx + 1, cy + i + 1, (a << 24) | 0xFFFFFF);
        }

        // Center dot (you) — smooth 5x5 diamond
        int[] cds = {0, -2, -1, -1, -2, 0, -1, 0, 0, 0, 1, 0, 2, 0, -1, 1, 0, 1, 1, 1, 0, 2};
        for (int k = 0; k < cds.length; k += 2) {
            int ddx = cds[k], ddy = cds[k + 1];
            int dist = Math.abs(ddx) + Math.abs(ddy);
            int a = dist <= 1 ? 0xDD : 0x88;
            ctx.fill(cx + ddx, cy + ddy, cx + ddx + 1, cy + ddy + 1, (a << 24) | 0xFFFFFF);
        }

        // N indicator
        float yawRad = (float) Math.toRadians(mc.player.getYaw());
        int nx = cx + (int)(-Math.sin(yawRad) * (radius - 8));
        int ny = cy + (int)(-Math.cos(yawRad) * (radius - 8));
        ctx.drawText(mc.textRenderer, "N", nx - 2, ny - 4, 0xCC00CCFF, true);

        // Players — smooth round 5x5 dots
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            double dx = p.getX() - mc.player.getX(), dz = p.getZ() - mc.player.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > range) continue;
            double rx = dx * Math.cos(yawRad) + dz * Math.sin(yawRad);
            double rz = -dx * Math.sin(yawRad) + dz * Math.cos(yawRad);
            int dotX = cx + (int)(rx / range * (radius - 8));
            int dotY = cy + (int)(rz / range * (radius - 8));
            float dDist = (float)Math.sqrt((dotX - cx) * (dotX - cx) + (dotY - cy) * (dotY - cy));
            if (dDist > radius - 5) {
                dotX = cx + (int)((dotX - cx) / dDist * (radius - 5));
                dotY = cy + (int)((dotY - cy) / dDist * (radius - 5));
            }
            // Smooth 5x5 circle dot
            for (int ddy = -2; ddy <= 2; ddy++)
                for (int ddx = -2; ddx <= 2; ddx++) {
                    float d = ddx * ddx + ddy * ddy;
                    if (d <= 5) {
                        int a = d <= 1 ? 0xFF : (d <= 2 ? 0xCC : 0x66);
                        ctx.fill(dotX + ddx, dotY + ddy, dotX + ddx + 1, dotY + ddy + 1, (a << 24) | 0xFF3333);
                    }
                }
        }

        // Mobs
        if (RadarHUD.showMobs) {
            for (Entity e : mc.world.getEntities()) {
                if (!(e instanceof LivingEntity) || e instanceof PlayerEntity) continue;
                double dx = e.getX() - mc.player.getX(), dz = e.getZ() - mc.player.getZ();
                if (dx * dx + dz * dz > range * range) continue;
                double rx = dx * Math.cos(yawRad) + dz * Math.sin(yawRad);
                double rz = -dx * Math.sin(yawRad) + dz * Math.cos(yawRad);
                int dotX = cx + (int)(rx / range * (radius - 8));
                int dotY = cy + (int)(rz / range * (radius - 8));
                float dDist = (float)Math.sqrt((dotX - cx) * (dotX - cx) + (dotY - cy) * (dotY - cy));
                if (dDist > radius - 5) { dotX = cx + (int)((dotX - cx) / dDist * (radius - 5)); dotY = cy + (int)((dotY - cy) / dDist * (radius - 5)); }
                int col = (e instanceof HostileEntity) ? 0xFF8800 : 0x55FF55;
                for (int ddy = -1; ddy <= 1; ddy++)
                    for (int ddx = -1; ddx <= 1; ddx++)
                        if (ddx * ddx + ddy * ddy <= 1)
                            ctx.fill(dotX + ddx, dotY + ddy, dotX + ddx + 1, dotY + ddy + 1, 0xCC000000 | col);
            }
        }
    }

    private void renderCursorESP(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        if (!CursorESP.isActive || mc.player == null || mc.crosshairTarget == null) return;
        int px = sw - 150, py = sh - 50;
        String line1 = "", line2 = "";
        if (mc.crosshairTarget.getType() == HitResult.Type.BLOCK) {
            BlockHitResult bhr = (BlockHitResult) mc.crosshairTarget;
            BlockPos pos = bhr.getBlockPos();
            Block block = mc.world.getBlockState(pos).getBlock();
            line1 = block.getName().getString();
            line2 = String.format("%.1fm | %d %d %d", Math.sqrt(mc.player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)), pos.getX(), pos.getY(), pos.getZ());
        } else if (mc.crosshairTarget.getType() == HitResult.Type.ENTITY) {
            EntityHitResult ehr = (EntityHitResult) mc.crosshairTarget;
            Entity e = ehr.getEntity();
            line1 = e.getName().getString();
            line2 = e instanceof LivingEntity le ? String.format("%.1f HP | %.1fm", le.getHealth(), Math.sqrt(mc.player.squaredDistanceTo(e))) : String.format("%.1fm", Math.sqrt(mc.player.squaredDistanceTo(e)));
        } else return;
        int tw1 = mc.textRenderer.getWidth(line1), tw2 = mc.textRenderer.getWidth(line2);
        int panelW = Math.max(tw1, tw2) + 12;
        ctx.fill(px, py, px + panelW, py + 26, 0xB0101820);
        int ac = com.krystal.modules.client.GuiModule.getAccentColor();
        ctx.fill(px, py, px + panelW, py + 1, 0xC0000000 | (ac & 0x00FFFFFF));
        ctx.drawText(mc.textRenderer, line1, px + 4, py + 3, 0xFFFFFFFF, true);
        ctx.drawText(mc.textRenderer, line2, px + 4, py + 14, 0xFFAAAAAA, true);
    }

    private void renderBotNotifications(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        List<NotificationManager.Notification> notifs = NotificationManager.getNotifications();
        int y = sh - 50;
        for (int i = notifs.size() - 1; i >= 0; i--) {
            NotificationManager.Notification n = notifs.get(i);
            if (!n.bottom) continue;
            long age = System.currentTimeMillis() - n.time;
            float fade = age < 4000 ? 1f : 1f - (age - 4000) / 1000f;
            int alpha = (int)(fade * 255);
            if (alpha < 10) continue;
            int tw = mc.textRenderer.getWidth(n.message);
            int px = sw / 2 - tw / 2 - 10, panelW = tw + 20;
            ctx.fill(px, y - 4, px + panelW, y + 14, ((int)(alpha * 0.85f)) << 24 | 0x0a0f18);
            int ac = com.krystal.modules.client.GuiModule.getAccentColor();
            ctx.fill(px, y - 4, px + panelW, y - 2, (alpha << 24) | (ac & 0x00FFFFFF));
            ctx.fill(px, y + 13, px + panelW, y + 14, ((int)(alpha * 0.5f) << 24) | (ac & 0x00FFFFFF));
            ctx.drawText(mc.textRenderer, n.message, px + 10, y, (alpha << 24) | 0xFFFFFF, true);
            y -= 22;
        }
    }

    private void renderTotemCounter(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        Module tc = KrystalClient.INSTANCE.getModuleManager().getModule("Totem Counter");
        if (tc == null || !tc.isEnabled() || TotemCounter.totemPops.isEmpty()) return;
        int y = 80;
        ctx.drawText(mc.textRenderer, "Totem Pops:", 4, y, 0xFFFFD700, true); y += 12;
        for (Map.Entry<String, Integer> entry : TotemCounter.totemPops.entrySet()) {
            ctx.drawText(mc.textRenderer, entry.getKey() + ": " + entry.getValue(), 8, y, 0xFFFFAAAA, true); y += 10;
        }
    }

    // ── SpotiPlay rounded display ──
    private void renderMusicInfo(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        Module mp = KrystalClient.INSTANCE.getModuleManager().getModule("SpotiPlay");
        if (mp == null || !mp.isEnabled()) return;

        if (MusicPlayer.spotifyMode) {
            String song = MusicPlayer.currentSong;
            String artist = MusicPlayer.currentArtist;
            boolean hasSong = !song.isEmpty();

            if (!hasSong) {
                song = "Not playing";
                artist = "";
            }
            if (song.length() > 28) song = song.substring(0, 25) + "...";
            if (artist.length() > 22) artist = artist.substring(0, 19) + "...";

            int songW = mc.textRenderer.getWidth(song);
            int artistW = artist.isEmpty() ? 0 : mc.textRenderer.getWidth(artist);
            int panelW = Math.max(songW, artistW) + 30;
            int panelH = hasSong ? 30 : 20;
            int px = sw - panelW - 8, py = sh - panelH - 8;

            // Smooth rounded background (corner rounding via insets)
            int r = 5;
            ctx.fill(px + r, py, px + panelW - r, py + panelH, 0xB0101820);
            ctx.fill(px, py + r, px + panelW, py + panelH - r, 0xB0101820);
            ctx.fill(px + 1, py + 1, px + panelW - 1, py + panelH - 1, 0xB0101820);
            ctx.fill(px + 2, py + 2, px + panelW - 2, py + panelH - 2, 0xAA101820);
            // Top highlight
            ctx.fill(px + r, py + 1, px + panelW - r, py + 2, 0x15FFFFFF);

            // Spotify green rounded accent bar (left side)
            ctx.fill(px + 3, py + r, px + 5, py + panelH - r, 0xFF1DB954);
            // Small dot at top and bottom of bar
            ctx.fill(px + 4, py + r - 1, px + 5, py + r, 0xFF1DB954);
            ctx.fill(px + 4, py + panelH - r, px + 5, py + panelH - r + 1, 0xFF1DB954);

            // Song name
            ctx.drawText(mc.textRenderer, "\u266B " + song, px + 12, py + 5, hasSong ? 0xFFFFFFFF : 0xFF888888, true);
            // Artist
            if (hasSong && !artist.isEmpty()) {
                ctx.drawText(mc.textRenderer, artist, px + 12, py + 17, 0xFF1DB954, true);
            }
        } else {
            String track = MusicPlayer.TRACK_NAMES[MusicPlayer.currentTrack % MusicPlayer.TRACK_NAMES.length];
            String text = "\u266B " + track;
            int tw = mc.textRenderer.getWidth(text);
            int panelW = tw + 16;
            int px = sw - panelW - 8, py = sh - 22;
            int r = 5;
            ctx.fill(px + r, py, px + panelW - r, py + 16, 0x80101820);
            ctx.fill(px, py + r, px + panelW, py + 16 - r, 0x80101820);
            ctx.fill(px + 1, py + 1, px + panelW - 1, py + 15, 0x80101820);
            ctx.drawText(mc.textRenderer, text, px + 8, py + 4, 0xFFFF69B4, true);
        }
    }

    private void renderModuleList(DrawContext context, MinecraftClient mc, int color, int screenW) {
        List<Module> enabled = new ArrayList<>();
        Set<String> currentlyEnabled = new HashSet<>();
        for (Module m : KrystalClient.INSTANCE.getModuleManager().getModules()) {
            if (m.isEnabled() && !m.getName().equals("HUD") && !m.getName().equals("GUI Settings")) {
                enabled.add(m); currentlyEnabled.add(m.getName());
            }
        }
        enabled.sort(Comparator.comparingInt(m -> -mc.textRenderer.getWidth(m.getName())));
        for (Module m : KrystalClient.INSTANCE.getModuleManager().getModules()) {
            String name = m.getName();
            float current = moduleAnimations.getOrDefault(name, 0f);
            float speed = 0.12f * RenderPipeline.getTickScalar();
            current = currentlyEnabled.contains(name) ? Math.min(1f, current + speed) : Math.max(0f, current - speed);
            moduleAnimations.put(name, current);
        }
        previouslyEnabled.clear(); previouslyEnabled.addAll(currentlyEnabled);
        int modY = 4;
        List<Map.Entry<String, Float>> allAnims = new ArrayList<>();
        for (Module m : enabled) { float anim = moduleAnimations.getOrDefault(m.getName(), 0f); if (anim > 0.01f) allAnims.add(Map.entry(m.getName(), anim)); }
        for (Map.Entry<String, Float> entry : moduleAnimations.entrySet()) { if (entry.getValue() > 0.01f && !currentlyEnabled.contains(entry.getKey())) allAnims.add(entry); }
        allAnims.sort((a, b) -> mc.textRenderer.getWidth(b.getKey()) - mc.textRenderer.getWidth(a.getKey()));
        for (Map.Entry<String, Float> entry : allAnims) {
            String name = entry.getKey(); float anim = entry.getValue();
            int w = mc.textRenderer.getWidth(name); float eased = easeOutCubic(anim);
            int xOff = (int)((1f - eased) * (w + 10)); int alpha = (int)(255 * eased);
            int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
            int animColor = (alpha << 24) | (r << 16) | (g << 8) | b;
            int bgAlpha = (int)(0x40 * eased);
            context.fill(screenW - w - 6 + xOff, modY - 1, screenW + xOff, modY + 9, (bgAlpha << 24));
            int ac = com.krystal.modules.client.GuiModule.getAccentColor();
            int acAlpha = (int)(0xC0 * eased);
            context.fill(screenW - w - 7 + xOff, modY - 1, screenW - w - 6 + xOff, modY + 9, (acAlpha << 24) | (ac & 0x00FFFFFF));
            context.drawText(mc.textRenderer, name, screenW - w - 4 + xOff, modY, animColor, true);
            modY += 11;
        }
    }

    private float easeOutCubic(float t) { return 1f - (float) Math.pow(1 - t, 3); }

    private float[] worldToScreen(MinecraftClient mc, double wx, double wy, double wz, int sw, int sh) {
        try {
            Vec3d cam = mc.gameRenderer.getCamera().getPos();
            double dx = wx - cam.x, dy = wy - cam.y, dz = wz - cam.z;
            float yaw = (float) Math.toRadians(-mc.gameRenderer.getCamera().getYaw());
            float pitch = (float) Math.toRadians(-mc.gameRenderer.getCamera().getPitch());
            double cosYaw = Math.cos(yaw), sinYaw = Math.sin(yaw), cosPitch = Math.cos(pitch), sinPitch = Math.sin(pitch);
            double rx = dx * cosYaw - dz * sinYaw;
            double ry_temp = dx * sinYaw + dz * cosYaw;
            double ry = dy * cosPitch - ry_temp * sinPitch;
            double rz = dy * sinPitch + ry_temp * cosPitch;
            if (rz <= 0.1) return null;
            double fov = mc.options.getFov().getValue();
            double aspect = (double) sw / sh;
            double halfFov = Math.tan(Math.toRadians(fov / 2.0));
            double screenX = (rx / (rz * halfFov * aspect)) * 0.5 + 0.5;
            double screenY = (-ry / (rz * halfFov)) * 0.5 + 0.5;
            return new float[]{(float)(screenX * sw), (float)(screenY * sh), (float)rz};
        } catch (Exception e) { return null; }
    }

    private void renderTNTTimers(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        if (!TNTTimer.isActive || mc.world == null || mc.player == null) return;
        for (Entity e : mc.world.getEntities()) {
            if (e instanceof TntEntity tnt) {
                if (mc.player.squaredDistanceTo(tnt) > 10000) continue;
                float seconds = tnt.getFuse() / 20f;
                String text = String.format("%.1fs", seconds);
                float[] screen = worldToScreen(mc, tnt.getX(), tnt.getY() + 1.5, tnt.getZ(), sw, sh);
                if (screen == null) continue;
                int sx = (int) screen[0], sy = (int) screen[1];
                int tw = mc.textRenderer.getWidth(text);
                int col = seconds > 2.0f ? 0xFFFFFF55 : seconds > 1.0f ? 0xFFFF8800 : 0xFFFF2222;
                int bgAlpha = 0xB0;
                if (seconds < 1.0f) { float pulse = (float)(0.5 + 0.5 * Math.sin(System.currentTimeMillis() * 0.02)); bgAlpha = (int)(0x60 + 0x90 * pulse); }
                ctx.fill(sx - tw / 2 - 3, sy - 2, sx + tw / 2 + 3, sy + 10, (bgAlpha << 24) | 0x101010);
                ctx.drawText(mc.textRenderer, text, sx - tw / 2, sy, col, true);
                String label = "TNT"; int lw = mc.textRenderer.getWidth(label);
                ctx.drawText(mc.textRenderer, label, sx - lw / 2, sy - 11, 0xAAFF4444, true);
            }
        }
    }

    private void renderNameTags(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        if (!NameTags.isActive || mc.world == null || mc.player == null) return;
        List<NameTags.PlayerData> players = NameTags.getPlayerData();
        for (NameTags.PlayerData pd : players) {
            PlayerEntity p = pd.player;
            float tickDelta = mc.getRenderTickCounter().getTickDelta(true);
            double px = p.prevX + (p.getX() - p.prevX) * tickDelta;
            double py = p.prevY + (p.getY() - p.prevY) * tickDelta;
            double pz = p.prevZ + (p.getZ() - p.prevZ) * tickDelta;
            float[] screen = worldToScreen(mc, px, py + 2.4, pz, sw, sh);
            if (screen == null) continue;
            float depth = screen[2];
            float scale = Math.max(0.5f, Math.min(1.5f, 8f / depth));
            int sx = (int) screen[0], sy = (int) screen[1];
            StringBuilder info = new StringBuilder(pd.name);
            if (NameTags.showHealth) {
                info.append(" \u00A7");
                if (pd.health > pd.maxHealth * 0.5f) info.append("a");
                else if (pd.health > pd.maxHealth * 0.25f) info.append("e");
                else info.append("c");
                info.append(String.format("%.0f", pd.health));
                if (pd.absorption > 0) info.append("\u00A76+" + String.format("%.0f", pd.absorption));
                info.append("\u00A7r HP");
            }
            if (NameTags.showDistance) info.append(" \u00A77" + String.format("%.0fm", pd.distance) + "\u00A7r");
            if (NameTags.showPops && pd.pops > 0) info.append(" \u00A76" + pd.pops + " pop" + (pd.pops > 1 ? "s" : "") + "\u00A7r");
            String text = info.toString();
            int tw = mc.textRenderer.getWidth(text);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(sx, sy, 0);
            ctx.getMatrices().scale(scale, scale, 1f);
            ctx.getMatrices().translate(-sx, -sy, 0);
            int panelX = sx - tw / 2 - 4, panelY = sy - 2, panelW = tw + 8, panelH = 12;
            ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xB0101820);
            int ac = com.krystal.modules.client.GuiModule.getAccentColor();
            ctx.fill(panelX, panelY + panelH, panelX + panelW, panelY + panelH + 1, 0x80000000 | (ac & 0x00FFFFFF));
            ctx.drawText(mc.textRenderer, text, sx - tw / 2, sy, 0xFFFFFFFF, true);
            if (NameTags.showArmor) {
                int itemY = sy + 14, itemStartX = sx - 45;
                if (!pd.heldItem.isEmpty()) ctx.drawItem(pd.heldItem, itemStartX - 18, itemY);
                for (int i = 0; i < 4; i++) if (pd.armor[i] != null && !pd.armor[i].isEmpty()) ctx.drawItem(pd.armor[i], itemStartX + i * 18, itemY);
                if (!pd.offhandItem.isEmpty()) ctx.drawItem(pd.offhandItem, itemStartX + 4 * 18 + 4, itemY);
            }
            ctx.getMatrices().pop();
        }
    }

    // ── Item nametags (when crouching) ──
    private void renderItemTags(DrawContext ctx, MinecraftClient mc, int sw, int sh) {
        if (!NameTags.isActive || !NameTags.showItems || mc.world == null || mc.player == null) return;
        if (!mc.player.isSneaking()) return;

        List<NameTags.ItemData> items = NameTags.getItemData();
        for (NameTags.ItemData id : items) {
            ItemEntity ie = id.entity;
            float tickDelta = mc.getRenderTickCounter().getTickDelta(true);
            double ix = ie.prevX + (ie.getX() - ie.prevX) * tickDelta;
            double iy = ie.prevY + (ie.getY() - ie.prevY) * tickDelta + 0.8;
            double iz = ie.prevZ + (ie.getZ() - ie.prevZ) * tickDelta;
            float[] screen = worldToScreen(mc, ix, iy, iz, sw, sh);
            if (screen == null) continue;
            float depth = screen[2];
            float scale = Math.max(0.4f, Math.min(1.0f, 5f / depth));
            int sx = (int) screen[0], sy = (int) screen[1];
            String text = id.count > 1 ? id.name + " x" + id.count : id.name;
            int tw = mc.textRenderer.getWidth(text);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(sx, sy, 0);
            ctx.getMatrices().scale(scale, scale, 1f);
            ctx.getMatrices().translate(-sx, -sy, 0);
            int panelX = sx - tw / 2 - 3, panelY = sy - 1;
            ctx.fill(panelX, panelY, panelX + tw + 6, panelY + 11, 0x90101820);
            ctx.drawText(mc.textRenderer, text, sx - tw / 2, sy, 0xFFDDDDDD, true);
            ctx.getMatrices().pop();
        }
    }
}
