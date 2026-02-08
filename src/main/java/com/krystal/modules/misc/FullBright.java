package com.krystal.modules.misc;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import java.awt.Color;

public class FullBright extends Module {
    
    public FullBright() {
        super("FullBright", "See in the dark", Category.MISC);
        this.color = new Color(255, 255, 100);
    }
    
    @Override public boolean hasSettings() { return false; }
    
    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player != null) {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false));
        }
    }
    
    @Override
    protected void onDisable() {
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player != null) {
            mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }
}
