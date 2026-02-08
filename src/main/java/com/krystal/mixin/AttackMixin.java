package com.krystal.mixin;

import com.krystal.modules.render.CustomCrosshair;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class AttackMixin {

    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    private void onAttack(PlayerEntity player, Entity target, CallbackInfo ci) {
        // Skip attacks on fake player ghost
        if (target.getId() == -1337) {
            ci.cancel();
            return;
        }

        if (!CustomCrosshair.isActive) return;

        CustomCrosshair.onHit();

        // Check if this hit kills the entity
        if (target instanceof LivingEntity living) {
            if (living.getHealth() <= 0) {
                CustomCrosshair.onKill();
            }
        }
    }
}
