package com.krystal.modules.render;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.*;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos;
import org.joml.Matrix4f;
import java.awt.Color;

public class ProjectilePath extends Module {
    public static boolean isActive = false;

    public ProjectilePath() {
        super("Projectile", "Shows throw trajectory", Category.RENDER);
        this.color = new Color(100, 255, 100);
    }

    @Override public boolean hasSettings() { return false; }
    @Override protected void onEnable() { isActive = true; }
    @Override protected void onDisable() { isActive = false; }

    @Override
    public void onRender(WorldRenderContext context) {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null || mc.world == null) return;

        ItemStack held = mc.player.getMainHandStack();
        if (!isThrowable(held)) return;

        float velocity = getVelocity(held);
        float gravity = getGravity(held);

        Vec3d pos = mc.player.getEyePos();
        float yaw = (float) Math.toRadians(-mc.player.getYaw());
        float pitch = (float) Math.toRadians(-mc.player.getPitch());

        double vx = Math.sin(yaw) * Math.cos(pitch) * velocity;
        double vy = Math.sin(pitch) * velocity;
        double vz = Math.cos(yaw) * Math.cos(pitch) * velocity;

        Vec3d cam = context.camera().getPos();
        MatrixStack mat = context.matrixStack();
        mat.push();
        mat.translate(-cam.x, -cam.y, -cam.z);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        RenderSystem.lineWidth(2.0f);

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        Matrix4f m = mat.peek().getPositionMatrix();

        double px = pos.x, py = pos.y, pz = pos.z;
        for (int i = 0; i < 80; i++) {
            double nx = px + vx * 0.1;
            double ny = py + vy * 0.1;
            double nz = pz + vz * 0.1;
            vy -= gravity * 0.1;

            float prog = i / 80f;
            float r = 1f, g = 1f - prog * 0.5f, b = 0.3f;
            buf.vertex(m, (float) px, (float) py, (float) pz).color(r, g, b, 1f - prog * 0.7f);
            buf.vertex(m, (float) nx, (float) ny, (float) nz).color(r, g, b, 1f - prog * 0.7f);

            px = nx; py = ny; pz = nz;
            if (!mc.world.getBlockState(BlockPos.ofFloored(px, py, pz)).isAir()) break;
        }

        BufferRenderer.drawWithGlobalProgram(buf.end());
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.lineWidth(1f);
        mat.pop();
    }

    private boolean isThrowable(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String name = stack.getItem().toString().toLowerCase();
        return name.contains("ender_pearl") || name.contains("snowball") ||
               name.contains("egg") || name.contains("experience_bottle") ||
               name.contains("potion") || name.contains("trident") ||
               name.contains("bow") || name.contains("crossbow");
    }

    private float getVelocity(ItemStack stack) {
        String name = stack.getItem().toString().toLowerCase();
        if (name.contains("bow") || name.contains("crossbow")) return 3.0f;
        if (name.contains("trident")) return 2.5f;
        if (name.contains("experience_bottle")) return 0.7f;
        return 1.5f;
    }

    private float getGravity(ItemStack stack) {
        String name = stack.getItem().toString().toLowerCase();
        if (name.contains("bow") || name.contains("crossbow")) return 0.5f;
        if (name.contains("trident")) return 0.5f;
        if (name.contains("experience_bottle")) return 1.2f;
        return 0.6f;
    }
}
