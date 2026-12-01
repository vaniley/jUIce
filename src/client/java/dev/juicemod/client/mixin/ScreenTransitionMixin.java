package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.transition.ScreenArrival;
import dev.juicemod.client.transition.ScreenArrivalTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class ScreenTransitionMixin implements ScreenArrivalTarget {
    @Shadow @Final protected Minecraft minecraft;
    @Unique private ScreenArrival juice$arrival;

    @Override
    public void juice$setArrival(ScreenArrival arrival) {
        juice$arrival = arrival;
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
    private void juice$beginArrival(GuiGraphicsExtractor graphics, int x, int y, float delta, CallbackInfo callback) {
        if (juice$arrival != null) {
            JuiceConfig config = ConfigManager.current();
            if (!minecraft.isWindowActive() || !config.enabled() || config.intensity() == 0
                || !config.extended().transitions() || config.extended().reducedMotion()
                || !juice$arrival.beginFrame(System.nanoTime())) {
                juice$arrival = null;
            }
        }
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/components/Renderable;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void juice$liftWidget(Renderable widget, GuiGraphicsExtractor graphics, int x, int y, float delta,
                                 Operation<Void> original) {
        float offset = juice$arrival != null && (widget instanceof AbstractButton || widget instanceof AbstractSliderButton)
            ? juice$arrival.widgetOffset() : 0;
        if (offset == 0) {
            original.call(widget, graphics, x, y, delta);
            return;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        try {
            pose.translate(0, offset);
            original.call(widget, graphics, x, y, delta);
        } finally {
            pose.popMatrix();
        }
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;extractDeferredElements(IIF)V"))
    private void juice$finishArrival(GuiGraphicsExtractor graphics, int x, int y, float delta, CallbackInfo callback) {
        if (juice$arrival != null) {
            juice$arrival.finishFrame(graphics);
        }
    }
}
