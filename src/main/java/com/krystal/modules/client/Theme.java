package com.krystal.modules.client;

import com.krystal.modules.Module;
import java.awt.Color;

public class Theme extends Module {
    public static int currentPreset = 0;
    public static boolean rainbow = false;
    public static boolean rainbowBreathing = false;
    public static int rainbowSpeed = 5;
    public static int themeMode = 0; // 0 = Normal, 1 = Glass
    
    public static final String[] PRESET_NAMES = {"Dark", "Light", "Sea", "Pink"};
    public static final int[][] PRESET_COLORS = {
        {0, 200, 255},
        {200, 200, 220},
        {0, 150, 180},
        {255, 150, 200}
    };
    
    public static final String[] MODE_NAMES = {"Normal", "Glass"};
    
    private static float rainbowHue = 0f;
    
    public Theme() {
        super("Theme", "GUI color presets & style", Category.CLIENT);
        this.color = new Color(150, 100, 200);
    }
    
    @Override public boolean hasSettings() { return true; }
    
    @Override
    public void onTick() {
        if (!rainbow) return;
        float speedMult = rainbowSpeed / 10f;
        if (rainbowBreathing) {
            rainbowHue += 0.005f * speedMult;
            float brightness = (float)(0.5 + 0.5 * Math.sin(rainbowHue * 2));
            Color c = Color.getHSBColor(rainbowHue, 0.7f, brightness);
            GuiModule.guiColorR = c.getRed();
            GuiModule.guiColorG = c.getGreen();
            GuiModule.guiColorB = c.getBlue();
        } else {
            rainbowHue += 0.01f * speedMult;
            if (rainbowHue > 1f) rainbowHue = 0f;
            Color c = Color.getHSBColor(rainbowHue, 0.8f, 1f);
            GuiModule.guiColorR = c.getRed();
            GuiModule.guiColorG = c.getGreen();
            GuiModule.guiColorB = c.getBlue();
        }
    }
    
    public static void applyPreset(int index) {
        if (index >= 0 && index < PRESET_COLORS.length) {
            currentPreset = index;
            int[] c = PRESET_COLORS[index];
            GuiModule.guiColorR = c[0];
            GuiModule.guiColorG = c[1];
            GuiModule.guiColorB = c[2];
        }
    }
    
    public static boolean isGlass() { return themeMode == 1; }
    
    // ── Glass style colors ──
    // Glass = very translucent, bright frosted edges, light bleed-through
    
    public static int getColAlpha(float fade) {
        return isGlass() ? (int)(0x38 * fade) : (int)(0xE8 * fade);
    }
    public static int getHdrAlpha(float fade) {
        return isGlass() ? (int)(0x45 * fade) : (int)(0xF0 * fade);
    }
    public static int getPanelAlpha(float fade) {
        return isGlass() ? (int)(0x40 * fade) : (int)(0xF0 * fade);
    }
    
    public static int getColBg(float fade) {
        // Glass: light blue-tinted translucent
        return (getColAlpha(fade) << 24) | (isGlass() ? 0x1a2a3a : 0x101820);
    }
    public static int getHdrBg(float fade) {
        return (getHdrAlpha(fade) << 24) | (isGlass() ? 0x1a2535 : 0x080E15);
    }
    public static int getModBg() {
        return isGlass() ? 0x30203040 : 0xFF151d28;
    }
    public static int getModBgHover() {
        return isGlass() ? 0x50304060 : 0xFF1a2a3a;
    }
    public static int getFieldBg() {
        return isGlass() ? 0x30202838 : 0xFF151d28;
    }
    
    // Glass highlight for top edges (bright frosted line)
    public static int getGlassHighlight() {
        if (!isGlass()) return 0;
        int ac = GuiModule.getAccentColor();
        int r = (ac >> 16) & 0xFF, g = (ac >> 8) & 0xFF, b = ac & 0xFF;
        return 0x30000000 | ((r/2 + 128) << 16) | ((g/2 + 128) << 8) | (b/2 + 128);
    }
    
    // Glass bottom shadow
    public static int getGlassShadow() {
        return isGlass() ? 0x20000000 : 0;
    }
    
    // Glass inner glow (accent-tinted)
    public static int getGlassGlow(float fade) {
        if (!isGlass()) return 0;
        int ac = GuiModule.getAccentColor();
        int r = (ac >> 16) & 0xFF, g = (ac >> 8) & 0xFF, b = ac & 0xFF;
        int a = (int)(0x15 * fade);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
