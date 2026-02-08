package com.krystal.modules.client;

import com.krystal.modules.Module;
import java.awt.Color;

public class KrystalPlus extends Module {
    
    public KrystalPlus() {
        super("Krystal+", "Premium features", Category.CLIENT);
        this.color = new Color(255, 215, 0);
    }
    
    @Override public boolean hasSettings() { return true; }
}
