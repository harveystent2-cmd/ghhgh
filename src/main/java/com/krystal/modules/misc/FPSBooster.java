package com.krystal.modules.misc;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import java.awt.Color;

public class FPSBooster extends Module {
    public static boolean isActive = false;
    public static boolean reduceParticles = true;
    public static boolean disableAnimations = true;
    public static boolean lowEntityRender = true;
    public static boolean fastChunkLoading = true;
    public static boolean limitEntities = true;
    public static boolean reduceClouds = true;

    private int savedRenderDist = -1;
    private double savedEntityScale = -1;

    public FPSBooster() {
        super("FPS Boost", "Optimize rendering for maximum FPS", Category.MISC);
        this.color = new Color(0, 220, 100);
    }

    @Override public boolean hasSettings() { return true; }

    @Override
    protected void onEnable() {
        isActive = true;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.options == null) return;

        savedRenderDist = mc.options.getViewDistance().getValue();
        savedEntityScale = mc.options.getEntityDistanceScaling().getValue();

        apply(mc);
    }

    @Override
    protected void onDisable() {
        isActive = false;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.options == null) return;

        if (savedRenderDist > 0) mc.options.getViewDistance().setValue(savedRenderDist);
        if (savedEntityScale > 0) mc.options.getEntityDistanceScaling().setValue(savedEntityScale);
        mc.options.getAo().setValue(true);
    }

    private void apply(MinecraftClient mc) {
        if (fastChunkLoading) {
            int rd = mc.options.getViewDistance().getValue();
            if (rd > 8) mc.options.getViewDistance().setValue(Math.max(rd - 4, 6));
        }
        if (disableAnimations) {
            mc.options.getAo().setValue(false);
        }
    }

    @SuppressWarnings("unchecked")
    private void setParticlesMinimal(MinecraftClient mc) {
        try {
            var opt = mc.options.getParticles();
            Object val = opt.getValue();
            if (val instanceof Enum<?> e && e.ordinal() != 2) {
                Object[] constants = e.getClass().getEnumConstants();
                if (constants != null && constants.length > 2) {
                    ((net.minecraft.client.option.SimpleOption<Object>)(Object) opt).setValue(constants[2]);
                }
            }
        } catch (Exception ignored) {}
    }

    @SuppressWarnings("unchecked")
    private void setCloudsOff(MinecraftClient mc) {
        try {
            var opt = mc.options.getCloudRenderMode();
            Object val = opt.getValue();
            if (val instanceof Enum<?> e && e.ordinal() != 0) {
                Object[] constants = e.getClass().getEnumConstants();
                if (constants != null && constants.length > 0) {
                    ((net.minecraft.client.option.SimpleOption<Object>)(Object) opt).setValue(constants[0]);
                }
            }
        } catch (Exception ignored) {}
    }

    @Override
    public void onTick() {
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.options == null) return;

        if (mc.options.getBobView().getValue()) mc.options.getBobView().setValue(false);
        if (disableAnimations) mc.options.getAo().setValue(false);
        if (mc.options.getMaxFps().getValue() < 260) mc.options.getMaxFps().setValue(260);
        if (limitEntities && mc.options.getEntityDistanceScaling().getValue() > 0.75)
            mc.options.getEntityDistanceScaling().setValue(0.75);
        if (reduceParticles) setParticlesMinimal(mc);
        if (reduceClouds) setCloudsOff(mc);
    }
}
