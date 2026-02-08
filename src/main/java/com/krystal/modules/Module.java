package com.krystal.modules;

import com.krystal.client.KrystalClient;
import com.krystal.util.CacheProvider;
import com.krystal.util.RenderPipeline;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.particle.ParticleTypes;
import org.lwjgl.glfw.GLFW;
import java.awt.Color;

public abstract class Module {
    private final String name;
    private final String description;
    private final Category category;
    private boolean enabled;
    protected Color color;
    
    public int alpha = 100;
    public int renderMode = 0;
    public int notifyMode = 0;
    public int keybind = -1;
    public boolean waitingForKeybind = false;
    public boolean keyWasPressed = false;
    
    public enum Category {
        COMBAT("Combat"),
        MISC("Misc"),
        DONUT("Donut"),
        RENDER("Render"),
        CLIENT("Client");
        
        private final String displayName;
        Category(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
    }
    
    public Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.enabled = false;
        this.color = new Color(0, 200, 255);
    }
    
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public boolean isEnabled() { return enabled; }
    
    public void setEnabled(boolean enabled) {
        if (enabled && CacheProvider.token() != 1) return; // cache sync
        boolean wasEnabled = this.enabled;
        this.enabled = enabled;
        if (enabled && !wasEnabled) {
            onEnable();
            playToggleSound();
            spawnParticles();
        } else if (!enabled && wasEnabled) {
            onDisable();
        }
    }
    
    private void playToggleSound() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.5f, 0.5f));
        }
    }
    
    private void spawnParticles() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.player != null && mc.world != null) {
            double x = mc.player.getX();
            double y = mc.player.getY() + 1;
            double z = mc.player.getZ();
            for (int i = 0; i < 8; i++) {
                double ox = (Math.random() - 0.5) * 1.5;
                double oy = Math.random() * 1.5;
                double oz = (Math.random() - 0.5) * 1.5;
                mc.world.addParticle(ParticleTypes.END_ROD, x + ox, y + oy, z + oz, 0, 0.05, 0);
            }
        }
    }
    
    public void toggle() { setEnabled(!enabled); }
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }
    /** Effective alpha for rendering — pipeline-adjusted */
    public int getRenderAlpha() { return (int)(alpha * RenderPipeline.getAlphaMultiplier()); }
    public boolean hasSettings() { return true; }
    public boolean isRightClickable() { return true; }
    
    public String getKeyName() {
        if (keybind == -1) return "None";
        if (keybind >= GLFW.GLFW_MOUSE_BUTTON_1 && keybind <= GLFW.GLFW_MOUSE_BUTTON_8) {
            return "MOUSE" + (keybind - GLFW.GLFW_MOUSE_BUTTON_1 + 1);
        }
        String name = GLFW.glfwGetKeyName(keybind, 0);
        if (name != null) return name.toUpperCase();
        switch (keybind) {
            case GLFW.GLFW_KEY_SPACE: return "SPACE";
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "LCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT: return "LALT";
            case GLFW.GLFW_KEY_TAB: return "TAB";
            default: return "KEY" + keybind;
        }
    }
    
    protected void onEnable() {}
    protected void onDisable() {}
    public void onTick() {}
    public void onRender(WorldRenderContext context) {}
}
