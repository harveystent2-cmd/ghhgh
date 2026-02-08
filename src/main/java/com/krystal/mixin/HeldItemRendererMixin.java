package com.krystal.mixin;

import com.krystal.modules.render.HandView;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void onRenderFirstPerson(AbstractClientPlayerEntity player, float tickDelta, float pitch,
                                      Hand hand, float swingProgress, ItemStack item, float equipProgress,
                                      MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                                      int light, CallbackInfo ci) {
        if (!HandView.isActive) return;
        if (matrices == null) return;
        if (hand != Hand.MAIN_HAND) return; // Main hand only
        matrices.push();
        matrices.translate(HandView.posX, HandView.posY, HandView.posZ);
        matrices.scale(HandView.scaleX, HandView.scaleY, HandView.scaleZ);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void afterRenderFirstPerson(AbstractClientPlayerEntity player, float tickDelta, float pitch,
                                         Hand hand, float swingProgress, ItemStack item, float equipProgress,
                                         MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                                         int light, CallbackInfo ci) {
        if (!HandView.isActive) return;
        if (matrices == null) return;
        if (hand != Hand.MAIN_HAND) return; // Main hand only
        matrices.pop();
    }
}
