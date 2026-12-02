package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.widget.SliderImpactGesture;
import dev.juicemod.client.widget.SliderImpactPresentation;
import dev.juicemod.client.widget.SliderMotion;
import dev.juicemod.client.widget.WidgetVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSliderButton.class)
abstract class AbstractSliderButtonMixin {
    @Shadow protected double value;
    @Shadow private boolean dragging;
    @Unique private SliderMotion juice$motion;
    @Unique private int juice$lastX;
    @Unique private int juice$lastWidth;
    @Unique private boolean juice$hasPosition;
    @Unique private boolean juice$activeFrame;
    @Unique private long juice$advanceNanos;
    @Unique private SliderImpactGesture juice$gesture;
    @Unique private long juice$dragGeneration;
    @Unique private int juice$gestureWidth;

    @Inject(method = "onClick", at = @At("RETURN"))
    private void juice$beginImpact(MouseButtonEvent event, boolean doubleClick, CallbackInfo callback) {
        AbstractSliderButton widget = (AbstractSliderButton) (Object) this;
        Minecraft client = Minecraft.getInstance();
        juice$dragGeneration = SliderImpactPresentation.generation();
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || !dragging || widget.getWidth() <= 8
                || !SliderImpactPresentation.enabled(ConfigManager.current(), client)) {
            juice$gesture = null;
            return;
        }
        if (juice$gesture == null) {
            juice$gesture = new SliderImpactGesture();
        }
        juice$gestureWidth = widget.getWidth();
        juice$gesture.begin(event.x(), value, System.nanoTime());
    }

    @Inject(method = "onDrag", at = @At("RETURN"))
    private void juice$dragImpact(MouseButtonEvent event, double deltaX, double deltaY, CallbackInfo callback) {
        if (juice$gesture == null) {
            return;
        }
        AbstractSliderButton widget = (AbstractSliderButton) (Object) this;
        Minecraft client = Minecraft.getInstance();
        JuiceConfig config = ConfigManager.current();
        if (juice$dragGeneration != SliderImpactPresentation.generation() || !dragging || !widget.isActive()
                || event.button() != InputConstants.MOUSE_BUTTON_LEFT || !SliderImpactPresentation.enabled(config, client)
                || widget.getWidth() != juice$gestureWidth) {
            juice$gesture = null;
            return;
        }
        long now = System.nanoTime();
        double force = juice$gesture.drag(event.x(), value, juice$gestureWidth - 8,
                config.sliders().impactSensitivity(), now);
        if (force != 0) {
            SliderImpactPresentation.trigger(client, config, force, now);
            if (juice$motion != null && !config.extended().reducedMotion()) {
                juice$motion.impact(force);
            }
        }
    }

    @Inject(method = "onRelease", at = @At("HEAD"))
    private void juice$endImpact(MouseButtonEvent event, CallbackInfo callback) {
        juice$gesture = null;
    }

    @WrapMethod(method = "extractWidgetRenderState")
    private void juice$wrapSlider(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta,
                                  Operation<Void> original) {
        JuiceConfig config = ConfigManager.current();
        AbstractSliderButton widget = (AbstractSliderButton) (Object) this;
        Minecraft client = Minecraft.getInstance();
        juice$activeFrame = false;
        if (!config.enabled() || !config.sliders().enabled() || config.intensity() == 0 || !widget.isActive()
                || !client.isWindowActive()) {
            juice$motion = null;
            juice$hasPosition = false;
            original.call(graphics, mouseX, mouseY, delta);
            return;
        }
        int widgetWidth = widget.getWidth();
        int trackX = (int) (value * (widgetWidth - 8));
        boolean sameTrack = juice$hasPosition && juice$lastWidth == widgetWidth;
        int previousX = sameTrack ? juice$lastX : trackX;
        if (!sameTrack) {
            juice$motion = null;
        }
        juice$lastX = trackX;
        juice$lastWidth = widgetWidth;
        juice$hasPosition = true;

        boolean held = dragging && widget.isFocused() && juice$dragGeneration == SliderImpactPresentation.generation();
        boolean focused = widget.isFocused() && client.getLastInputType().isKeyboard();
        boolean trackHovered = widget.isHovered() || focused;
        boolean handleHovered = widget.isHovered() && mouseX >= widget.getX() + trackX
                && mouseX < widget.getX() + trackX + 8;
        boolean debug = config.debug() && (widget.isHovered() || focused || held);
        boolean endpoint = value <= 0 || value >= 1;
        if (juice$motion == null) {
            boolean settle = !config.extended().reducedMotion() && config.sliders().settle()
                    && config.sliders().maxLag() > 0 && !endpoint && trackX != previousX;
            if (!held && !trackHovered && !settle && !debug) {
                original.call(graphics, mouseX, mouseY, delta);
                return;
            }
            juice$motion = new SliderMotion(settle ? previousX : trackX);
        }
        long start = System.nanoTime();
        juice$motion.advance(config, trackX, endpoint, held, handleHovered || focused, trackHovered, start);
        if (!held && !trackHovered && !debug && juice$motion.isAtRest()) {
            juice$motion = null;
            original.call(graphics, mouseX, mouseY, delta);
            return;
        }
        juice$advanceNanos = debug ? System.nanoTime() - start : 0;
        juice$activeFrame = true;

        float trackScale = juice$motion.trackScale();
        float trackBump = config.extended().reducedMotion() ? 0 : juice$motion.trackBump(config.intensity());
        if (trackScale == 1 && trackBump == 0) {
            try {
                original.call(graphics, mouseX, mouseY, delta);
            } finally {
                juice$activeFrame = false;
            }
            return;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        try {
            float centerX = widget.getX() + widgetWidth * 0.5f;
            float centerY = widget.getY() + widget.getHeight() * 0.5f;
            pose.translate(centerX + trackBump, centerY).scale(trackScale, trackScale).translate(-centerX, -centerY);
            original.call(graphics, mouseX, mouseY, delta);
        } finally {
            pose.popMatrix();
            juice$activeFrame = false;
        }
    }

    @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", ordinal = 0, target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
    private void juice$track(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x,
                             int y, int width, int height, int color, Operation<Void> original) {
        original.call(graphics, pipeline, sprite, x, y, width, height, color);
        if (!juice$activeFrame || juice$motion == null) {
            return;
        }
        JuiceConfig config = ConfigManager.current();
        AbstractSliderButton widget = (AbstractSliderButton) (Object) this;
        int tint = WidgetVisuals.white(config.sliders().trackHighlightOpacity() * config.intensity()
                * widget.getAlpha() * juice$motion.trackHighlight());
        if (tint != 0 && width > 2 && height > 2) {
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, tint);
        }
    }

    @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", ordinal = 1, target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
    private void juice$handle(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x,
                              int y, int width, int height, int color, Operation<Void> original) {
        if (!juice$activeFrame || juice$motion == null) {
            original.call(graphics, pipeline, sprite, x, y, width, height, color);
            return;
        }
        JuiceConfig config = ConfigManager.current();
        AbstractSliderButton widget = (AbstractSliderButton) (Object) this;
        Minecraft client = Minecraft.getInstance();
        boolean held = dragging && widget.isFocused() && juice$dragGeneration == SliderImpactPresentation.generation();
        boolean focused = widget.isFocused() && client.getLastInputType().isKeyboard();
        boolean debug = config.debug() && (widget.isHovered() || focused || held);
        boolean reduceMotion = config.extended().reducedMotion();
        float hoverScale = reduceMotion ? 1
                : (float) (1 + (config.sliders().hoverScale() - 1) * config.intensity() * juice$motion.highlight());
        float stretch = juice$motion.stretch();
        float impactSquash = reduceMotion ? 0 : juice$motion.impactSquash();
        float offset = juice$motion.offset();
        int tint = WidgetVisuals.white(config.sliders().highlightOpacity() * config.intensity() * widget.getAlpha()
                * juice$motion.highlight());
        if (hoverScale == 1 && stretch == 0 && impactSquash == 0 && offset == 0 && tint == 0 && !debug) {
            original.call(graphics, pipeline, sprite, x, y, width, height, color);
            return;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        try {
            float centerX = x + width * 0.5f;
            float centerY = y + height * 0.5f;
            float scaleX = Math.clamp(hoverScale * (1 + stretch) * (1 - 0.16f * impactSquash), 0.5f, 3.0f);
            float scaleY = Math.clamp(hoverScale * (1 - 0.6f * stretch) * (1 + 0.14f * impactSquash), 0.35f, 2.5f);
            pose.translate(centerX + offset, centerY).scale(scaleX, scaleY).translate(-centerX, -centerY);
            original.call(graphics, pipeline, sprite, x, y, width, height, color);
            if (tint != 0 && width > 2 && height > 2) {
                graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, tint);
            }
            if (debug) {
                WidgetVisuals.border(graphics, x, y, width, height, 0xFF76D7DE);
            }
        } finally {
            pose.popMatrix();
        }
        if (debug) {
            WidgetVisuals.debug(graphics, x, y, width, height, x + offset, x, juice$motion.velocity(),
                    juice$advanceNanos);
        }
    }
}
