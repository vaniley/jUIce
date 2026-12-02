package dev.juicemod.client.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.juicemod.client.widget.SliderImpactPresentation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
abstract class SliderImpactFocusMixin {
    @Shadow public abstract int getGuiScale();

    @Inject(method = "onFocus", at = @At("HEAD"))
    private void juice$focusImpact(boolean focused, CallbackInfo callback) {
        if (!focused) {
            SliderImpactPresentation.cancel();
        }
    }

    @Inject(method = "onIconified", at = @At("HEAD"))
    private void juice$minimizeImpact(boolean iconified, CallbackInfo callback) {
        if (iconified) {
            SliderImpactPresentation.cancel();
        }
    }

    @Inject(method = "onResize", at = @At("HEAD"))
    private void juice$resizeImpact(int width, int height, CallbackInfo callback) {
        SliderImpactPresentation.cancel();
    }

    @Inject(method = "setGuiScale", at = @At("HEAD"))
    private void juice$scaleImpact(int scale, CallbackInfo callback) {
        if (scale != getGuiScale()) {
            SliderImpactPresentation.cancel();
        }
    }
}
