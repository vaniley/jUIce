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
    @Shadow public int width;
    @Shadow public int height;
    @Unique private ScreenArrival juice$arrival;
    @Unique private dev.juicemod.client.transition.ContainerArrival juice$containerArrival;

    @Override
    public void juice$setContainerArrival(dev.juicemod.client.transition.ContainerArrival arrival) {
        this.juice$containerArrival = arrival;
    }

    @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "extractRenderStateWithTooltipAndSubtitles")
    private void juice$wrapContainerArrival(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta,
                                            Operation<Void> original) {
        if (juice$containerArrival == null) {
            original.call(graphics, mouseX, mouseY, delta);
            return;
        }
        juice$containerArrival.advance(System.nanoTime(), ConfigManager.current());
        if (juice$containerArrival.isDone()) {
            juice$containerArrival = null;
            original.call(graphics, mouseX, mouseY, delta);
            return;
        }
        float centerX = width * 0.5f;
        float centerY = height * 0.5f;
        float scale = juice$containerArrival.scale();
        float offsetY = juice$containerArrival.offsetY();
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(centerX, centerY + offsetY);
            graphics.pose().scale(scale, scale);
            graphics.pose().translate(-centerX, -centerY);
            original.call(graphics, mouseX, mouseY, delta);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "extractTransparentBackground")
    private void juice$keepTransparentDimFullscreen(GuiGraphicsExtractor graphics, Operation<Void> original) {
        if (juice$containerArrival == null || juice$containerArrival.isDone()) {
            original.call(graphics);
            return;
        }
        float centerX = width * 0.5f;
        float centerY = height * 0.5f;
        float invScale = 1f / Math.max(0.5f, juice$containerArrival.scale());
        float offsetY = juice$containerArrival.offsetY();
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(centerX, centerY);
            graphics.pose().scale(invScale, invScale);
            graphics.pose().translate(-centerX, -(centerY + offsetY));
            original.call(graphics);
        } finally {
            graphics.pose().popMatrix();
        }
    }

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
