package com.krystal.modules.combat;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.render.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import java.awt.Color;

public class HitboxExpander extends Module {
    public static boolean isActive = false;
    public static float expandSize = 1.0f; // 1.0 = normal, 5.0 = 5x
    public static boolean showHitbox = true;

    public HitboxExpander() {
        super("Hitbox", "Expands player hitboxes", Category.COMBAT);
        this.color = new Color(255, 200, 50);
    }

    @Override public boolean hasSettings() { return true; }
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; }

    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled() || !showHitbox) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;

        float tickDelta = context.tickCounter().getTickDelta(true);

        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            if (mc.player.squaredDistanceTo(p) > 2500) continue;

            double px = p.prevX + (p.getX() - p.prevX) * tickDelta;
            double py = p.prevY + (p.getY() - p.prevY) * tickDelta;
            double pz = p.prevZ + (p.getZ() - p.prevZ) * tickDelta;

            float w = 0.3f * expandSize;
            float h = 1.8f * (0.5f + expandSize * 0.5f);
            Box hitbox = new Box(px - w, py, pz - w, px + w, py + h, pz + w);

            Color c = new Color(255, 200, 50, 60);
            RenderUtils.drawBox(context, hitbox, c);
            RenderUtils.drawOutline(context, hitbox, new Color(255, 200, 50));
        }
    }
}
