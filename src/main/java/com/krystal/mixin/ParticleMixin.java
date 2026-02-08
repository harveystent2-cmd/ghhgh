package com.krystal.mixin;

import com.krystal.modules.misc.PVPTweaks;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleManager.class)
public class ParticleMixin {

    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true)
    private void onAddParticle(ParticleEffect parameters, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        if (!PVPTweaks.isActive || !PVPTweaks.noParticles) return;

        // Block explosion, hit, and smoke particles for cleaner PVP visuals
        if (parameters.getType() == ParticleTypes.EXPLOSION ||
            parameters.getType() == ParticleTypes.EXPLOSION_EMITTER ||
            parameters.getType() == ParticleTypes.LARGE_SMOKE ||
            parameters.getType() == ParticleTypes.CAMPFIRE_COSY_SMOKE ||
            parameters.getType() == ParticleTypes.CAMPFIRE_SIGNAL_SMOKE ||
            parameters.getType() == ParticleTypes.SMOKE ||
            parameters.getType() == ParticleTypes.SWEEP_ATTACK ||
            parameters.getType() == ParticleTypes.DAMAGE_INDICATOR ||
            parameters.getType() == ParticleTypes.CRIT ||
            parameters.getType() == ParticleTypes.ENCHANTED_HIT) {
            cir.setReturnValue(null);
        }
    }
}
