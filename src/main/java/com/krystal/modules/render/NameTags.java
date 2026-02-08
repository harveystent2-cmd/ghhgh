package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.modules.combat.TotemCounter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import java.awt.Color;
import java.util.*;

public class NameTags extends Module {
    public static boolean isActive = false;
    public static boolean showHealth = true;
    public static boolean showArmor = true;
    public static boolean showDistance = true;
    public static boolean showPops = true;
    public static boolean showItems = true; // Show dropped item nametags when crouched
    public static float nameScale = 2.5f;

    public NameTags() {
        super("Name Tags", "Enhanced nametags with health & armor", Category.RENDER);
        this.color = new Color(255, 255, 100);
    }

    @Override public boolean hasSettings() { return true; }
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; }

    public static List<PlayerData> getPlayerData() {
        List<PlayerData> data = new ArrayList<>();
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return data;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            if (mc.player.squaredDistanceTo(p) > 40000) continue;
            PlayerData pd = new PlayerData();
            pd.player = p;
            pd.name = p.getName().getString();
            pd.health = p.getHealth();
            pd.maxHealth = p.getMaxHealth();
            pd.absorption = p.getAbsorptionAmount();
            pd.distance = (float) Math.sqrt(mc.player.squaredDistanceTo(p));
            pd.pops = TotemCounter.getPops(pd.name);
            pd.armor = new ItemStack[4];
            for (int i = 0; i < 4; i++) pd.armor[i] = p.getInventory().getArmorStack(3 - i);
            pd.heldItem = p.getMainHandStack();
            pd.offhandItem = p.getOffHandStack();
            data.add(pd);
        }
        return data;
    }

    public static List<ItemData> getItemData() {
        List<ItemData> data = new ArrayList<>();
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return data;
        if (!showItems || !mc.player.isSneaking()) return data;
        for (var e : mc.world.getEntities()) {
            if (!(e instanceof ItemEntity item)) continue;
            if (mc.player.squaredDistanceTo(item) > 2500) continue; // 50 blocks
            ItemData id = new ItemData();
            id.entity = item;
            id.stack = item.getStack();
            id.name = id.stack.getName().getString();
            id.count = id.stack.getCount();
            id.distance = (float) Math.sqrt(mc.player.squaredDistanceTo(item));
            data.add(id);
        }
        return data;
    }

    public static class PlayerData {
        public PlayerEntity player;
        public String name;
        public float health, maxHealth, absorption, distance;
        public int pops;
        public ItemStack[] armor;
        public ItemStack heldItem, offhandItem;
    }

    public static class ItemData {
        public ItemEntity entity;
        public ItemStack stack;
        public String name;
        public int count;
        public float distance;
    }
}
