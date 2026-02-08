package com.krystal.mixin;

import com.krystal.client.KrystalClient;
import com.krystal.modules.misc.FreeLook;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
    @Shadow @Final private MinecraftClient client;
    @Shadow private double cursorDeltaX;
    @Shadow private double cursorDeltaY;
    
    @Inject(method = "updateMouse", at = @At("HEAD"), cancellable = true)
    private void onUpdateMouse(double timeDelta, CallbackInfo ci) {
        if (KrystalClient.INSTANCE == null) return;
        FreeLook freeLook = (FreeLook) KrystalClient.INSTANCE.getModuleManager().getModule("FreeLook");
        if (freeLook != null && freeLook.isEnabled() && client.currentScreen == null) {
            freeLook.updateCamera((float)cursorDeltaX, (float)cursorDeltaY);
            cursorDeltaX = 0;
            cursorDeltaY = 0;
            ci.cancel();
        }
    }
}
