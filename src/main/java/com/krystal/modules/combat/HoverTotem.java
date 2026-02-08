package com.krystal.modules.combat;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import java.awt.Color;

public class HoverTotem extends Module {
    
    public HoverTotem() {
        super("Hover Totem", "Equip totem when picked up in inventory", Category.COMBAT);
        this.color = new Color(255, 180, 50);
    }
    
    @Override public boolean hasSettings() { return false; }
    @Override public boolean isRightClickable() { return true; }
    
    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.interactionManager == null) return;
        if (!(mc.currentScreen instanceof InventoryScreen)) return;
        if (mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) return;
        
        // If player picks up a totem with cursor, auto move to offhand
        if (mc.player.currentScreenHandler.getCursorStack().getItem() == Items.TOTEM_OF_UNDYING) {
            mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, 45, 0, SlotActionType.PICKUP, mc.player);
        }
    }
}
