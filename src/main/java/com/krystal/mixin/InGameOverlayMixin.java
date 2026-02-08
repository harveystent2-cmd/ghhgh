package com.krystal.mixin;

import com.krystal.modules.misc.PVPTweaks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayMixin {
    
    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true)
    private static void onRenderFire(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (PVPTweaks.isActive) {
            if (PVPTweaks.lowFire) {
                // Low fire: push fire down so only bottom shows
                matrices.push();
                int scaledH = MinecraftClient.getInstance().getWindow().getScaledHeight();
                matrices.translate(0, scaledH * 0.4f, 0);
            } else if (PVPTweaks.noFireOverlay) {
                ci.cancel();
            }
        }
    }
    
    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void onRenderFirePost(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (PVPTweaks.isActive && PVPTweaks.lowFire) {
            matrices.pop();
        }
    }
}