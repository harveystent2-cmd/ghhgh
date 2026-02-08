package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.*;
import net.minecraft.util.math.Box;
import java.awt.Color;

public class LootBeam extends Module {
    public static boolean isActive = false;
    public static boolean rareOnly = false;

    public LootBeam() {
        super("Loot Beam", "Light beams on dropped items", Category.RENDER);
        this.color = new Color(255, 215, 0);
    }

    @Override public boolean hasSettings() { return true; }
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; }

    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;

        float tickDelta = context.tickCounter().getTickDelta(true);

        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof ItemEntity ie)) continue;
            if (mc.player.squaredDistanceTo(e) > 2500) continue;

            ItemStack stack = ie.getStack();
            int tier = getItemTier(stack);
            if (rareOnly && tier < 2) continue;

            double x = e.prevX + (e.getX() - e.prevX) * tickDelta;
            double y = e.prevY + (e.getY() - e.prevY) * tickDelta;
            double z = e.prevZ + (e.getZ() - e.prevZ) * tickDelta;

            Color c;
            int beamAlpha;
            float beamWidth;
            switch (tier) {
                case 3: c = new Color(255, 50, 255); beamAlpha = 50; beamWidth = 0.15f; break; // Epic
                case 2: c = new Color(255, 215, 0); beamAlpha = 40; beamWidth = 0.1f; break; // Rare
                case 1: c = new Color(100, 200, 255); beamAlpha = 30; beamWidth = 0.07f; break; // Uncommon
                default: c = new Color(200, 200, 200); beamAlpha = 20; beamWidth = 0.05f; break; // Common
            }

            // Beam
            Box beam = new Box(x - beamWidth, y, z - beamWidth, x + beamWidth, y + 5 + tier * 2, z + beamWidth);
            RenderUtils.drawBox(context, beam, new Color(c.getRed(), c.getGreen(), c.getBlue(), beamAlpha));

            // Base glow
            Box base = new Box(x - 0.4, y, z - 0.4, x + 0.4, y + 0.05, z + 0.4);
            RenderUtils.drawBox(context, base, new Color(c.getRed(), c.getGreen(), c.getBlue(), beamAlpha + 20));
        }
    }

    private int getItemTier(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        String name = stack.getItem().toString().toLowerCase();
        if (name.contains("netherite") || name.contains("elytra") || name.contains("totem") || name.contains("enchanted_golden_apple") || name.contains("beacon") || name.contains("nether_star")) return 3;
        if (name.contains("diamond") || name.contains("emerald") || name.contains("golden_apple") || name.contains("trident")) return 2;
        if (name.contains("iron") || name.contains("gold") || name.contains("ender_pearl") || name.contains("experience_bottle")) return 1;
        return 0;
    }
}
