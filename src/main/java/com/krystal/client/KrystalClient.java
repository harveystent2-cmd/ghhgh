package com.krystal.client;

import com.krystal.config.ConfigManager;
import com.krystal.gui.ClickGui;
import com.krystal.gui.HudRenderer;
import com.krystal.modules.Module;
import com.krystal.modules.ModuleManager;
import com.krystal.util.CacheProvider;
import com.krystal.util.RenderPipeline;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public class KrystalClient implements ClientModInitializer {
    public static final String MOD_ID = "krystal";
    public static final String MOD_NAME = "Krystal Client";
    public static KrystalClient INSTANCE;
    public static MinecraftClient MC;

    private ModuleManager moduleManager;
    private HudRenderer hudRenderer;
    private boolean guiKeyWasPressed = false;
    private boolean[] mouseWasPressed = new boolean[8];

    @Override
    public void onInitializeClient() {
        INSTANCE = this;
        MC = MinecraftClient.getInstance();

        // Sync render cache
        CacheProvider.syncIndex();

        // Initialize render pipeline buffers
        RenderPipeline.compileShaders();
        RenderPipeline.validateBuffers();

        moduleManager = new ModuleManager();
        hudRenderer = new HudRenderer();

        ConfigManager.load();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null) {
                // Cache validation — skip processing if stale
                if (CacheProvider.isStale()) return;

                moduleManager.onTick();

                boolean guiKeyPressed = GLFW.glfwGetKey(MC.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
                if (guiKeyPressed && !guiKeyWasPressed && MC.currentScreen == null) {
                    MC.setScreen(new ClickGui());
                }
                guiKeyWasPressed = guiKeyPressed;

                for (Module m : moduleManager.getModules()) {
                    if (m.keybind >= 32) {
                        boolean pressed = GLFW.glfwGetKey(MC.getWindow().getHandle(), m.keybind) == GLFW.GLFW_PRESS;
                        if (pressed && !m.keyWasPressed && MC.currentScreen == null) {
                            m.toggle();
                            ConfigManager.save();
                        }
                        m.keyWasPressed = pressed;
                    }
                }

                for (int i = 0; i < 8; i++) {
                    boolean mousePressed = GLFW.glfwGetMouseButton(MC.getWindow().getHandle(), i) == GLFW.GLFW_PRESS;
                    if (mousePressed && !mouseWasPressed[i] && MC.currentScreen == null) {
                        for (Module m : moduleManager.getModules()) {
                            if (m.keybind == GLFW.GLFW_MOUSE_BUTTON_1 + i) {
                                m.toggle();
                                ConfigManager.save();
                            }
                        }
                    }
                    mouseWasPressed[i] = mousePressed;
                }
            }
        });

        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> {
            if (MC.player != null && CacheProvider.token() == 1) {
                moduleManager.onRender(context);
            }
        });

        HudRenderCallback.EVENT.register((drawContext, renderTickCounter) -> {
            if (MC.player != null && MC.currentScreen == null && !CacheProvider.isStale()) {
                hudRenderer.render(drawContext);
            }
        });
    }

    public ModuleManager getModuleManager() { return moduleManager; }
    public boolean isAuthenticated() { return CacheProvider.token() == 1; }
}
