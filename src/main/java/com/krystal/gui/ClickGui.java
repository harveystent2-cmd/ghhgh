package com.krystal.gui;

import com.krystal.client.KrystalClient;
import com.krystal.config.ConfigManager;
import com.krystal.modules.Module;
import com.krystal.modules.Module.Category;
import com.krystal.modules.combat.*;
import com.krystal.modules.misc.*;
import com.krystal.modules.main.*;
import com.krystal.modules.render.*;
import com.krystal.modules.client.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.awt.Color;
import java.util.*;

public class ClickGui extends Screen {
    private static final int WHITE = 0xFFFFFFFF, GRAY = 0xFFaaaaaa, GREEN = 0xFF55ff55;
    private static final int COL_W = 140, COL_S = 5, HDR_H = 24, MOD_H = 20, MOD_S = 2;

    private int startX = 10, startY = 10;
    private Module settingsMod = null;
    private int setX, setY;
    private boolean dragging = false, sliding = false;
    private int activeSlideY = -1;
    private int dragOX, dragOY;
    private String search = "";
    private boolean searchFocus = false;
    private String blockSearch = "";
    private boolean blockSearchFocus = false;
    private int blockScrollOffset = 0;

    // ── Animation state ──
    private final Map<String, Float> hoverAnim = new HashMap<>();
    private final Map<String, Float> toggleAnim = new HashMap<>();
    private float panelAnim = 0f;
    private long panelOpenTime = 0;
    private long guiOpenTime;
    private float accentPulse = 0f;

    // ── Mouse trail ──
    private final LinkedList<long[]> trail = new LinkedList<>(); // {x, y, time}
    private int configScrollOffset = 0;

    public ClickGui() {
        super(Text.literal("KrystalClient"));
        guiOpenTime = System.currentTimeMillis();
    }

    private int accent() { return GuiModule.getAccentColor(); }

    private int accentWithAlpha(int alpha) {
        int c = accent();
        return (alpha << 24) | (c & 0x00FFFFFF);
    }

    // ── Smooth easing ──
    private float easeOutCubic(float t) {
        return 1f - (float) Math.pow(1 - t, 3);
    }

    private float easeOutBack(float t) {
        float c1 = 1.70158f;
        float c3 = c1 + 1;
        return (float) (1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2));
    }

    private float lerp(float a, float b, float t) {
        return a + (b - a) * Math.max(0, Math.min(1, t));
    }

    // ── Smooth rounded rect (same as before) ──
    private void drawSmoothRoundedRect(DrawContext ctx, int x, int y, int w, int h, int color, int radius) {
        if (w <= 0 || h <= 0) return;
        radius = Math.min(radius, Math.min(w / 2, h / 2));
        int a = (color >> 24) & 0xFF;
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        ctx.fill(x + radius, y, x + w - radius, y + h, color);
        ctx.fill(x, y + radius, x + radius, y + h - radius, color);
        ctx.fill(x + w - radius, y + radius, x + w, y + h - radius, color);
        drawSmoothCorner(ctx, x, y, radius, 0, a, r, g, b);
        drawSmoothCorner(ctx, x + w - radius, y, radius, 1, a, r, g, b);
        drawSmoothCorner(ctx, x, y + h - radius, radius, 2, a, r, g, b);
        drawSmoothCorner(ctx, x + w - radius, y + h - radius, radius, 3, a, r, g, b);
    }

    private void drawSmoothCorner(DrawContext ctx, int cx, int cy, int radius, int corner, int a, int r, int g, int b) {
        for (int px = 0; px < radius; px++) {
            for (int py = 0; py < radius; py++) {
                float dx, dy;
                switch (corner) {
                    case 0: dx = radius - px - 0.5f; dy = radius - py - 0.5f; break;
                    case 1: dx = px + 0.5f; dy = radius - py - 0.5f; break;
                    case 2: dx = radius - px - 0.5f; dy = py + 0.5f; break;
                    default: dx = px + 0.5f; dy = py + 0.5f; break;
                }
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float coverage = radius - dist + 0.5f;
                if (coverage > 0) {
                    coverage = Math.min(1.0f, coverage);
                    int alpha = (int) (a * coverage);
                    if (alpha > 0) {
                        int col = (alpha << 24) | (r << 16) | (g << 8) | b;
                        ctx.fill(cx + px, cy + py, cx + px + 1, cy + py + 1, col);
                    }
                }
            }
        }
    }

    private void drawPill(DrawContext ctx, int x, int y, int w, int h, int color) {
        int radius = h / 2;
        drawSmoothRoundedRect(ctx, x, y, w, h, color, radius);
    }

    // ── Static accent underline ──
    private void drawAccentLine(DrawContext ctx, int x, int y, int w, int h) {
        drawPill(ctx, x, y, w, h, accent());
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) {}

    @Override
    public void render(DrawContext c, int mx, int my, float d) {
        // Update animations
        float dt = d / 20f; // approximate delta
        accentPulse += 0.05f;

        // Update hover/toggle animations
        for (Module mod : KrystalClient.INSTANCE.getModuleManager().getModules()) {
            String key = mod.getName();
            float target = mod.isEnabled() ? 1f : 0f;
            float cur = toggleAnim.getOrDefault(key, mod.isEnabled() ? 1f : 0f);
            toggleAnim.put(key, lerp(cur, target, 0.15f));
        }

        // Panel animation
        if (settingsMod != null) {
            panelAnim = lerp(panelAnim, 1f, 0.18f);
        }

        // Fade-in overlay
        float guiFade = Math.min(1f, (System.currentTimeMillis() - guiOpenTime) / 200f);
        int overlayAlpha = (int)(0x60 * guiFade);
        c.fill(0, 0, width, height, (overlayAlpha << 24));

        // Glass theme: subtle border glow on overlay
        if (Theme.isGlass()) {
            int ac = accent();
            int glowA = (int)(15 * guiFade);
            c.fill(0, 0, width, 1, (glowA << 24) | (ac & 0x00FFFFFF));
            c.fill(0, height - 1, width, height, (glowA << 24) | (ac & 0x00FFFFFF));
        }

        int x = startX;
        x = drawCol(c, x, "COMBAT", Category.COMBAT, mx, my);
        x = drawCol(c, x, "MISC", Category.MISC, mx, my);
        x = drawCol(c, x, "DONUT", Category.DONUT, mx, my);
        x = drawCol(c, x, "RENDER", Category.RENDER, mx, my);
        x = drawCol(c, x, "CLIENT", Category.CLIENT, mx, my);
        drawSearch(c, x, mx, my);
        if (settingsMod != null) drawPanel(c, mx, my);

        // Mouse trail
        if (Custom.trailEnabled) {
            trail.addFirst(new long[]{mx, my, System.currentTimeMillis()});
            while (trail.size() > Custom.trailLength) trail.removeLast();
            // Remove old trail points
            long now = System.currentTimeMillis();
            trail.removeIf(p -> now - p[2] > 400);
            
            for (int i = 0; i < trail.size() - 1; i++) {
                long[] p1 = trail.get(i);
                long[] p2 = trail.get(i + 1);
                float progress = (float) i / trail.size();
                float alpha2 = Custom.trailFade ? (1f - progress) : 0.8f;
                Color tc = Custom.getTrailColor(progress);
                int ta = (int)(alpha2 * 180);
                int trailCol = (ta << 24) | (tc.getRed() << 16) | (tc.getGreen() << 8) | tc.getBlue();
                int th = Math.max(1, Custom.trailThickness - (int)(progress * Custom.trailThickness));
                c.fill((int) p1[0] - th/2, (int) p1[1] - th/2, (int) p1[0] + th/2 + 1, (int) p1[1] + th/2 + 1, trailCol);
            }
        }

        // Config load animation overlay
        Configs cfgMod = (Configs) KrystalClient.INSTANCE.getModuleManager().getModule("Configs");
        if (cfgMod != null && cfgMod.hasLoadAnimation()) {
            float p = cfgMod.getLoadAnimProgress();
            float flash = (float) Math.sin(p * Math.PI);
            int flashAlpha = (int)(flash * 60);
            int ac = accent();
            c.fill(0, 0, width, height, (flashAlpha << 24) | (ac & 0x00FFFFFF));
            if (p < 0.5f) {
                String txt = "Loaded: " + cfgMod.lastLoadedConfig;
                int tw = textRenderer.getWidth(txt);
                int tAlpha = (int)(255 * Math.min(1f, p * 4));
                c.drawText(textRenderer, txt, width / 2 - tw / 2, height / 2, (tAlpha << 24) | 0xFFFFFF, true);
            }
        }
    }

    private int drawCol(DrawContext c, int x, String n, Category cat, int mx, int my) {
        List<Module> m = KrystalClient.INSTANCE.getModuleManager().getModulesByCategory(cat);
        int h = HDR_H + m.size() * (MOD_H + MOD_S) + 8;

        // Column slide-in animation
        float guiFade = Math.min(1f, (System.currentTimeMillis() - guiOpenTime) / 300f);
        float slideEase = easeOutCubic(guiFade);
        int offsetY = (int)((1f - slideEase) * 20);

        int dy = startY + offsetY;

        drawSmoothRoundedRect(c, x, dy, COL_W, h, Theme.getColBg(slideEase), 14);
        drawSmoothRoundedRect(c, x, dy, COL_W, HDR_H, Theme.getHdrBg(slideEase), 14);

        if (Theme.isGlass()) {
            // Subtle top frosted highlight
            c.fill(x + 8, dy + 1, x + COL_W - 8, dy + 2, Theme.getGlassHighlight());
            // Soft inner glow (very faint)
            c.fill(x + 3, dy + 3, x + COL_W - 3, dy + HDR_H - 1, Theme.getGlassGlow(slideEase));
        }

        // Pulsing accent glow line
        drawAccentLine(c, x + 8, dy + HDR_H - 3, COL_W - 16, 2);

        c.drawText(textRenderer, n, x + 10, dy + 8, accent(), false);
        int modY = dy + HDR_H + 4;
        for (Module mod : m) {
            drawMod(c, x + 4, modY, COL_W - 8, mod, mx, my);
            modY += MOD_H + MOD_S;
        }
        return x + COL_W + COL_S;
    }

    private void drawSearch(DrawContext c, int x, int mx, int my) {
        List<Module> res = KrystalClient.INSTANCE.getModuleManager().searchModules(search);
        int h = HDR_H + 24 + res.size() * (MOD_H + MOD_S) + 8;
        if (h < 80) h = 80;

        float guiFade = Math.min(1f, (System.currentTimeMillis() - guiOpenTime) / 300f);
        float slideEase = easeOutCubic(guiFade);
        int offsetY = (int)((1f - slideEase) * 20);
        int dy = startY + offsetY;

        drawSmoothRoundedRect(c, x, dy, COL_W, h, Theme.getColBg(slideEase), 14);
        drawSmoothRoundedRect(c, x, dy, COL_W, HDR_H, Theme.getHdrBg(slideEase), 14);
        if (Theme.isGlass()) {
            c.fill(x + 8, dy + 1, x + COL_W - 8, dy + 2, Theme.getGlassHighlight());
        }
        drawAccentLine(c, x + 8, dy + HDR_H - 3, COL_W - 16, 2);

        c.drawText(textRenderer, "SEARCH", x + 10, dy + 8, accent(), false);
        int by = dy + HDR_H + 4;

        drawPill(c, x + 4, by, COL_W - 8, 16, searchFocus ? 0xFF1a2a3a : 0xFF151d28);
        String t = search.isEmpty() && !searchFocus ? "Search..." : search + (searchFocus ? "_" : "");
        c.drawText(textRenderer, t, x + 12, by + 4, search.isEmpty() && !searchFocus ? GRAY : WHITE, false);
        int modY = by + 20;
        for (Module mod : res) {
            drawMod(c, x + 4, modY, COL_W - 8, mod, mx, my);
            modY += MOD_H + MOD_S;
        }
    }

    private void drawMod(DrawContext c, int x, int y, int w, Module m, int mx, int my) {
        boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + MOD_H && settingsMod == null;
        String key = m.getName();

        // Smooth hover animation
        float hTarget = hovered ? 1f : 0f;
        float hCur = hoverAnim.getOrDefault(key, 0f);
        hCur = lerp(hCur, hTarget, 0.2f);
        hoverAnim.put(key, hCur);

        // Smooth toggle animation
        float tAnim = toggleAnim.getOrDefault(key, m.isEnabled() ? 1f : 0f);

        // Background color blending
        int bgR, bgG, bgB, bgA;
        if (tAnim > 0.01f) {
            int ac = accent();
            int acR = (ac >> 16) & 0xFF, acG = (ac >> 8) & 0xFF, acB = ac & 0xFF;
            bgR = (int) lerp(0x15, Math.min(0x1a + acR / 10, 0x2a), tAnim);
            bgG = (int) lerp(0x1d, Math.min(0x3a + acG / 15, 0x4a), tAnim);
            bgB = (int) lerp(0x28, Math.min(0x4a + acB / 15, 0x5a), tAnim);
            bgA = Theme.isGlass() ? 0x50 : 0xFF;
        } else {
            bgR = Theme.isGlass() ? 0x20 : 0x15;
            bgG = Theme.isGlass() ? 0x28 : 0x1d;
            bgB = Theme.isGlass() ? 0x38 : 0x28;
            bgA = Theme.isGlass() ? 0x35 : 0xFF;
        }

        // Apply hover brightening
        if (hCur > 0.01f) {
            bgR = (int) lerp(bgR, Math.min(bgR + 20, 0x30), hCur);
            bgG = (int) lerp(bgG, Math.min(bgG + 20, 0x40), hCur);
            bgB = (int) lerp(bgB, Math.min(bgB + 20, 0x50), hCur);
            if (Theme.isGlass()) bgA = Math.min(bgA + (int)(40 * hCur), 0x80);
        }

        int bgColor = (bgA << 24) | (bgR << 16) | (bgG << 8) | bgB;
        drawSmoothRoundedRect(c, x, y, w, MOD_H, bgColor, 10);

        // Left accent bar with animation
        if (tAnim > 0.01f) {
            int barH = (int)(( MOD_H - 4) * tAnim);
            int barY = y + 2 + (MOD_H - 4 - barH) / 2;
            drawSmoothRoundedRect(c, x, barY, 3, barH, accent(), 2);
        }

        // Hover glow indicator on right
        if (hCur > 0.05f) {
            int glowAlpha = (int)(40 * hCur);
            drawSmoothRoundedRect(c, x + w - 20, y + 4, 12, MOD_H - 8, (glowAlpha << 24) | (accent() & 0x00FFFFFF), 4);
        }

        // Text with color animation
        int textR = (int) lerp(0xAA, 0xFF, Math.max(tAnim, hCur * 0.5f));
        int textColor = 0xFF000000 | (textR << 16) | (textR << 8) | textR;
        c.drawText(textRenderer, m.getName(), x + 10, y + 6, textColor, false);
    }

    // ── Dynamic panel height calculation ──
    private int calcPanelH() {
        if (settingsMod == null) return 110;
        int h = 30; // header + padding

        if (settingsMod instanceof StorageESP) {
            h += 16 * 6; // 6 toggles
            h += 4 + 36; // mode
            h += 4 + 28; // alpha
            h += 4 + 84; // RGB
            h += 36; // keybind
        } else if (settingsMod instanceof PlayerESP) {
            h += 16 * 2; // 2 toggles
            h += 4 + 36; // mode
            h += 4 + 28; // alpha
            h += 4 + 84; // RGB
            h += 36; // keybind
        } else if (settingsMod instanceof SuspiciousESP) {
            h += 16 * 3; // 3 toggles
            h += 4 + 36; // notify
            h += 4 + 36; // mode
            h += 4 + 28; // alpha
            h += 4 + 84; // RGB
            h += 36; // keybind
        } else if (settingsMod instanceof BeehiveESP) {
            h += 16; // 1 toggle
            h += 4 + 36; // mode
            h += 4 + 28; // alpha
            h += 4 + 84; // RGB
            h += 36; // keybind
        } else if (settingsMod instanceof AmethystESP) {
            h += 16 * 3; // 3 toggles
            h += 4 + 36; // notify
            h += 4 + 36; // mode
            h += 4 + 28; // alpha
            h += 4 + 84; // RGB
            h += 36; // keybind
        } else if (settingsMod instanceof BlockESP) {
            h += 16; // 1 toggle
            h += 4 + 36; // notify
            h += 4 + 36; // mode
            h += 4 + 28; // alpha
            h += 16; // search label
            h += 20; // search box
            h += Math.min(6, ((BlockESP) settingsMod).getFilteredBlocks(blockSearch).size()) * 16 + 14; // block list
            h += 4 + 84; // RGB
            h += 36; // keybind
        } else if (settingsMod instanceof ChunkBot) {
            h += 16; // 1 toggle
            h += 4 + 28; // scan speed
            h += 4 + 36; // notify
            h += 4 + 36; // mode
            h += 4 + 28; // alpha
            h += 4 + 84; // RGB
            h += 36; // keybind
        } else if (settingsMod instanceof HUD) {
            h += 16 * 4; // 4 toggles
            h += 6 + 12; // color label
            h += 28 * 3; // RGB
            h += 36; // keybind
        } else if (settingsMod instanceof Theme) {
            h += 16 * 2; // 2 toggles
            h += 6 + 28; // speed
            h += 6 + 12 + 44; // presets
            h += 6 + 12 + 24; // theme mode
        } else if (settingsMod instanceof PVPTweaks) {
            h += 16 * 5; // 5 toggles (added lowFire)
            h += 36; // keybind
        } else if (settingsMod instanceof Configs) {
            h += 20; // name field
            h += 22; // save button
            h += 14; // label
            Configs cfg = (Configs) settingsMod;
            h += Math.min(5, Math.max(1, cfg.savedConfigs.size())) * 20 + 4;
            if (cfg.savedConfigs.size() > 5) h += 14;
        } else if (settingsMod instanceof Custom) {
            h += 16 * 3; // trail toggles
            h += 4 + 28; // trail length
            h += 4 + 28; // trail thickness
            h += 12; // color label
            h += 28 * 3; // trail RGB
            h += 16; // separator
            h += 16 * 1; // JumpESP toggle
            h += 4 + 28; // jump size
            h += 12 + 28 * 3; // jump RGB
            h += 16; // separator
            h += 16 * 1; // RoninHat toggle
            h += 12 + 28 * 3; // ronin RGB
        } else if (settingsMod instanceof HandView) {
            h += 12 + 28; // scaleX
            h += 4 + 28; // scaleY
            h += 4 + 28; // scaleZ
            h += 12 + 28; // posX
            h += 4 + 28; // posY
            h += 4 + 28; // posZ
            h += 4 + 28; // swing speed
            h += 36; // keybind
        } else if (settingsMod instanceof SoundESP) {
            h += 16 * 3; // 3 toggles
            h += 36; // keybind
        } else if (settingsMod instanceof KillEffects) {
            h += 6 + 12 + 24; // effect type selector
            h += 36; // keybind
        } else if (settingsMod instanceof PlayerTrails) {
            h += 16; // fade toggle
            h += 4 + 28; // trail length
            h += 4 + 28; // alpha
            h += 12; // color label
            h += 28 * 3; // RGB
            h += 36; // keybind
        } else if (settingsMod instanceof AutoArmor) {
            h += 28; // equip delay
            h += 36; // keybind
        } else if (settingsMod instanceof TargetHUD) {
            h += 16 * 2; // 2 toggles
            h += 36; // keybind
        } else if (settingsMod instanceof Waypoints) {
            h += 20; // add button
            h += 14; // label
            h += Math.min(5, Math.max(1, Waypoints.waypoints.size())) * 20 + 4;
            h += 36; // keybind
        } else if (settingsMod instanceof Freecam) {
            h += 12 + 28; // speed
            h += 6 + 36; // keybind
        } else if (settingsMod instanceof AutoTotem) {
            h += 28; // speed
            h += 6 + 36; // keybind
        } else if (settingsMod instanceof CrystalOptimizer) {
            h += 12 + 20; // activate key label + bind button
            h += 16 * 3; // autoBreak, autoPlace, antiSuicide toggles
            h += 4 + 28; // place delay
            h += 4 + 28; // break delay
            h += 4 + 28; // place range
            h += 4 + 28; // break range
            h += 4 + 28; // min health
            h += 36; // keybind
        } else if (settingsMod instanceof KeyPearl) {
            h += 12 + 20; // pearl key
            h += 28; // delay
            h += 6 + 36; // keybind
        } else if (settingsMod instanceof KrystalPlus) {
            h += 12; // label
            h += 28 * 3; // RGB
        } else if (settingsMod instanceof HitboxExpander) {
            h += 16; // show hitbox toggle
            h += 4 + 28; // expand size
            h += 36; // keybind
        } else if (settingsMod instanceof FakePlayer) {
            h += 16; // show hitbox toggle
            h += 36; // keybind
        } else if (settingsMod instanceof MusicPlayer) {
            h += 16; // spotify toggle
            if (MusicPlayer.spotifyMode) {
                h += 4 + 28; // poll interval
                h += 4 + 28; // volume
                h += MusicPlayer.hasSpotifySong() ? 28 : 16; // song info
                h += 6 + 26; // playback controls
            } else {
                h += 6 + 12 + 24; // track selector
                h += 4 + 28; // bpm
            }
            h += 36; // keybind
        } else if (settingsMod instanceof RadarHUD) {
            h += 16; // show mobs toggle
            h += 4 + 28; // radar size
            h += 4 + 28; // radar range
            h += 36; // keybind
        } else if (settingsMod instanceof BlockHighlight) {
            h += 16; // rainbow toggle
            h += 12 + 28 * 3; // RGB
            h += 36; // keybind
        } else if (settingsMod instanceof LootBeam) {
            h += 16; // rare only toggle
            h += 36; // keybind
        } else if (settingsMod instanceof TNTTimer) {
            h += 16; // show crystals toggle
            h += 36; // keybind
        } else if (settingsMod instanceof NameTags) {
            h += 16 * 5; // 5 toggles (added showItems)
            h += 4 + 28; // scale slider
            h += 36; // keybind
        } else if (settingsMod instanceof DeathCoords) {
            h += 16 * 2; // 2 toggles
            h += 36; // keybind
        } else if (settingsMod instanceof AimLock) {
            h += 16 * 3; // holdMode, targetPlayers, visibleOnly
            h += 4 + 28; // smoothness
            h += 4 + 28; // range
            h += 12 + 20; // aim key bind
            h += 36; // keybind
        } else if (settingsMod instanceof DoubleAnchor) {
            h += 16; // autoMode toggle
            h += 4 + 28; // placeRange
            h += 4 + 28; // delay
            h += 36; // keybind
        } else if (settingsMod instanceof FPSBooster) {
            h += 16 * 5; // 5 toggles
            h += 36; // keybind
        } else {
            // Default: just keybind
            h += 36;
        }

        return h + 8; // bottom padding
    }

    private void drawPanel(DrawContext c, int mx, int my) {
        int pw = 200, ph = calcPanelH();

        // Clamp panel to screen
        if (setX + pw > width) setX = width - pw - 4;
        if (setY + ph > height) setY = height - ph - 4;
        if (setX < 0) setX = 4;
        if (setY < 0) setY = 4;

        // Animate panel open (slide + fade)
        float animProgress = Math.min(1f, panelAnim);
        float ease = easeOutBack(animProgress);
        float fadeEase = easeOutCubic(animProgress);

        int panelAlpha = Theme.getPanelAlpha(fadeEase);
        int headerAlpha = (int)(0xF5 * fadeEase);
        if (Theme.isGlass()) headerAlpha = (int)(0x65 * fadeEase);
        float scale = 0.9f + 0.1f * ease;

        // Apply scale from center
        int drawX = setX + (int)((1f - scale) * pw / 2);
        int drawY = setY + (int)((1f - scale) * ph / 2);
        int drawW = (int)(pw * scale);
        int drawH = (int)(ph * scale);

        // When animation is ~complete, use exact values
        if (animProgress > 0.95f) {
            drawX = setX; drawY = setY; drawW = pw; drawH = ph;
        }

        drawSmoothRoundedRect(c, drawX, drawY, drawW, drawH, (panelAlpha << 24) | (Theme.isGlass() ? 0x102030 : 0x101820), 14);
        drawSmoothRoundedRect(c, drawX, drawY, drawW, 24, (headerAlpha << 24) | (Theme.isGlass() ? 0x0a1520 : 0x080E15), 14);
        if (Theme.isGlass()) {
            // Subtle frosted top highlight
            c.fill(drawX + 8, drawY + 1, drawX + drawW - 8, drawY + 2, Theme.getGlassHighlight());
        }
        drawAccentLine(c, drawX + 8, drawY + 22, drawW - 16, 2);

        c.drawText(textRenderer, settingsMod.getName(), drawX + 10, drawY + 8, accent(), false);

        // Only draw content once animation is reasonably progressed
        if (animProgress < 0.3f) return;

        int y = setY + 30;
        int sx = setX + 8;
        int sw = pw - 16;

        if (settingsMod instanceof StorageESP e) {
            y = opt(c, y, "Chests", e.showChests, mx, my);
            y = opt(c, y, "Ender Chests", e.showEnderChests, mx, my);
            y = opt(c, y, "Shulkers", e.showShulkers, mx, my);
            y = opt(c, y, "Barrels", e.showBarrels, mx, my);
            y = opt(c, y, "Hoppers", e.showHoppers, mx, my);
            y = opt(c, y, "Tracers", e.showTracers, mx, my);
            y = mode(c, y + 4, mx, my);
            y = lbl(c, y + 4, "Alpha: " + e.alpha); y = sld(c, y, e.alpha, 0, 255, sx, sw);
            y = clr(c, y + 4, e, sx, sw);
            y = keybind(c, y + 4, e, mx, my);
        } else if (settingsMod instanceof PlayerESP e) {
            y = opt(c, y, "Show Box", e.showBox, mx, my);
            y = opt(c, y, "Tracers", e.showTracers, mx, my);
            y = mode(c, y + 4, mx, my);
            y = lbl(c, y + 4, "Alpha: " + e.alpha); y = sld(c, y, e.alpha, 0, 255, sx, sw);
            y = clr(c, y + 4, e, sx, sw);
            y = keybind(c, y + 4, e, mx, my);
        } else if (settingsMod instanceof SuspiciousESP e) {
            y = opt(c, y, "Wandering Trader", e.showWanderingTrader, mx, my);
            y = opt(c, y, "Llamas", e.showLlamas, mx, my);
            y = opt(c, y, "Tracers", e.showTracers, mx, my);
            y = notif(c, y + 4, mx, my);
            y = mode(c, y + 4, mx, my);
            y = lbl(c, y + 4, "Alpha: " + e.alpha); y = sld(c, y, e.alpha, 0, 255, sx, sw);
            y = clr(c, y + 4, e, sx, sw);
            y = keybind(c, y + 4, e, mx, my);
        } else if (settingsMod instanceof BeehiveESP e) {
            y = opt(c, y, "Tracers", e.showTracers, mx, my);
            y = mode(c, y + 4, mx, my);
            y = lbl(c, y + 4, "Alpha: " + e.alpha); y = sld(c, y, e.alpha, 0, 255, sx, sw);
            y = clr(c, y + 4, e, sx, sw);
            y = keybind(c, y + 4, e, mx, my);
        } else if (settingsMod instanceof AmethystESP e) {
            y = opt(c, y, "Clusters", e.showClusters, mx, my);
            y = opt(c, y, "Budding", e.showBuddingAmethyst, mx, my);
            y = opt(c, y, "Tracers", e.showTracers, mx, my);
            y = notif(c, y + 4, mx, my);
            y = mode(c, y + 4, mx, my);
            y = lbl(c, y + 4, "Alpha: " + e.alpha); y = sld(c, y, e.alpha, 0, 255, sx, sw);
            y = clr(c, y + 4, e, sx, sw);
            y = keybind(c, y + 4, e, mx, my);
        } else if (settingsMod instanceof BlockESP e) {
            y = opt(c, y, "Tracers", e.showTracers, mx, my);
            y = notif(c, y + 4, mx, my);
            y = mode(c, y + 4, mx, my);
            y = lbl(c, y + 4, "Alpha: " + e.alpha); y = sld(c, y, e.alpha, 0, 255, sx, sw);
            y = lbl(c, y + 4, "Search blocks:");
            drawPill(c, sx, y, sw, 16, blockSearchFocus ? 0xFF1a2a3a : 0xFF151d28);
            String bs = blockSearch.isEmpty() && !blockSearchFocus ? "Type to search..." : blockSearch + (blockSearchFocus ? "_" : "");
            c.drawText(textRenderer, bs, sx + 8, y + 4, blockSearch.isEmpty() && !blockSearchFocus ? GRAY : WHITE, false);
            y += 20;
            y = blockList(c, y, mx, my, sx, sw);
            y = clr(c, y + 4, e, sx, sw);
            y = keybind(c, y + 4, e, mx, my);
        } else if (settingsMod instanceof ChunkBot e) {
            y = opt(c, y, "Tracers", e.showTracers, mx, my);
            y = lbl(c, y + 4, "Scan Speed: " + e.scanSpeed); y = sld(c, y, e.scanSpeed, 1, 10, sx, sw);
            y = notif(c, y + 4, mx, my);
            y = mode(c, y + 4, mx, my);
            y = lbl(c, y + 4, "Alpha: " + e.alpha); y = sld(c, y, e.alpha, 0, 255, sx, sw);
            y = clr(c, y + 4, e, sx, sw);
            y = keybind(c, y + 4, e, mx, my);
        } else if (settingsMod instanceof HUD e) {
            y = opt(c, y, "Coordinates", e.showCoordinates, mx, my);
            y = opt(c, y, "Direction", e.showDirection, mx, my);
            y = opt(c, y, "FPS", e.showFPS, mx, my);
            y = opt(c, y, "Module List", e.showModules, mx, my);
            y = lbl(c, y + 6, "HUD Color");
            y = lbl(c, y, "R: " + e.hudColor.getRed()); y = sld(c, y, e.hudColor.getRed(), 0, 255, sx, sw);
            y = lbl(c, y, "G: " + e.hudColor.getGreen()); y = sld(c, y, e.hudColor.getGreen(), 0, 255, sx, sw);
            y = lbl(c, y, "B: " + e.hudColor.getBlue()); y = sld(c, y, e.hudColor.getBlue(), 0, 255, sx, sw);
            y = keybind(c, y + 4, e, mx, my);
        } else if (settingsMod instanceof Theme) {
            y = opt(c, y, "Rainbow", Theme.rainbow, mx, my);
            y = opt(c, y, "Breathing", Theme.rainbowBreathing, mx, my);
            y = lbl(c, y + 6, "Speed: " + Theme.rainbowSpeed); y = sld(c, y, Theme.rainbowSpeed, 1, 10, sx, sw);
            y = lbl(c, y + 6, "Presets:");
            y = presets(c, y, mx, my);
            y = lbl(c, y + 6, "Style:");
            y = themeMode(c, y, mx, my);
        } else if (settingsMod instanceof PVPTweaks) {
            y = opt(c, y, "No Particles", PVPTweaks.noParticles, mx, my);
            y = opt(c, y, "No Camera Shake", PVPTweaks.noCameraShake, mx, my);
            y = opt(c, y, "No Fire Overlay", PVPTweaks.noFireOverlay, mx, my);
            y = opt(c, y, "Low Fire", PVPTweaks.lowFire, mx, my);
            y = opt(c, y, "No View Bob", PVPTweaks.noBobbing, mx, my);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof Configs cfg) {
            // Config name input
            drawPill(c, sx, y, sw, 16, cfg.typing ? 0xFF1a2a3a : Theme.getFieldBg());
            String cfgT = cfg.newConfigName.isEmpty() && !cfg.typing ? "Config name..." : cfg.newConfigName + (cfg.typing ? "_" : "");
            c.drawText(textRenderer, cfgT, sx + 8, y + 4, cfg.newConfigName.isEmpty() && !cfg.typing ? GRAY : WHITE, false);
            y += 20;
            // Save button
            boolean saveHover = mx >= sx && mx <= sx + sw && my >= y && my <= y + 16;
            drawPill(c, sx, y, sw, 16, saveHover ? accent() : 0xFF1a2a3a);
            String saveTxt = "Save Config";
            c.drawText(textRenderer, saveTxt, sx + sw / 2 - textRenderer.getWidth(saveTxt) / 2, y + 4, saveHover ? 0xFF000000 : WHITE, false);
            y += 22;
            // Saved configs list
            c.drawText(textRenderer, "Saved Configs:", sx + 2, y, GRAY, false);
            y += 14;
            cfg.refreshConfigList();
            int maxShow = 5;
            int shown = 0;
            for (int i = configScrollOffset; i < cfg.savedConfigs.size() && shown < maxShow; i++) {
                String cfgName = cfg.savedConfigs.get(i);
                boolean hover = mx >= sx && mx <= sx + sw && my >= y && my <= y + 18;
                drawPill(c, sx, y, sw - 20, 18, hover ? 0xFF1a2a3a : Theme.getFieldBg());
                c.drawText(textRenderer, cfgName, sx + 8, y + 5, WHITE, false);
                // Delete X button
                boolean xHover = mx >= sx + sw - 16 && mx <= sx + sw && my >= y && my <= y + 18;
                drawSmoothRoundedRect(c, sx + sw - 16, y + 2, 14, 14, xHover ? 0xFFFF4444 : 0xFF2a2a2a, 4);
                c.drawText(textRenderer, "X", sx + sw - 12, y + 5, WHITE, false);
                y += 20;
                shown++;
            }
            if (cfg.savedConfigs.isEmpty()) {
                c.drawText(textRenderer, "No configs saved", sx + 8, y + 2, GRAY, false);
                y += 20;
            }
            if (cfg.savedConfigs.size() > maxShow) {
                c.drawText(textRenderer, "Scroll for more...", sx + 8, y, GRAY, false);
                y += 14;
            }
        } else if (settingsMod instanceof Custom) {
            y = opt(c, y, "Trail Enabled", Custom.trailEnabled, mx, my);
            y = opt(c, y, "Trail Fade", Custom.trailFade, mx, my);
            y = opt(c, y, "Trail Rainbow", Custom.trailRainbow, mx, my);
            y = lbl(c, y + 4, "Trail Length: " + Custom.trailLength); y = sld(c, y, Custom.trailLength, 5, 50, sx, sw);
            y = lbl(c, y + 4, "Trail Size: " + Custom.trailThickness); y = sld(c, y, Custom.trailThickness, 1, 5, sx, sw);
            y = lbl(c, y, "Trail Color (-1=accent):");
            y = lbl(c, y, "R: " + Custom.trailR); y = sld(c, y, Custom.trailR + 1, 0, 256, sx, sw);
            y = lbl(c, y, "G: " + Custom.trailG); y = sld(c, y, Custom.trailG + 1, 0, 256, sx, sw);
            y = lbl(c, y, "B: " + Custom.trailB); y = sld(c, y, Custom.trailB + 1, 0, 256, sx, sw);
            // JumpESP section
            c.drawText(textRenderer, "-- JumpESP --", sx + 2, y, accent(), false); y += 16;
            y = opt(c, y, "Jump ESP", Custom.jumpESP, mx, my);
            y = lbl(c, y + 4, "Ring Size: " + Custom.jumpSize); y = sld(c, y, Custom.jumpSize, 5, 30, sx, sw);
            y = lbl(c, y, "Jump Color:");
            y = lbl(c, y, "R: " + Custom.jumpR); y = sld(c, y, Custom.jumpR, 0, 255, sx, sw);
            y = lbl(c, y, "G: " + Custom.jumpG); y = sld(c, y, Custom.jumpG, 0, 255, sx, sw);
            y = lbl(c, y, "B: " + Custom.jumpB); y = sld(c, y, Custom.jumpB, 0, 255, sx, sw);
            // RoninHat section
            c.drawText(textRenderer, "-- Ronin Hat --", sx + 2, y, accent(), false); y += 16;
            y = opt(c, y, "Ronin Hat", Custom.roninHat, mx, my);
            y = lbl(c, y, "Hat Color:");
            y = lbl(c, y, "R: " + Custom.roninR); y = sld(c, y, Custom.roninR, 0, 255, sx, sw);
            y = lbl(c, y, "G: " + Custom.roninG); y = sld(c, y, Custom.roninG, 0, 255, sx, sw);
            y = lbl(c, y, "B: " + Custom.roninB); y = sld(c, y, Custom.roninB, 0, 255, sx, sw);
        } else if (settingsMod instanceof HandView) {
            y = lbl(c, y, "Scale:");
            y = lbl(c, y, "X: " + String.format("%.1f", HandView.scaleX)); y = sld(c, y, (int)(HandView.scaleX * 10), 1, 30, sx, sw);
            y = lbl(c, y + 4, "Y: " + String.format("%.1f", HandView.scaleY)); y = sld(c, y, (int)(HandView.scaleY * 10), 1, 30, sx, sw);
            y = lbl(c, y + 4, "Z: " + String.format("%.1f", HandView.scaleZ)); y = sld(c, y, (int)(HandView.scaleZ * 10), 1, 30, sx, sw);
            y = lbl(c, y, "Position:");
            y = lbl(c, y, "X: " + String.format("%.1f", HandView.posX)); y = sld(c, y, (int)(HandView.posX * 10) + 10, 0, 20, sx, sw);
            y = lbl(c, y + 4, "Y: " + String.format("%.1f", HandView.posY)); y = sld(c, y, (int)(HandView.posY * 10) + 10, 0, 20, sx, sw);
            y = lbl(c, y + 4, "Z: " + String.format("%.1f", HandView.posZ)); y = sld(c, y, (int)(HandView.posZ * 10) + 10, 0, 20, sx, sw);
            y = lbl(c, y + 4, "Swing: " + String.format("%.1f", HandView.swingSpeed)); y = sld(c, y, (int)(HandView.swingSpeed * 10), 1, 30, sx, sw);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof SoundESP) {
            y = opt(c, y, "Footsteps", SoundESP.showFootsteps, mx, my);
            y = opt(c, y, "Explosions", SoundESP.showExplosions, mx, my);
            y = opt(c, y, "Chests", SoundESP.showChests, mx, my);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof KillEffects) {
            y = lbl(c, y + 6, "Effect:");
            for (int i = 0; i < 3; i++) {
                int bx = setX + 8 + i * 62;
                boolean s = KillEffects.effectType == i;
                boolean h = mx >= bx && mx <= bx + 58 && my >= y && my <= y + 16;
                drawPill(c, bx, y, 58, 16, s ? accent() : (h ? 0xFF1a2a3a : 0xFF151d28));
                c.drawText(textRenderer, KillEffects.EFFECT_NAMES[i], bx + 29 - textRenderer.getWidth(KillEffects.EFFECT_NAMES[i]) / 2, y + 4, s ? 0xFF000000 : WHITE, false);
            }
            y += 24;
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof PlayerTrails e) {
            y = opt(c, y, "Fade", PlayerTrails.trailFade, mx, my);
            y = lbl(c, y + 4, "Trail Length: " + PlayerTrails.trailLength); y = sld(c, y, PlayerTrails.trailLength, 3, 30, sx, sw);
            y = lbl(c, y + 4, "Alpha: " + e.alpha); y = sld(c, y, e.alpha, 0, 255, sx, sw);
            y = lbl(c, y, "Trail Color:");
            y = lbl(c, y, "R: " + PlayerTrails.trailR); y = sld(c, y, PlayerTrails.trailR, 0, 255, sx, sw);
            y = lbl(c, y, "G: " + PlayerTrails.trailG); y = sld(c, y, PlayerTrails.trailG, 0, 255, sx, sw);
            y = lbl(c, y, "B: " + PlayerTrails.trailB); y = sld(c, y, PlayerTrails.trailB, 0, 255, sx, sw);
            y = keybind(c, y + 4, e, mx, my);
        } else if (settingsMod instanceof AutoArmor e) {
            y = lbl(c, y, "Equip Delay: " + e.equipDelay + "t"); y = sld(c, y, e.equipDelay, 0, 10, sx, sw);
            y = keybind(c, y + 6, e, mx, my);
        } else if (settingsMod instanceof TargetHUD) {
            y = opt(c, y, "Show Armor", TargetHUD.showArmor, mx, my);
            y = opt(c, y, "Show Held Item", TargetHUD.showHeldItem, mx, my);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof Waypoints wp) {
            // Add current pos button
            boolean addHover = mx >= sx && mx <= sx + sw && my >= y && my <= y + 16;
            drawPill(c, sx, y, sw, 16, addHover ? accent() : 0xFF1a2a3a);
            c.drawText(textRenderer, "Add Current Position", sx + 8, y + 4, addHover ? 0xFF000000 : WHITE, false);
            y += 20;
            c.drawText(textRenderer, "Waypoints:", sx + 2, y, GRAY, false);
            y += 14;
            int maxShow = 5;
            int shown = 0;
            for (int i = 0; i < Waypoints.waypoints.size() && shown < maxShow; i++) {
                Waypoints.Waypoint w = Waypoints.waypoints.get(i);
                boolean hover = mx >= sx && mx <= sx + sw && my >= y && my <= y + 18;
                drawPill(c, sx, y, sw - 20, 18, hover ? 0xFF1a2a3a : Theme.getFieldBg());
                c.drawText(textRenderer, w.name, sx + 8, y + 5, 0xFF000000 | (w.r << 16) | (w.g << 8) | w.b, false);
                boolean xHover = mx >= sx + sw - 16 && mx <= sx + sw && my >= y && my <= y + 18;
                drawSmoothRoundedRect(c, sx + sw - 16, y + 2, 14, 14, xHover ? 0xFFFF4444 : 0xFF2a2a2a, 4);
                c.drawText(textRenderer, "X", sx + sw - 12, y + 5, WHITE, false);
                y += 20; shown++;
            }
            if (Waypoints.waypoints.isEmpty()) {
                c.drawText(textRenderer, "No waypoints", sx + 8, y + 2, GRAY, false); y += 20;
            }
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof Freecam) {
            y = lbl(c, y, "Speed: " + String.format("%.1f", Freecam.speed)); y = sld(c, y, (int)(Freecam.speed * 10), 5, 100, sx, sw);
            y = keybind(c, y + 6, settingsMod, mx, my);
        } else if (settingsMod instanceof AutoTotem e) {
            y = lbl(c, y, "Speed: " + e.speed); y = sld(c, y, e.speed, 1, 10, sx, sw);
            y = keybind(c, y + 6, e, mx, my);
        } else if (settingsMod instanceof CrystalOptimizer e) {
            y = lbl(c, y, "Activate Key: " + e.getActivateKeyName());
            drawPill(c, sx, y, sw, 16, e.waitingForKey ? 0xFF2a3a4a : 0xFF151d28);
            c.drawText(textRenderer, e.waitingForKey ? "Press any key/mouse..." : "Click to bind", sx + 8, y + 4, WHITE, false);
            y += 20;
            y = opt(c, y, "Auto Break", e.autoBreak, mx, my);
            y = opt(c, y, "Auto Place", e.autoPlace, mx, my);
            y = opt(c, y, "Anti Suicide", e.antiSuicide, mx, my);
            y = lbl(c, y + 4, "Place Delay: " + e.placeDelay + "t"); y = sld(c, y, e.placeDelay, 0, 10, sx, sw);
            y = lbl(c, y + 4, "Break Delay: " + e.breakDelay + "t"); y = sld(c, y, e.breakDelay, 0, 10, sx, sw);
            y = lbl(c, y + 4, "Place Range: " + String.format("%.1f", e.placeRange)); y = sld(c, y, (int)(e.placeRange * 10), 10, 60, sx, sw);
            y = lbl(c, y + 4, "Break Range: " + String.format("%.1f", e.breakRange)); y = sld(c, y, (int)(e.breakRange * 10), 10, 60, sx, sw);
            y = lbl(c, y + 4, "Min Health: " + String.format("%.1f", e.minHealth)); y = sld(c, y, (int)(e.minHealth * 10), 0, 200, sx, sw);
            y = keybind(c, y + 4, e, mx, my);
        } else if (settingsMod instanceof KeyPearl e) {
            y = lbl(c, y, "Pearl Key: " + e.getKeyName());
            drawPill(c, sx, y, sw, 16, e.waitingForKey ? 0xFF2a3a4a : 0xFF151d28);
            c.drawText(textRenderer, e.waitingForKey ? "Press any key/mouse..." : "Click to bind", sx + 8, y + 4, WHITE, false);
            y += 20;
            y = lbl(c, y, "Delay: " + e.switchBackDelay); y = sld(c, y, e.switchBackDelay, 0, 10, sx, sw);
            y = keybind(c, y + 6, e, mx, my);
        } else if (settingsMod instanceof KrystalPlus) {
            y = lbl(c, y, "GUI Color");
            y = lbl(c, y, "R: " + GuiModule.guiColorR); y = sld(c, y, GuiModule.guiColorR, 0, 255, sx, sw);
            y = lbl(c, y, "G: " + GuiModule.guiColorG); y = sld(c, y, GuiModule.guiColorG, 0, 255, sx, sw);
            y = lbl(c, y, "B: " + GuiModule.guiColorB); y = sld(c, y, GuiModule.guiColorB, 0, 255, sx, sw);
        } else if (settingsMod instanceof HitboxExpander) {
            y = opt(c, y, "Show Hitbox", HitboxExpander.showHitbox, mx, my);
            y = lbl(c, y + 4, "Size: " + String.format("%.1f", HitboxExpander.expandSize) + "x"); y = sld(c, y, (int)(HitboxExpander.expandSize * 10), 10, 50, sx, sw);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof FakePlayer) {
            y = opt(c, y, "Show Hitbox", FakePlayer.showHitbox, mx, my);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof MusicPlayer) {
            y = opt(c, y, "Spotify Mode", MusicPlayer.spotifyMode, mx, my);
            if (MusicPlayer.spotifyMode) {
                // Spotify mode settings
                y = lbl(c, y + 4, "Poll Interval: " + MusicPlayer.checkInterval + "s"); y = sld(c, y, MusicPlayer.checkInterval, 1, 10, sx, sw);
                // Volume
                y = lbl(c, y + 4, "Volume: " + MusicPlayer.volume + "%"); y = sld(c, y, MusicPlayer.volume, 0, 100, sx, sw);
                if (MusicPlayer.hasSpotifySong()) {
                    y = lbl(c, y + 4, "\u266B " + MusicPlayer.currentSong);
                    y = lbl(c, y, "by " + MusicPlayer.currentArtist);
                } else {
                    y = lbl(c, y + 4, "No song detected");
                }
                // Playback controls
                y += 6;
                String[] btns = {"\u23EE", "\u23EF", "\u23ED"}; // ⏮ ⏯ ⏭
                for (int i = 0; i < 3; i++) {
                    int bx = setX + 8 + i * 62;
                    boolean h = mx >= bx && mx <= bx + 58 && my >= y && my <= y + 18;
                    int bg = h ? (Theme.isGlass() ? 0x50304060 : 0xFF1a2a3a) : (Theme.isGlass() ? 0x30202838 : 0xFF151d28);
                    drawPill(c, bx, y, 58, 18, bg);
                    c.drawText(textRenderer, btns[i], bx + 29 - textRenderer.getWidth(btns[i]) / 2, y + 5, h ? accent() : WHITE, false);
                }
                y += 26;
            } else {
                // Noteblock mode
                y = lbl(c, y + 6, "Track:");
                String[] tracks = MusicPlayer.TRACK_NAMES;
                for (int i = 0; i < tracks.length; i++) {
                    int bx = setX + 8 + i * 62;
                    boolean s = MusicPlayer.currentTrack == i;
                    boolean h = mx >= bx && mx <= bx + 58 && my >= y && my <= y + 16;
                    int bg;
                    if (s) { int ac = accent(); bg = Theme.isGlass() ? ((0xA0 << 24) | (ac & 0x00FFFFFF)) : ac; }
                    else { bg = h ? (Theme.isGlass() ? 0x40304060 : 0xFF1a2a3a) : (Theme.isGlass() ? 0x30202838 : 0xFF151d28); }
                    drawPill(c, bx, y, 58, 16, bg);
                    c.drawText(textRenderer, tracks[i].substring(0, Math.min(7, tracks[i].length())), bx + 4, y + 4, s ? (Theme.isGlass() ? 0xFFFFFFFF : 0xFF000000) : WHITE, false);
                }
                y += 24;
                y = lbl(c, y + 4, "BPM: " + MusicPlayer.bpm); y = sld(c, y, MusicPlayer.bpm, 60, 240, sx, sw);
            }
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof RadarHUD) {
            y = opt(c, y, "Show Mobs", RadarHUD.showMobs, mx, my);
            y = lbl(c, y + 4, "Size: " + RadarHUD.radarSize); y = sld(c, y, RadarHUD.radarSize, 40, 200, sx, sw);
            y = lbl(c, y + 4, "Range: " + RadarHUD.radarRange); y = sld(c, y, RadarHUD.radarRange, 10, 200, sx, sw);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof BlockHighlight) {
            y = opt(c, y, "Rainbow", BlockHighlight.rainbow, mx, my);
            y = lbl(c, y, "Color:");
            y = lbl(c, y, "R: " + BlockHighlight.hlR); y = sld(c, y, BlockHighlight.hlR, 0, 255, sx, sw);
            y = lbl(c, y, "G: " + BlockHighlight.hlG); y = sld(c, y, BlockHighlight.hlG, 0, 255, sx, sw);
            y = lbl(c, y, "B: " + BlockHighlight.hlB); y = sld(c, y, BlockHighlight.hlB, 0, 255, sx, sw);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof LootBeam) {
            y = opt(c, y, "Rare Items Only", LootBeam.rareOnly, mx, my);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof TNTTimer) {
            y = opt(c, y, "Show End Crystals", TNTTimer.showCrystals, mx, my);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof NameTags) {
            y = opt(c, y, "Show Health", NameTags.showHealth, mx, my);
            y = opt(c, y, "Show Armor", NameTags.showArmor, mx, my);
            y = opt(c, y, "Show Distance", NameTags.showDistance, mx, my);
            y = opt(c, y, "Show Totem Pops", NameTags.showPops, mx, my);
            y = opt(c, y, "Item Tags (Sneak)", NameTags.showItems, mx, my);
            y = lbl(c, y + 4, "Scale: " + String.format("%.1f", NameTags.nameScale) + "x"); y = sld(c, y, (int)(NameTags.nameScale * 10), 10, 50, sx, sw);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof DeathCoords) {
            y = opt(c, y, "Auto Waypoint", DeathCoords.autoWaypoint, mx, my);
            y = opt(c, y, "Chat Message", DeathCoords.chatMessage, mx, my);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof AimLock al) {
            y = opt(c, y, "Hold Mode", AimLock.holdMode, mx, my);
            y = opt(c, y, "Players Only", AimLock.targetPlayers, mx, my);
            y = opt(c, y, "Visible Only", AimLock.visibleOnly, mx, my);
            y = lbl(c, y + 4, "Smoothness: " + AimLock.smoothness); y = sld(c, y, AimLock.smoothness, 1, 10, sx, sw);
            y = lbl(c, y + 4, "Range: " + String.format("%.1f", AimLock.range)); y = sld(c, y, (int)(AimLock.range * 2), 2, 20, sx, sw);
            y = lbl(c, y + 4, "Aim Key: " + al.getAimKeyName());
            boolean akH = mx >= sx && mx <= sx + sw && my >= y && my <= y + 16;
            drawPill(c, sx, y, sw, 16, al.waitingForAimKey ? accent() : (akH ? 0xFF1a2a3a : Theme.getFieldBg()));
            String akT = al.waitingForAimKey ? "Press key..." : "Set Aim Key";
            c.drawText(textRenderer, akT, sx + sw / 2 - textRenderer.getWidth(akT) / 2, y + 4, al.waitingForAimKey ? 0xFF000000 : WHITE, false);
            y += 20;
            y = keybind(c, y, settingsMod, mx, my);
        } else if (settingsMod instanceof DoubleAnchor) {
            y = opt(c, y, "Auto Mode", DoubleAnchor.autoMode, mx, my);
            y = lbl(c, y + 4, "Range: " + String.format("%.1f", DoubleAnchor.placeRange)); y = sld(c, y, (int)(DoubleAnchor.placeRange * 2), 2, 20, sx, sw);
            y = lbl(c, y + 4, "Delay: " + DoubleAnchor.delay + "t"); y = sld(c, y, DoubleAnchor.delay, 0, 10, sx, sw);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else if (settingsMod instanceof FPSBooster) {
            y = opt(c, y, "Reduce Particles", FPSBooster.reduceParticles, mx, my);
            y = opt(c, y, "Disable Smooth Light", FPSBooster.disableAnimations, mx, my);
            y = opt(c, y, "Limit Entities", FPSBooster.limitEntities, mx, my);
            y = opt(c, y, "Reduce Render Dist", FPSBooster.fastChunkLoading, mx, my);
            y = opt(c, y, "Disable Clouds", FPSBooster.reduceClouds, mx, my);
            y = keybind(c, y + 4, settingsMod, mx, my);
        } else {
            // Default: just show keybind for any module
            y = keybind(c, y, settingsMod, mx, my);
        }
    }

    private int lbl(DrawContext c, int y, String t) { c.drawText(textRenderer, t, setX + 10, y, GRAY, false); return y + 12; }

    private int opt(DrawContext c, int y, String l, boolean v, int mx, int my) {
        boolean h = mx >= setX + 6 && mx <= setX + 194 && my >= y && my <= y + 14;
        if (h) drawSmoothRoundedRect(c, setX + 6, y, 188, 14, Theme.isGlass() ? 0x25FFFFFF : 0x30ffffff, 7);
        c.drawText(textRenderer, l, setX + 12, y + 3, WHITE, false);
        int cx = setX + 176;
        int cy = y + 3;
        if (v) {
            int ac = accent();
            drawSmoothRoundedRect(c, cx, cy, 10, 10, Theme.isGlass() ? ((0xB0 << 24) | (ac & 0x00FFFFFF)) : ac, 5);
        } else {
            drawSmoothRoundedRect(c, cx, cy, 10, 10, Theme.isGlass() ? 0x402a3a4a : 0xFF2a3a4a, 5);
        }
        return y + 16;
    }

    private int sld(DrawContext c, int y, int v, int mn, int mxv, int sx, int sw) {
        // Background track
        drawPill(c, sx, y, sw, 10, Theme.isGlass() ? 0x40151d28 : 0xFF151d28);
        int fw = (int)(((v - mn) / (float)(mxv - mn)) * sw);
        if (fw > 0) {
            int ac = accent();
            int fillCol = Theme.isGlass() ? ((0xA0 << 24) | (ac & 0x00FFFFFF)) : ac;
            drawPill(c, sx, y, Math.max(fw, 10), 10, fillCol);
            c.fill(sx + 2, y + 1, sx + Math.max(fw, 10) - 2, y + 3, 0x20FFFFFF);
        }
        int knobX = sx + fw - 6;
        if (knobX < sx) knobX = sx;
        if (knobX > sx + sw - 12) knobX = sx + sw - 12;
        drawSmoothRoundedRect(c, knobX + 1, y, 12, 12, 0x40000000, 6);
        drawSmoothRoundedRect(c, knobX, y - 1, 12, 12, 0xFFffffff, 6);
        drawSmoothRoundedRect(c, knobX + 2, y, 8, 6, 0x30FFFFFF, 4);
        return y + 16;
    }

    private int mode(DrawContext c, int y, int mx, int my) {
        c.drawText(textRenderer, "Mode:", setX + 10, y, GRAY, false);
        y += 14;
        String[] m = {"Box", "Shader"};
        for (int i = 0; i < 2; i++) {
            int bx = setX + 8 + i * 94;
            boolean s = settingsMod.renderMode == i;
            boolean h = mx >= bx && mx <= bx + 90 && my >= y && my <= y + 16;
            int bg;
            if (s) {
                int ac = accent();
                bg = Theme.isGlass() ? ((0xA0 << 24) | (ac & 0x00FFFFFF)) : ac;
            } else {
                bg = h ? (Theme.isGlass() ? 0x40304060 : 0xFF1a2a3a) : (Theme.isGlass() ? 0x30202838 : 0xFF151d28);
            }
            drawPill(c, bx, y, 90, 16, bg);
            c.drawText(textRenderer, m[i], bx + 45 - textRenderer.getWidth(m[i]) / 2, y + 4, s ? (Theme.isGlass() ? 0xFFFFFFFF : 0xFF000000) : WHITE, false);
        }
        return y + 22;
    }

    private int notif(DrawContext c, int y, int mx, int my) {
        c.drawText(textRenderer, "Notify:", setX + 10, y, GRAY, false);
        y += 14;
        String[] n = {"Off", "Chat", "Bot"};
        for (int i = 0; i < 3; i++) {
            int bx = setX + 8 + i * 62;
            boolean s = settingsMod.notifyMode == (i == 2 ? 3 : i);
            boolean h = mx >= bx && mx <= bx + 58 && my >= y && my <= y + 16;
            int bg;
            if (s) { int ac = accent(); bg = Theme.isGlass() ? ((0xA0 << 24) | (ac & 0x00FFFFFF)) : ac; }
            else { bg = h ? (Theme.isGlass() ? 0x40304060 : 0xFF1a2a3a) : (Theme.isGlass() ? 0x30202838 : 0xFF151d28); }
            drawPill(c, bx, y, 58, 16, bg);
            c.drawText(textRenderer, n[i], bx + 29 - textRenderer.getWidth(n[i]) / 2, y + 4, s ? (Theme.isGlass() ? 0xFFFFFFFF : 0xFF000000) : WHITE, false);
        }
        return y + 22;
    }

    private int keybind(DrawContext c, int y, Module m, int mx, int my) {
        c.drawText(textRenderer, "Keybind: " + m.getKeyName(), setX + 10, y, GRAY, false);
        y += 14;
        boolean h = mx >= setX + 8 && mx <= setX + 192 && my >= y && my <= y + 16;
        drawPill(c, setX + 8, y, 184, 16, m.waitingForKeybind ? accentWithAlpha(0x40) : (h ? 0xFF1a2a3a : 0xFF151d28));
        c.drawText(textRenderer, m.waitingForKeybind ? "Press key/mouse..." : "Click to bind", setX + 16, y + 4, WHITE, false);
        return y + 22;
    }

    private int clr(DrawContext c, int y, Module e, int sx, int sw) {
        y = lbl(c, y, "R: " + e.getColor().getRed()); y = sld(c, y, e.getColor().getRed(), 0, 255, sx, sw);
        y = lbl(c, y, "G: " + e.getColor().getGreen()); y = sld(c, y, e.getColor().getGreen(), 0, 255, sx, sw);
        y = lbl(c, y, "B: " + e.getColor().getBlue()); y = sld(c, y, e.getColor().getBlue(), 0, 255, sx, sw);
        return y;
    }

    private int presets(DrawContext c, int y, int mx, int my) {
        String[] p = {"Dark", "Light", "Sea", "Pink"};
        for (int i = 0; i < 4; i++) {
            int bx = setX + 8 + (i % 2) * 94;
            int by = y + (i / 2) * 20;
            boolean s = Theme.currentPreset == i;
            boolean h = mx >= bx && mx <= bx + 90 && my >= by && my <= by + 16;
            int bg;
            if (s) {
                int ac = accent();
                int ar = (ac >> 16) & 0xFF, ag = (ac >> 8) & 0xFF, ab = ac & 0xFF;
                bg = Theme.isGlass() ? ((0xA0 << 24) | (ar << 16) | (ag << 8) | ab) : ac;
            } else {
                bg = h ? (Theme.isGlass() ? 0x40304060 : 0xFF1a2a3a) : Theme.getFieldBg();
            }
            drawPill(c, bx, by, 90, 16, bg);
            if (Theme.isGlass() && s) c.fill(bx + 4, by + 1, bx + 86, by + 2, 0x30FFFFFF);
            c.drawText(textRenderer, p[i], bx + 45 - textRenderer.getWidth(p[i]) / 2, by + 4, s ? (Theme.isGlass() ? 0xFFFFFFFF : 0xFF000000) : WHITE, false);
        }
        return y + 44;
    }

    private int themeMode(DrawContext c, int y, int mx, int my) {
        for (int i = 0; i < 2; i++) {
            int bx = setX + 8 + i * 94;
            boolean s = Theme.themeMode == i;
            boolean h = mx >= bx && mx <= bx + 90 && my >= y && my <= y + 16;
            int bg;
            if (s) {
                int ac = accent();
                int ar = (ac >> 16) & 0xFF, ag = (ac >> 8) & 0xFF, ab = ac & 0xFF;
                bg = Theme.isGlass() ? ((0xA0 << 24) | (ar << 16) | (ag << 8) | ab) : ac;
            } else {
                bg = h ? (Theme.isGlass() ? 0x40304060 : 0xFF1a2a3a) : Theme.getFieldBg();
            }
            drawPill(c, bx, y, 90, 16, bg);
            if (Theme.isGlass() && s) {
                c.fill(bx + 4, y + 1, bx + 86, y + 2, 0x30FFFFFF);
            }
            c.drawText(textRenderer, Theme.MODE_NAMES[i], bx + 45 - textRenderer.getWidth(Theme.MODE_NAMES[i]) / 2, y + 4, s ? (Theme.isGlass() ? 0xFFFFFFFF : 0xFF000000) : WHITE, false);
        }
        return y + 24;
    }

    private int blockList(DrawContext c, int y, int mx, int my, int sx, int sw) {
        BlockESP e = (BlockESP) settingsMod;
        List<String> blocks = e.getFilteredBlocks(blockSearch);
        int maxShow = 6;
        int shown = 0;
        for (int i = blockScrollOffset; i < blocks.size() && shown < maxShow; i++) {
            String block = blocks.get(i);
            boolean enabled = e.isBlockEnabled(block);
            boolean h = mx >= sx && mx <= sx + sw && my >= y && my <= y + 14;
            if (h) drawSmoothRoundedRect(c, sx, y, sw, 14, 0x30ffffff, 7);
            c.drawText(textRenderer, block, sx + 8, y + 3, WHITE, false);
            int cx = sx + sw - 14;
            if (enabled) {
                drawSmoothRoundedRect(c, cx, y + 2, 10, 10, accent(), 5);
            } else {
                drawSmoothRoundedRect(c, cx, y + 2, 10, 10, 0xFF2a3a4a, 5);
            }
            y += 16;
            shown++;
        }
        if (blocks.size() > maxShow) {
            c.drawText(textRenderer, "Scroll for more...", sx + 8, y, GRAY, false);
            y += 14;
        }
        return y;
    }

    // ── Mouse/key handling ──

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (settingsMod != null && settingsMod.waitingForKeybind) {
            settingsMod.keybind = GLFW.GLFW_MOUSE_BUTTON_1 + btn;
            settingsMod.waitingForKeybind = false;
            save();
            return true;
        }
        if (settingsMod instanceof KeyPearl e && e.waitingForKey) {
            e.keyCode = GLFW.GLFW_MOUSE_BUTTON_1 + btn;
            e.waitingForKey = false;
            save();
            return true;
        }
        if (settingsMod instanceof CrystalOptimizer e && e.waitingForKey) {
            e.activateKey = GLFW.GLFW_MOUSE_BUTTON_1 + btn;
            e.waitingForKey = false;
            save();
            return true;
        }

        int sx = startX + 5 * (COL_W + COL_S);
        int sby = startY + HDR_H + 4;
        if (mx >= sx + 4 && mx <= sx + COL_W - 4 && my >= sby && my <= sby + 16) {
            searchFocus = true;
            blockSearchFocus = false;
            return true;
        } else {
            searchFocus = false;
        }

        if (settingsMod != null) {
            if (mx >= setX && mx <= setX + 200 && my >= setY && my <= setY + 24) {
                dragging = true;
                dragOX = (int) mx - setX;
                dragOY = (int) my - setY;
                return true;
            }
            if (handlePanelClick(mx, my, btn)) return true;
            if (mx < setX || mx > setX + 200 || my < setY || my > setY + calcPanelH()) {
                settingsMod = null;
                blockSearchFocus = false;
                panelAnim = 0f;
                return true;
            }
        }

        int x = startX;
        for (Category cat : new Category[]{Category.COMBAT, Category.MISC, Category.DONUT, Category.RENDER, Category.CLIENT}) {
            List<Module> mods = KrystalClient.INSTANCE.getModuleManager().getModulesByCategory(cat);
            int modY = startY + HDR_H + 4;
            for (Module m : mods) {
                if (mx >= x + 4 && mx <= x + COL_W - 4 && my >= modY && my <= modY + MOD_H) {
                    if (btn == 1) {
                        settingsMod = m;
                        setX = x + 4;
                        setY = modY + MOD_H + 4;
                        panelAnim = 0f;
                        panelOpenTime = System.currentTimeMillis();
                        if (setY + calcPanelH() > height) setY = modY - calcPanelH() - 4;
                        return true;
                    }
                    if (btn == 0) {
                        m.toggle();
                        ConfigManager.save();
                        return true;
                    }
                }
                modY += MOD_H + MOD_S;
            }
            x += COL_W + COL_S;
        }

        List<Module> res = KrystalClient.INSTANCE.getModuleManager().searchModules(search);
        int modY = startY + HDR_H + 24;
        for (Module m : res) {
            if (mx >= x + 4 && mx <= x + COL_W - 4 && my >= modY && my <= modY + MOD_H) {
                if (btn == 1) {
                    settingsMod = m;
                    setX = x + 4;
                    setY = modY + MOD_H + 4;
                    panelAnim = 0f;
                    panelOpenTime = System.currentTimeMillis();
                    return true;
                }
                if (btn == 0) {
                    m.toggle();
                    ConfigManager.save();
                    return true;
                }
            }
            modY += MOD_H + MOD_S;
        }

        return super.mouseClicked(mx, my, btn);
    }

    private boolean handlePanelClick(double mx, double my, int btn) {
        int y = setY + 30;
        int sx = setX + 8;
        int sw = 184;

        if (settingsMod instanceof StorageESP e) {
            if (isO(mx, my, y)) { e.showChests = !e.showChests; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showEnderChests = !e.showEnderChests; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showShulkers = !e.showShulkers; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showBarrels = !e.showBarrels; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showHoppers = !e.showHoppers; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showTracers = !e.showTracers; save(); return true; } y += 20;
            if (isM(mx, my, y)) return true; y += 38;
            if (isS(mx, my, y)) { e.alpha = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 20;
            if (isS(mx, my, y)) { uR(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uG(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uB(e, mx, sx, sw); sliding = true; return true; } y += 20;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof PlayerESP e) {
            if (isO(mx, my, y)) { e.showBox = !e.showBox; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showTracers = !e.showTracers; save(); return true; } y += 20;
            if (isM(mx, my, y)) return true; y += 38;
            if (isS(mx, my, y)) { e.alpha = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 20;
            if (isS(mx, my, y)) { uR(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uG(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uB(e, mx, sx, sw); sliding = true; return true; } y += 20;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof SuspiciousESP e) {
            if (isO(mx, my, y)) { e.showWanderingTrader = !e.showWanderingTrader; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showLlamas = !e.showLlamas; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showTracers = !e.showTracers; save(); return true; } y += 20;
            if (isN(mx, my, y)) return true; y += 38;
            if (isM(mx, my, y)) return true; y += 38;
            if (isS(mx, my, y)) { e.alpha = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 20;
            if (isS(mx, my, y)) { uR(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uG(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uB(e, mx, sx, sw); sliding = true; return true; } y += 20;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof BeehiveESP e) {
            if (isO(mx, my, y)) { e.showTracers = !e.showTracers; save(); return true; } y += 20;
            if (isM(mx, my, y)) return true; y += 38;
            if (isS(mx, my, y)) { e.alpha = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 20;
            if (isS(mx, my, y)) { uR(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uG(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uB(e, mx, sx, sw); sliding = true; return true; } y += 20;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof AmethystESP e) {
            if (isO(mx, my, y)) { e.showClusters = !e.showClusters; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showBuddingAmethyst = !e.showBuddingAmethyst; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showTracers = !e.showTracers; save(); return true; } y += 20;
            if (isN(mx, my, y)) return true; y += 38;
            if (isM(mx, my, y)) return true; y += 38;
            if (isS(mx, my, y)) { e.alpha = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 20;
            if (isS(mx, my, y)) { uR(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uG(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uB(e, mx, sx, sw); sliding = true; return true; } y += 20;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof BlockESP e) {
            if (isO(mx, my, y)) { e.showTracers = !e.showTracers; save(); return true; } y += 20;
            if (isN(mx, my, y)) return true; y += 38;
            if (isM(mx, my, y)) return true; y += 38;
            if (isS(mx, my, y)) { e.alpha = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 32;
            if (mx >= sx && mx <= sx + sw && my >= y && my <= y + 16) {
                blockSearchFocus = true;
                return true;
            } else {
                blockSearchFocus = false;
            }
            y += 20;
            List<String> blocks = e.getFilteredBlocks(blockSearch);
            int maxShow = 6;
            int shown = 0;
            for (int i = blockScrollOffset; i < blocks.size() && shown < maxShow; i++) {
                if (mx >= sx && mx <= sx + sw && my >= y && my <= y + 14) {
                    String block = blocks.get(i);
                    e.toggleBlock(block);
                    save();
                    return true;
                }
                y += 16;
                shown++;
            }
            if (blocks.size() > maxShow) y += 14;
            if (isS(mx, my, y + 4)) { uR(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y + 4)) { uG(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y + 4)) { uB(e, mx, sx, sw); sliding = true; return true; } y += 20;
            if (isKB(mx, my, y + 4)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof ChunkBot e) {
            if (isO(mx, my, y)) { e.showTracers = !e.showTracers; save(); return true; } y += 32;
            if (isS(mx, my, y)) { e.scanSpeed = sv(mx, sx, sw, 1, 10); sliding = true; save(); return true; } y += 20;
            if (isN(mx, my, y)) return true; y += 38;
            if (isM(mx, my, y)) return true; y += 38;
            if (isS(mx, my, y)) { e.alpha = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 20;
            if (isS(mx, my, y)) { uR(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uG(e, mx, sx, sw); sliding = true; return true; } y += 28;
            if (isS(mx, my, y)) { uB(e, mx, sx, sw); sliding = true; return true; } y += 20;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof HUD e) {
            if (isO(mx, my, y)) { e.showCoordinates = !e.showCoordinates; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showDirection = !e.showDirection; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showFPS = !e.showFPS; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.showModules = !e.showModules; save(); return true; } y += 34;
            if (isS(mx, my, y)) { e.hudColor = new Color(sv(mx, sx, sw, 0, 255), e.hudColor.getGreen(), e.hudColor.getBlue()); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { e.hudColor = new Color(e.hudColor.getRed(), sv(mx, sx, sw, 0, 255), e.hudColor.getBlue()); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { e.hudColor = new Color(e.hudColor.getRed(), e.hudColor.getGreen(), sv(mx, sx, sw, 0, 255)); sliding = true; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof Theme) {
            if (isO(mx, my, y)) { Theme.rainbow = !Theme.rainbow; save(); return true; } y += 16;
            if (isO(mx, my, y)) { Theme.rainbowBreathing = !Theme.rainbowBreathing; save(); return true; } y += 16;
            y += 18; // "Speed:" label gap
            if (isS(mx, my, y)) { Theme.rainbowSpeed = sv(mx, sx, sw, 1, 10); sliding = true; save(); return true; } y += 16;
            y += 18; // "Presets:" label gap
            if (isP(mx, my, y)) return true; y += 44;
            y += 18; // "Style:" label gap
            // Theme mode selector
            if (my >= y - 2 && my <= y + 18) {
                if (mx >= setX + 8 && mx <= setX + 98) { Theme.themeMode = 0; save(); return true; }
                if (mx >= setX + 102 && mx <= setX + 192) { Theme.themeMode = 1; save(); return true; }
            }
        } else if (settingsMod instanceof PVPTweaks) {
            if (isO(mx, my, y)) { PVPTweaks.noParticles = !PVPTweaks.noParticles; save(); return true; } y += 16;
            if (isO(mx, my, y)) { PVPTweaks.noCameraShake = !PVPTweaks.noCameraShake; save(); return true; } y += 16;
            if (isO(mx, my, y)) { PVPTweaks.noFireOverlay = !PVPTweaks.noFireOverlay; save(); return true; } y += 16;
            if (isO(mx, my, y)) { PVPTweaks.lowFire = !PVPTweaks.lowFire; save(); return true; } y += 16;
            if (isO(mx, my, y)) { PVPTweaks.noBobbing = !PVPTweaks.noBobbing; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof Configs cfg) {
            // Name field
            if (mx >= sx && mx <= sx + sw && my >= y && my <= y + 16) {
                cfg.typing = true; return true;
            } else { cfg.typing = false; }
            y += 20;
            // Save button
            if (mx >= sx && mx <= sx + sw && my >= y && my <= y + 16) {
                if (!cfg.newConfigName.trim().isEmpty()) {
                    cfg.saveConfig(cfg.newConfigName);
                    cfg.newConfigName = "";
                }
                return true;
            }
            y += 36;
            // Config list clicks
            int maxShow = 5;
            int shown = 0;
            for (int i = configScrollOffset; i < cfg.savedConfigs.size() && shown < maxShow; i++) {
                String cfgName = cfg.savedConfigs.get(i);
                // Delete X
                if (mx >= sx + sw - 16 && mx <= sx + sw && my >= y && my <= y + 18) {
                    cfg.deleteConfig(cfgName);
                    return true;
                }
                // Load config
                if (mx >= sx && mx <= sx + sw - 20 && my >= y && my <= y + 18) {
                    cfg.loadConfig(cfgName);
                    return true;
                }
                y += 20;
                shown++;
            }
        } else if (settingsMod instanceof Custom) {
            if (isO(mx, my, y)) { Custom.trailEnabled = !Custom.trailEnabled; save(); return true; } y += 16;
            if (isO(mx, my, y)) { Custom.trailFade = !Custom.trailFade; save(); return true; } y += 16;
            if (isO(mx, my, y)) { Custom.trailRainbow = !Custom.trailRainbow; save(); return true; } y += 20;
            if (isS(mx, my, y)) { Custom.trailLength = sv(mx, sx, sw, 5, 50); sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { Custom.trailThickness = sv(mx, sx, sw, 1, 5); sliding = true; save(); return true; } y += 44;
            if (isS(mx, my, y)) { Custom.trailR = sv(mx, sx, sw, 0, 256) - 1; sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { Custom.trailG = sv(mx, sx, sw, 0, 256) - 1; sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { Custom.trailB = sv(mx, sx, sw, 0, 256) - 1; sliding = true; save(); return true; } y += 16;
            // JumpESP
            y += 16; // section header
            if (isO(mx, my, y)) { Custom.jumpESP = !Custom.jumpESP; save(); return true; } y += 20;
            if (isS(mx, my, y)) { Custom.jumpSize = sv(mx, sx, sw, 5, 30); sliding = true; save(); return true; } y += 24;
            if (isS(mx, my, y)) { Custom.jumpR = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { Custom.jumpG = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { Custom.jumpB = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 16;
            // RoninHat
            y += 16; // section header
            if (isO(mx, my, y)) { Custom.roninHat = !Custom.roninHat; save(); return true; } y += 24;
            if (isS(mx, my, y)) { Custom.roninR = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { Custom.roninG = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { Custom.roninB = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; }
        } else if (settingsMod instanceof HandView) {
            y += 24; // Scale label + X label
            if (isS(mx, my, y)) { HandView.scaleX = sv(mx, sx, sw, 1, 30) / 10f; sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { HandView.scaleY = sv(mx, sx, sw, 1, 30) / 10f; sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { HandView.scaleZ = sv(mx, sx, sw, 1, 30) / 10f; sliding = true; save(); return true; } y += 24;
            if (isS(mx, my, y)) { HandView.posX = (sv(mx, sx, sw, 0, 20) - 10) / 10f; sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { HandView.posY = (sv(mx, sx, sw, 0, 20) - 10) / 10f; sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { HandView.posZ = (sv(mx, sx, sw, 0, 20) - 10) / 10f; sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { HandView.swingSpeed = sv(mx, sx, sw, 1, 30) / 10f; sliding = true; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof SoundESP) {
            if (isO(mx, my, y)) { SoundESP.showFootsteps = !SoundESP.showFootsteps; save(); return true; } y += 16;
            if (isO(mx, my, y)) { SoundESP.showExplosions = !SoundESP.showExplosions; save(); return true; } y += 16;
            if (isO(mx, my, y)) { SoundESP.showChests = !SoundESP.showChests; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof KillEffects) {
            y += 18; // effect label
            if (my >= y && my <= y + 16) {
                for (int i = 0; i < 3; i++) {
                    int bx = setX + 8 + i * 62;
                    if (mx >= bx && mx <= bx + 58) { KillEffects.effectType = i; save(); return true; }
                }
            }
            y += 28;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof PlayerTrails e) {
            if (isO(mx, my, y)) { PlayerTrails.trailFade = !PlayerTrails.trailFade; save(); return true; } y += 20;
            if (isS(mx, my, y)) { PlayerTrails.trailLength = sv(mx, sx, sw, 3, 30); sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { e.alpha = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 24;
            if (isS(mx, my, y)) { PlayerTrails.trailR = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { PlayerTrails.trailG = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { PlayerTrails.trailB = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof AutoArmor e) {
            y += 12;
            if (isS(mx, my, y)) { e.equipDelay = sv(mx, sx, sw, 0, 10); sliding = true; save(); return true; } y += 22;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof TargetHUD) {
            if (isO(mx, my, y)) { TargetHUD.showArmor = !TargetHUD.showArmor; save(); return true; } y += 16;
            if (isO(mx, my, y)) { TargetHUD.showHeldItem = !TargetHUD.showHeldItem; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof Waypoints wp) {
            // Add waypoint button
            if (mx >= sx && mx <= sx + sw && my >= y && my <= y + 16) {
                wp.addCurrentPosition("WP " + (Waypoints.waypoints.size() + 1));
                save();
                return true;
            }
            y += 34;
            // Waypoint list
            int maxShow = 5;
            int shown = 0;
            for (int i = 0; i < Waypoints.waypoints.size() && shown < maxShow; i++) {
                if (mx >= sx + sw - 16 && mx <= sx + sw && my >= y && my <= y + 18) {
                    wp.removeWaypoint(i);
                    save();
                    return true;
                }
                y += 20;
                shown++;
            }
        } else if (settingsMod instanceof Freecam) {
            y += 12;
            if (isS(mx, my, y)) { Freecam.speed = sv(mx, sx, sw, 5, 100) / 10f; sliding = true; save(); return true; }
            y += 22;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof AutoTotem e) {
            y += 12;
            if (isS(mx, my, y)) { e.speed = sv(mx, sx, sw, 1, 10); sliding = true; save(); return true; }
            y += 22;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof CrystalOptimizer e) {
            y += 12;
            // Activate key bind button
            if (mx >= sx && mx <= sx + sw && my >= y && my <= y + 16) {
                e.waitingForKey = true;
                return true;
            }
            y += 20;
            // Toggles
            if (isO(mx, my, y)) { e.autoBreak = !e.autoBreak; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.autoPlace = !e.autoPlace; save(); return true; } y += 16;
            if (isO(mx, my, y)) { e.antiSuicide = !e.antiSuicide; save(); return true; } y += 20;
            // Sliders
            if (isS(mx, my, y)) { e.placeDelay = sv(mx, sx, sw, 0, 10); sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { e.breakDelay = sv(mx, sx, sw, 0, 10); sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { e.placeRange = sv(mx, sx, sw, 10, 60) / 10.0; sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { e.breakRange = sv(mx, sx, sw, 10, 60) / 10.0; sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { e.minHealth = sv(mx, sx, sw, 0, 200) / 10.0; sliding = true; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof KeyPearl e) {
            y += 12;
            if (mx >= sx && mx <= sx + sw && my >= y && my <= y + 16) {
                e.waitingForKey = true;
                return true;
            }
            y += 32;
            if (isS(mx, my, y)) { e.switchBackDelay = sv(mx, sx, sw, 0, 10); sliding = true; save(); return true; }
            y += 22;
            if (isKB(mx, my, y)) { e.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof KrystalPlus) {
            y += 24;
            if (isS(mx, my, y)) { GuiModule.guiColorR = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { GuiModule.guiColorG = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { GuiModule.guiColorB = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; }
        } else if (settingsMod instanceof HitboxExpander) {
            if (isO(mx, my, y)) { HitboxExpander.showHitbox = !HitboxExpander.showHitbox; save(); return true; } y += 20;
            if (isS(mx, my, y)) { HitboxExpander.expandSize = sv(mx, sx, sw, 10, 50) / 10f; sliding = true; save(); return true; } y += 22;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof FakePlayer) {
            if (isO(mx, my, y)) { FakePlayer.showHitbox = !FakePlayer.showHitbox; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof MusicPlayer) {
            if (isO(mx, my, y)) { MusicPlayer.spotifyMode = !MusicPlayer.spotifyMode; save(); return true; } y += 16;
            if (MusicPlayer.spotifyMode) {
                y += 16; // poll interval label
                if (isS(mx, my, y)) { MusicPlayer.checkInterval = sv(mx, sx, sw, 1, 10); sliding = true; save(); return true; } y += 16;
                y += 16; // volume label
                if (isS(mx, my, y)) { MusicPlayer.volume = sv(mx, sx, sw, 0, 100); sliding = true; save(); return true; } y += 16;
                // Song info (not clickable)
                y += MusicPlayer.hasSpotifySong() ? 28 : 16;
                // Playback controls
                y += 6;
                if (my >= y && my <= y + 18) {
                    for (int i = 0; i < 3; i++) {
                        int bx = setX + 8 + i * 62;
                        if (mx >= bx && mx <= bx + 58) {
                            if (i == 0) MusicPlayer.prevTrack();
                            else if (i == 1) MusicPlayer.playPause();
                            else MusicPlayer.nextTrack();
                            return true;
                        }
                    }
                }
                y += 26;
            } else {
                y += 18; // track label
                if (my >= y - 2 && my <= y + 18) {
                    for (int i = 0; i < MusicPlayer.TRACK_NAMES.length; i++) {
                        int bx = setX + 8 + i * 62;
                        if (mx >= bx && mx <= bx + 58) { MusicPlayer.currentTrack = i; save(); return true; }
                    }
                }
                y += 24;
                y += 16; // bpm label
                if (isS(mx, my, y)) { MusicPlayer.bpm = sv(mx, sx, sw, 60, 240); sliding = true; save(); return true; } y += 16;
            }
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof RadarHUD) {
            if (isO(mx, my, y)) { RadarHUD.showMobs = !RadarHUD.showMobs; save(); return true; } y += 20;
            if (isS(mx, my, y)) { RadarHUD.radarSize = sv(mx, sx, sw, 40, 200); sliding = true; save(); return true; } y += 32;
            if (isS(mx, my, y)) { RadarHUD.radarRange = sv(mx, sx, sw, 10, 200); sliding = true; save(); return true; } y += 22;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof BlockHighlight) {
            if (isO(mx, my, y)) { BlockHighlight.rainbow = !BlockHighlight.rainbow; save(); return true; } y += 24;
            if (isS(mx, my, y)) { BlockHighlight.hlR = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { BlockHighlight.hlG = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 28;
            if (isS(mx, my, y)) { BlockHighlight.hlB = sv(mx, sx, sw, 0, 255); sliding = true; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof LootBeam) {
            if (isO(mx, my, y)) { LootBeam.rareOnly = !LootBeam.rareOnly; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof TNTTimer) {
            if (isO(mx, my, y)) { TNTTimer.showCrystals = !TNTTimer.showCrystals; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof NameTags) {
            if (isO(mx, my, y)) { NameTags.showHealth = !NameTags.showHealth; save(); return true; } y += 16;
            if (isO(mx, my, y)) { NameTags.showArmor = !NameTags.showArmor; save(); return true; } y += 16;
            if (isO(mx, my, y)) { NameTags.showDistance = !NameTags.showDistance; save(); return true; } y += 16;
            if (isO(mx, my, y)) { NameTags.showPops = !NameTags.showPops; save(); return true; } y += 16;
            if (isO(mx, my, y)) { NameTags.showItems = !NameTags.showItems; save(); return true; } y += 20;
            if (isS(mx, my, y)) { NameTags.nameScale = sv(mx, sx, sw, 10, 50) / 10f; sliding = true; save(); return true; } y += 22;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof DeathCoords) {
            if (isO(mx, my, y)) { DeathCoords.autoWaypoint = !DeathCoords.autoWaypoint; save(); return true; } y += 16;
            if (isO(mx, my, y)) { DeathCoords.chatMessage = !DeathCoords.chatMessage; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof AimLock al) {
            if (isO(mx, my, y)) { AimLock.holdMode = !AimLock.holdMode; save(); return true; } y += 16;
            if (isO(mx, my, y)) { AimLock.targetPlayers = !AimLock.targetPlayers; save(); return true; } y += 16;
            if (isO(mx, my, y)) { AimLock.visibleOnly = !AimLock.visibleOnly; save(); return true; } y += 16;
            y += 16; // smoothness label
            if (isS(mx, my, y)) { AimLock.smoothness = sv(mx, sx, sw, 1, 10); sliding = true; save(); return true; } y += 16;
            y += 16; // range label
            if (isS(mx, my, y)) { AimLock.range = sv(mx, sx, sw, 2, 20) / 2f; sliding = true; save(); return true; } y += 16;
            y += 12; // aim key label
            if (mx >= sx && mx <= sx + sw && my >= y && my <= y + 16) { al.waitingForAimKey = true; return true; } y += 20;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof DoubleAnchor) {
            if (isO(mx, my, y)) { DoubleAnchor.autoMode = !DoubleAnchor.autoMode; save(); return true; } y += 16;
            y += 16; // range label
            if (isS(mx, my, y)) { DoubleAnchor.placeRange = sv(mx, sx, sw, 2, 20) / 2f; sliding = true; save(); return true; } y += 16;
            y += 16; // delay label
            if (isS(mx, my, y)) { DoubleAnchor.delay = sv(mx, sx, sw, 0, 10); sliding = true; save(); return true; } y += 16;
            y += 4;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else if (settingsMod instanceof FPSBooster) {
            if (isO(mx, my, y)) { FPSBooster.reduceParticles = !FPSBooster.reduceParticles; save(); return true; } y += 16;
            if (isO(mx, my, y)) { FPSBooster.disableAnimations = !FPSBooster.disableAnimations; save(); return true; } y += 16;
            if (isO(mx, my, y)) { FPSBooster.limitEntities = !FPSBooster.limitEntities; save(); return true; } y += 16;
            if (isO(mx, my, y)) { FPSBooster.fastChunkLoading = !FPSBooster.fastChunkLoading; save(); return true; } y += 16;
            if (isO(mx, my, y)) { FPSBooster.reduceClouds = !FPSBooster.reduceClouds; save(); return true; } y += 20;
            if (isKB(mx, my, y)) { settingsMod.waitingForKeybind = true; return true; }
        } else {
            // Default: keybind
            if (isKB(mx, my, y + 14)) { settingsMod.waitingForKeybind = true; return true; }
        }
        return false;
    }

    private boolean isO(double mx, double my, int y) { return mx >= setX + 6 && mx <= setX + 194 && my >= y - 2 && my <= y + 16; }
    private boolean isS(double mx, double my, int y) {
        boolean hit = mx >= setX + 8 && mx <= setX + 192 && my >= y - 4 && my <= y + 18;
        if (hit) activeSlideY = y;
        return hit;
    }
    private boolean isKB(double mx, double my, int y) { return mx >= setX + 8 && mx <= setX + 192 && my >= y - 2 && my <= y + 18; }

    private boolean isM(double mx, double my, int y) {
        y += 14;
        if (my >= y - 2 && my <= y + 18) {
            if (mx >= setX + 8 && mx <= setX + 98) { settingsMod.renderMode = 0; save(); return true; }
            if (mx >= setX + 102 && mx <= setX + 192) { settingsMod.renderMode = 1; save(); return true; }
        }
        return false;
    }

    private boolean isN(double mx, double my, int y) {
        y += 14;
        if (my >= y - 2 && my <= y + 18) {
            for (int i = 0; i < 3; i++) {
                int bx = setX + 8 + i * 62;
                if (mx >= bx && mx <= bx + 58) {
                    settingsMod.notifyMode = i == 2 ? 3 : i;
                    save();
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isP(double mx, double my, int y) {
        for (int i = 0; i < 4; i++) {
            int bx = setX + 8 + (i % 2) * 94;
            int by = y + (i / 2) * 20;
            if (mx >= bx && mx <= bx + 90 && my >= by - 2 && my <= by + 18) {
                Theme.applyPreset(i);
                save();
                return true;
            }
        }
        return false;
    }

    private int sv(double mx, int sx, int sw, int mn, int mxv) {
        return Math.max(mn, Math.min(mxv, (int)((mx - sx) / sw * (mxv - mn) + mn)));
    }

    private void uR(Module m, double mx, int sx, int sw) {
        int v = sv(mx, sx, sw, 0, 255);
        m.setColor(new Color(v, m.getColor().getGreen(), m.getColor().getBlue()));
        save();
    }

    private void uG(Module m, double mx, int sx, int sw) {
        int v = sv(mx, sx, sw, 0, 255);
        m.setColor(new Color(m.getColor().getRed(), v, m.getColor().getBlue()));
        save();
    }

    private void uB(Module m, double mx, int sx, int sw) {
        int v = sv(mx, sx, sw, 0, 255);
        m.setColor(new Color(m.getColor().getRed(), m.getColor().getGreen(), v));
        save();
    }

    private void save() { ConfigManager.save(); }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        dragging = false;
        sliding = false;
        activeSlideY = -1;
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (dragging && settingsMod != null) {
            setX = (int) mx - dragOX;
            setY = (int) my - dragOY;
            setX = Math.max(0, Math.min(setX, width - 200));
            setY = Math.max(0, Math.min(setY, height - calcPanelH()));
            return true;
        }
        if (sliding && settingsMod != null && activeSlideY >= 0) {
            // Use stored slider Y so it keeps tracking even if mouse drifts vertically
            handlePanelClick(mx, activeSlideY + 2, btn);
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmount, double vAmount) {
        if (settingsMod instanceof BlockESP) {
            BlockESP e = (BlockESP) settingsMod;
            int max = Math.max(0, e.getFilteredBlocks(blockSearch).size() - 6);
            blockScrollOffset = Math.max(0, Math.min(max, blockScrollOffset - (int) vAmount));
            return true;
        }
        if (settingsMod instanceof Configs cfg) {
            int max = Math.max(0, cfg.savedConfigs.size() - 5);
            configScrollOffset = Math.max(0, Math.min(max, configScrollOffset - (int) vAmount));
            return true;
        }
        return super.mouseScrolled(mx, my, hAmount, vAmount);
    }

    @Override
    public boolean keyPressed(int kc, int sc, int mod) {
        if (settingsMod != null && settingsMod.waitingForKeybind) {
            if (kc != GLFW.GLFW_KEY_ESCAPE) {
                settingsMod.keybind = kc;
                save();
            }
            settingsMod.waitingForKeybind = false;
            return true;
        }

        if (settingsMod instanceof KeyPearl e && e.waitingForKey) {
            if (kc != GLFW.GLFW_KEY_ESCAPE) {
                e.keyCode = kc;
                save();
            }
            e.waitingForKey = false;
            return true;
        }

        if (settingsMod instanceof CrystalOptimizer e && e.waitingForKey) {
            if (kc != GLFW.GLFW_KEY_ESCAPE) {
                e.activateKey = kc;
                save();
            }
            e.waitingForKey = false;
            return true;
        }

        if (blockSearchFocus) {
            if (kc == GLFW.GLFW_KEY_BACKSPACE && !blockSearch.isEmpty()) {
                blockSearch = blockSearch.substring(0, blockSearch.length() - 1);
                blockScrollOffset = 0;
            } else if (kc == GLFW.GLFW_KEY_ESCAPE) {
                blockSearchFocus = false;
                blockSearch = "";
            }
            return true;
        }

        if (settingsMod instanceof Configs cfg && cfg.typing) {
            if (kc == GLFW.GLFW_KEY_BACKSPACE && !cfg.newConfigName.isEmpty()) {
                cfg.newConfigName = cfg.newConfigName.substring(0, cfg.newConfigName.length() - 1);
            } else if (kc == GLFW.GLFW_KEY_ESCAPE) {
                cfg.typing = false;
            } else if (kc == GLFW.GLFW_KEY_ENTER && !cfg.newConfigName.trim().isEmpty()) {
                cfg.saveConfig(cfg.newConfigName);
                cfg.newConfigName = "";
                cfg.typing = false;
            }
            return true;
        }

        if (searchFocus) {
            if (kc == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
                search = search.substring(0, search.length() - 1);
            } else if (kc == GLFW.GLFW_KEY_ESCAPE) {
                searchFocus = false;
                search = "";
            }
            return true;
        }

        if (kc == GLFW.GLFW_KEY_ESCAPE) {
            if (settingsMod != null) {
                settingsMod = null;
                blockSearchFocus = false;
                panelAnim = 0f;
                return true;
            }
            close();
            return true;
        }
        return super.keyPressed(kc, sc, mod);
    }

    @Override
    public boolean charTyped(char c, int mod) {
        if (blockSearchFocus && (Character.isLetterOrDigit(c) || c == ' ' || c == '_')) {
            blockSearch += c;
            blockScrollOffset = 0;
            return true;
        }
        if (settingsMod instanceof Configs cfg && cfg.typing) {
            if ((Character.isLetterOrDigit(c) || c == '_' || c == '-') && cfg.newConfigName.length() < 20) {
                cfg.newConfigName += c;
                return true;
            }
            return true;
        }
        if (searchFocus && (Character.isLetterOrDigit(c) || c == ' ')) {
            search += c;
            return true;
        }
        return super.charTyped(c, mod);
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void close() { ConfigManager.save(); super.close(); }
}
