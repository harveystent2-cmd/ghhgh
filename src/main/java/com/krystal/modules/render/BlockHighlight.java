package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import java.awt.Color;

public class BlockHighlight extends Module {
    public static boolean isActive = false;
    public static boolean rainbow = true;
    public static int hlR = 0, hlG = 255, hlB = 200;

    public BlockHighlight() {
        super("Block High", "Custom block selection highlight", Category.RENDER);
        this.color = new Color(0, 255, 200);
    }

    @Override public boolean hasSettings() { return true; }
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; }

    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.world == null) return;
        if (mc.crosshairTarget == null || mc.crosshairTarget.getType() != HitResult.Type.BLOCK) return;

        BlockPos pos = ((BlockHitResult) mc.crosshairTarget).getBlockPos();
        Box box = new Box(pos).expand(0.002);

        Color c;
        if (rainbow) {
            float hue = (System.currentTimeMillis() % 3000) / 3000f;
            c = Color.getHSBColor(hue, 0.8f, 1f);
        } else {
            c = new Color(hlR, hlG, hlB);
        }

        RenderUtils.drawGlowOutline(context, box, c);
    }
}
