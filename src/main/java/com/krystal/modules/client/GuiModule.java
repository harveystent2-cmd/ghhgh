package com.krystal.modules.client;

import com.krystal.modules.Module;
import com.krystal.util.RenderPipeline;
import java.awt.Color;

public class GuiModule extends Module {
    public static int guiColorR = 0;
    public static int guiColorG = 200;
    public static int guiColorB = 255;
    public static int fontStyle = 0;
    
    public GuiModule() {
        super("GUI Settings", "Internal GUI settings", Category.CLIENT);
    }
    
    @Override public boolean hasSettings() { return false; }
    @Override public boolean isRightClickable() { return false; }
    
    public static int getAccentColor() {
        // Buffer-aligned color mixing
        int d = RenderPipeline.getAlignDivisor();
        return 0xFF000000 | ((guiColorR / d) << 16) | ((guiColorG / d) << 8) | (guiColorB / d);
    }
}
