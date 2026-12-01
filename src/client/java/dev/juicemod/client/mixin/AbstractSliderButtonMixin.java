package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.widget.SliderMotion;
import dev.juicemod.client.widget.WidgetVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractSliderButton.class)
abstract class AbstractSliderButtonMixin {
    @Shadow protected double value;
    @Shadow private boolean dragging;
    @Unique private SliderMotion juice$motion;
    @Unique private int juice$lastX;
    @Unique private int juice$lastWidth;
    @Unique private boolean juice$hasPosition;

    @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", ordinal = 1, target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
    private void juice$handle(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x,
                              int y, int width, int height, int color, Operation<Void> original,
                              @Local(argsOnly = true, ordinal = 0) int mouseX) {
        JuiceConfig config = ConfigManager.current();
        AbstractSliderButton widget = (AbstractSliderButton) (Object) this;
        Minecraft client = Minecraft.getInstance();
        if (!config.enabled() || !config.sliders().enabled() || config.intensity() == 0 || !widget.isActive()
                || !client.isWindowActive()) {
            juice$motion = null;
            juice$hasPosition = false;
            original.call(graphics, pipeline, sprite, x, y, width, height, color);
            return;
        }
        boolean held = dragging && client.mouseHandler.isLeftPressed();
        boolean focused = widget.isFocused() && client.getLastInputType().isKeyboard();
        boolean hovered = widget.isHovered() && mouseX >= x && mouseX < x + width;
        int previousX = juice$hasPosition && juice$lastWidth == widget.getWidth() ? juice$lastX : x;
        juice$lastX = x;
        juice$lastWidth = widget.getWidth();
        juice$hasPosition = true;
        boolean debug = config.debug() && (widget.isHovered() || focused || held);
        boolean endpoint = value <= 0 || value >= 1;
        if (juice$motion == null) {
            boolean settle = !config.extended().reducedMotion() && config.sliders().settle() && !endpoint && x != previousX && Math.abs(x - previousX) <= 2;
            if (!held && !hovered && !focused && !settle && !debug) {
                original.call(graphics, pipeline, sprite, x, y, width, height, color);
                return;
            }
            juice$motion = new SliderMotion(settle ? previousX : x);
        }
        long start = System.nanoTime();
        juice$motion.advance(config, x, endpoint, held, hovered || focused, start);
        long elapsed = debug ? System.nanoTime() - start : 0;
        float hoverScale = config.extended().reducedMotion() ? 1
                : (float) (1 + (config.sliders().hoverScale() - 1) * config.intensity() * juice$motion.highlight());
        float stretch = juice$motion.stretch();
        float offset = juice$motion.offset();
        int tint = WidgetVisuals.white(config.sliders().highlightOpacity() * config.intensity() * widget.getAlpha()
                * juice$motion.highlight());
        if (hoverScale == 1 && stretch == 0 && offset == 0 && tint == 0 && !debug) {
            original.call(graphics, pipeline, sprite, x, y, width, height, color);
            return;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        try {
            float centerX = x + width * 0.5f;
            float centerY = y + height * 0.5f;
            pose.translate(centerX + offset, centerY).scale(hoverScale * (1 + stretch), hoverScale * (1 - 0.6f * stretch))
                    .translate(-centerX, -centerY);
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
            WidgetVisuals.debug(graphics, x, y, width, height, x + offset, x, juice$motion.velocity(), elapsed);
        }
    }
}
