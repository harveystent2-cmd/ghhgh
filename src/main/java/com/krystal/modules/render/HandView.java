package com.krystal.modules.render;

import com.krystal.modules.Module;
import java.awt.Color;

public class HandView extends Module {
    public static boolean isActive = false;
    public static float scaleX = 1.0f;
    public static float scaleY = 1.0f;
    public static float scaleZ = 1.0f;
    public static float posX = 0.0f;
    public static float posY = 0.0f;
    public static float posZ = 0.0f;
    public static float swingSpeed = 1.0f;
    
    public HandView() {
        super("HandView", "Modify held item view", Category.MISC);
        this.color = new Color(200, 180, 100);
    }
    
    @Override public boolean hasSettings() { return true; }
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; }
}
