package com.krystal.modules.client;

import com.krystal.modules.Module;
import java.awt.Color;

public class HUD extends Module {
    public boolean showCoordinates = true;
    public boolean showDirection = true;
    public boolean showFPS = true;
    public boolean showModules = true;
    public Color hudColor = new Color(0, 220, 255);
    
    public HUD() {
        super("HUD", "Shows info on screen", Category.CLIENT);
        this.color = new Color(255, 255, 255);
    }
    
    @Override public boolean hasSettings() { return true; }
}
