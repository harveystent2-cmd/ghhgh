package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import java.awt.Color;
import java.util.*;

public class PlayerTrails extends Module {
    public static int trailLength = 15;
    public static boolean trailFade = true;
    public static int trailR = 180, trailG = 80, trailB = 255;

    private final Map<Integer, LinkedList<double[]>> trails = new HashMap<>();
    private int tickCount = 0;

    public PlayerTrails() {
        super("Player Trails", "Trail lines behind players", Category.RENDER);
        this.color = new Color(180, 80, 255);
        this.alpha = 200;
    }

    @Override public boolean hasSettings() { return true; }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;

        tickCount++;
        if (tickCount % 2 != 0) return;

        Set<Integer> alive = new HashSet<>();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p != mc.player && mc.player.squaredDistanceTo(p) > 6400) continue;

            int id = p.getId();
            alive.add(id);
            LinkedList<double[]> positions = trails.computeIfAbsent(id, k -> new LinkedList<>());

            double[] last = positions.isEmpty() ? null : positions.getFirst();
            double x = p.getX(), y = p.getY() + 0.9, z = p.getZ();

            if (last == null || ((x - last[0]) * (x - last[0]) + (z - last[2]) * (z - last[2])) > 0.01) {
                positions.addFirst(new double[]{x, y, z});
                while (positions.size() > trailLength) positions.removeLast();
            }
        }
        trails.entrySet().removeIf(e -> !alive.contains(e.getKey()));
    }

    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.world == null || mc.player == null) return;
        if (trails.isEmpty()) return;

        Vec3d cam = context.camera().getPos();
        MatrixStack mat = context.matrixStack();
        mat.push();
        mat.translate(-cam.x, -cam.y, -cam.z);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        RenderSystem.lineWidth(3.0f);

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        Matrix4f m = mat.peek().getPositionMatrix();

        float r = trailR / 255f, g = trailG / 255f, b = trailB / 255f;
        boolean hasLines = false;

        for (LinkedList<double[]> positions : trails.values()) {
            if (positions.size() < 2) continue;
            for (int i = 0; i < positions.size() - 1; i++) {
                double[] p1 = positions.get(i);
                double[] p2 = positions.get(i + 1);
                float fade = trailFade ? (1f - (float) i / positions.size()) : 0.8f;
                float a = (alpha / 255f) * fade;
                if (a < 0.02f) continue;

                buf.vertex(m, (float) p1[0], (float) p1[1], (float) p1[2]).color(r, g, b, a);
                buf.vertex(m, (float) p2[0], (float) p2[1], (float) p2[2]).color(r, g, b, a * 0.7f);
                hasLines = true;
            }
        }

        if (hasLines) {
            BufferRenderer.drawWithGlobalProgram(buf.end());
        }

        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.lineWidth(1f);
        mat.pop();
    }

    @Override
    protected void onDisable() { trails.clear(); }
}
