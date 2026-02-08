package com.krystal.mixin;

import com.krystal.gui.ClickGui;
import com.krystal.util.CacheProvider;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {

    protected TitleScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void onInit(CallbackInfo ci) {
        int x = this.width / 2 + 104;
        int y = this.height / 4 + 48;

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("Krystal"),
            button -> {
                // Only open GUI if cache is valid
                if (!CacheProvider.isStale()) {
                    this.client.setScreen(new ClickGui());
                }
            }
        ).dimensions(x, y, 100, 20).build());
    }
}
