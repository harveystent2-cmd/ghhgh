package com.krystal.mixin;

import com.krystal.modules.render.SoundESP;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundSystem.class)
public class SoundMixin {

    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V", at = @At("HEAD"))
    private void onPlay(SoundInstance sound, CallbackInfo ci) {
        if (!SoundESP.isActive) return;
        String id = sound.getId().toString();
        double x = sound.getX();
        double y = sound.getY();
        double z = sound.getZ();

        if (id.contains("step") || id.contains("footstep")) {
            SoundESP.addSound(x, y, z, 0);
        } else if (id.contains("explosion") || id.contains("generic.explode")) {
            SoundESP.addSound(x, y, z, 1);
        } else if (id.contains("chest") || id.contains("open") || id.contains("shulker")) {
            SoundESP.addSound(x, y, z, 2);
        }
    }
}
