package com.krystal.mixin;

import com.krystal.client.KrystalClient;
import com.krystal.modules.misc.Freecam;
import com.krystal.modules.misc.FreeLook;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow protected abstract void setPos(double x, double y, double z);
    
    @Inject(method = "update", at = @At("TAIL"))
    private void onUpdate(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci) {
        if (KrystalClient.INSTANCE == null) return;
        
        // Freecam takes priority
        Freecam freecam = (Freecam) KrystalClient.INSTANCE.getModuleManager().getModule("Freecam");
        if (freecam != null && freecam.isEnabled()) {
            setPos(freecam.camX, freecam.camY, freecam.camZ);
            setRotation(freecam.camYaw, freecam.camPitch);
            return;
        }
        
        // FreeLook
        FreeLook freeLook = (FreeLook) KrystalClient.INSTANCE.getModuleManager().getModule("FreeLook");
        if (freeLook != null && freeLook.isEnabled()) {
            setRotation(freeLook.cameraYaw, freeLook.cameraPitch);
        }
    }
}
