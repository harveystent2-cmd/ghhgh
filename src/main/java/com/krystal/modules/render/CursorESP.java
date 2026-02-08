package com.krystal.modules.render;

import com.krystal.modules.Module;
import java.awt.Color;

public class CursorESP extends Module {
    public static boolean isActive = false;

    public CursorESP() {
        super("Cursor Info", "Shows aimed block/entity info", Category.RENDER);
        this.color = new Color(200, 200, 255);
    }

    @Override public boolean hasSettings() { return false; }
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; }
}
