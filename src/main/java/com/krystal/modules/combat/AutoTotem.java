package com.krystal.modules.combat;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import java.awt.Color;

public class AutoTotem extends Module {
    public int speed = 5;
    private int tickCounter = 0;
    
    public AutoTotem() {
        super("Auto Totem", "Auto equips totem in offhand", Category.COMBAT);
        this.color = new Color(255, 200, 50);
    }
    
    @Override public boolean hasSettings() { return true; }
    
    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.interactionManager == null) return;
        
        tickCounter++;
        if (tickCounter < speed) return;
        tickCounter = 0;
        
        if (mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) return;
        
        int totemSlot = -1;
        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == Items.TOTEM_OF_UNDYING) {
                totemSlot = i; break;
            }
        }
        if (totemSlot == -1) return;
        
        int slot = totemSlot < 9 ? totemSlot + 36 : totemSlot;
        mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, slot, 0, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, 45, 0, SlotActionType.PICKUP, mc.player);
        mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, slot, 0, SlotActionType.PICKUP, mc.player);
    }
}
