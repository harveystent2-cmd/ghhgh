package com.krystal.modules.combat;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.screen.slot.SlotActionType;
import java.awt.Color;

public class AutoArmor extends Module {
    private int delay = 0;
    public int equipDelay = 2;

    public AutoArmor() {
        super("Auto Armor", "Auto-equips best armor", Category.COMBAT);
        this.color = new Color(150, 150, 255);
    }

    @Override public boolean hasSettings() { return true; }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;
        if (delay > 0) { delay--; return; }

        for (int armorSlot = 0; armorSlot < 4; armorSlot++) {
            EquipmentSlot slot = getEquipmentSlot(armorSlot);
            ItemStack current = mc.player.getInventory().getArmorStack(armorSlot);

            int bestSlot = -1;
            int bestValue = getArmorValue(current, slot);

            for (int i = 0; i < 36; i++) {
                ItemStack stack = mc.player.getInventory().getStack(i);
                if (stack.isEmpty()) continue;
                if (!isArmorForSlot(stack.getItem(), slot)) continue;
                int value = getArmorValue(stack, slot);
                if (value > bestValue) {
                    bestValue = value;
                    bestSlot = i;
                }
            }

            if (bestSlot != -1) {
                int invSlot = bestSlot < 9 ? bestSlot + 36 : bestSlot;
                mc.interactionManager.clickSlot(
                    mc.player.currentScreenHandler.syncId,
                    invSlot, 0, SlotActionType.QUICK_MOVE, mc.player
                );
                delay = equipDelay;
                return;
            }
        }
    }

    private EquipmentSlot getEquipmentSlot(int armorSlot) {
        return switch (armorSlot) {
            case 0 -> EquipmentSlot.FEET;
            case 1 -> EquipmentSlot.LEGS;
            case 2 -> EquipmentSlot.CHEST;
            case 3 -> EquipmentSlot.HEAD;
            default -> EquipmentSlot.CHEST;
        };
    }

    private boolean isArmorForSlot(Item item, EquipmentSlot slot) {
        if (!(item instanceof ArmorItem)) return false;
        // Use registry name to determine slot
        String name = item.toString().toLowerCase();
        return switch (slot) {
            case HEAD -> name.contains("helmet") || name.contains("cap");
            case CHEST -> name.contains("chestplate") || name.contains("tunic");
            case LEGS -> name.contains("leggings") || name.contains("pants");
            case FEET -> name.contains("boots");
            default -> false;
        };
    }

    private int getArmorValue(ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty()) return -1;
        Item item = stack.getItem();
        if (!(item instanceof ArmorItem)) return -1;
        // Rank by material tier using registry name
        String name = item.toString().toLowerCase();
        int base = 0;
        if (name.contains("netherite")) base = 100;
        else if (name.contains("diamond")) base = 80;
        else if (name.contains("iron")) base = 40;
        else if (name.contains("chainmail") || name.contains("chain")) base = 30;
        else if (name.contains("gold")) base = 20;
        else if (name.contains("leather")) base = 10;
        else base = 5;
        return base;
    }
}
