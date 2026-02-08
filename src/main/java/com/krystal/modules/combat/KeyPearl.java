package com.krystal.modules.combat;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;
import java.awt.Color;

public class KeyPearl extends Module {
    public int keyCode = GLFW.GLFW_KEY_G;
    public int switchBackDelay = 3;
    public boolean waitingForKey = false;
    
    private int previousSlot = -1;
    private int switchBackTimer = -1;
    private boolean waitingToThrow = false;
    private boolean keyWasPressed = false;
    
    public KeyPearl() {
        super("Key Pearl", "Quick throw pearl with keybind", Category.COMBAT);
        this.color = new Color(128, 0, 128);
    }
    
    @Override public boolean hasSettings() { return true; }
    
    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;
        
        if (switchBackTimer > 0) {
            switchBackTimer--;
            if (switchBackTimer == 0 && previousSlot != -1) {
                mc.player.getInventory().selectedSlot = previousSlot;
                previousSlot = -1;
            }
        }
        
        if (waitingToThrow) {
            if (mc.player.getInventory().getStack(mc.player.getInventory().selectedSlot).getItem() == Items.ENDER_PEARL) {
                mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                switchBackTimer = switchBackDelay + 1;
            }
            waitingToThrow = false;
            return;
        }
        
        long window = mc.getWindow().getHandle();
        boolean keyPressed = GLFW.glfwGetKey(window, keyCode) == GLFW.GLFW_PRESS || 
                            (keyCode >= GLFW.GLFW_MOUSE_BUTTON_1 && keyCode <= GLFW.GLFW_MOUSE_BUTTON_8 && 
                             GLFW.glfwGetMouseButton(window, keyCode) == GLFW.GLFW_PRESS);
        
        if (keyPressed && !keyWasPressed) {
            int pearlSlot = -1;
            for (int i = 0; i < 9; i++) {
                if (mc.player.getInventory().getStack(i).getItem() == Items.ENDER_PEARL) {
                    pearlSlot = i; break;
                }
            }
            
            if (pearlSlot != -1 && pearlSlot != mc.player.getInventory().selectedSlot) {
                previousSlot = mc.player.getInventory().selectedSlot;
                mc.player.getInventory().selectedSlot = pearlSlot;
                waitingToThrow = true;
            } else if (pearlSlot == mc.player.getInventory().selectedSlot) {
                mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
            }
        }
        keyWasPressed = keyPressed;
    }
    
    public String getKeyName() {
        if (keyCode >= GLFW.GLFW_MOUSE_BUTTON_1 && keyCode <= GLFW.GLFW_MOUSE_BUTTON_8) {
            return "MOUSE" + (keyCode - GLFW.GLFW_MOUSE_BUTTON_1 + 1);
        }
        String name = GLFW.glfwGetKeyName(keyCode, 0);
        if (name != null) return name.toUpperCase();
        switch (keyCode) {
            case GLFW.GLFW_KEY_SPACE: return "SPACE";
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "LCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT: return "LALT";
            case GLFW.GLFW_KEY_TAB: return "TAB";
            case GLFW.GLFW_KEY_CAPS_LOCK: return "CAPS";
            default: return "KEY" + keyCode;
        }
    }
}
