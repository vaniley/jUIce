package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.widget.ButtonMotion;
import dev.juicemod.client.widget.WidgetVisuals;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractButton.class)
abstract class AbstractButtonMixin {
    @Unique private ButtonMotion juice$motion;
    @Unique private boolean juice$hasToggleValue;
    @Unique private Object juice$toggleValue;

    @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/components/AbstractButton;extractContents(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void juice$extract(AbstractButton widget, GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                               float gameDelta, Operation<Void> original) {
        JuiceConfig config = ConfigManager.current();
        if (!config.enabled() || !config.buttons().enabled() || config.intensity() == 0 || !widget.isActive()) {
            juice$clear();
            original.call(widget, graphics, mouseX, mouseY, gameDelta);
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (!client.isWindowActive()) {
            juice$clear();
            original.call(widget, graphics, mouseX, mouseY, gameDelta);
            return;
        }
        boolean hovered = widget.isHovered();
        boolean focused = widget.isFocused() && client.getLastInputType().isKeyboard();
        juice$observeToggle(widget, config);
        if (juice$motion == null && (hovered || focused)) {
            juice$motion = new ButtonMotion();
        }
        if (juice$motion == null) {
            original.call(widget, graphics, mouseX, mouseY, gameDelta);
            return;
        }

        long start = System.nanoTime();
        juice$motion.advance(widget, config, mouseX, mouseY, hovered, focused, client.mouseHandler.isLeftPressed(),
                start);
        boolean debug = config.debug() && (hovered || focused);
        if (!hovered && !focused && !debug && juice$motion.isAtRest()
                && !juice$motion.isShineCoolingDown(start, config.buttons())) {
            juice$motion = null;
            original.call(widget, graphics, mouseX, mouseY, gameDelta);
            return;
        }
        long elapsed = debug ? System.nanoTime() - start : 0;
        double toggleStrength = config.buttons().togglePulse() ? config.intensity() : 0;
        float scaleX = juice$motion.scaleX(toggleStrength);
        float scaleY = juice$motion.scaleY(toggleStrength);
        float x = juice$motion.x();
        float y = juice$motion.y();
        if (scaleX == 1 && scaleY == 1 && x == 0 && y == 0 && !debug) {
            original.call(widget, graphics, mouseX, mouseY, gameDelta);
            return;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        try {
            float centerX = widget.getX() + widget.getWidth() * 0.5f;
            float centerY = widget.getY() + widget.getHeight() * 0.5f;
            pose.translate(centerX + x, centerY + y).scale(scaleX, scaleY).translate(-centerX, -centerY);
            original.call(widget, graphics, mouseX, mouseY, gameDelta);
            if (debug) {
                WidgetVisuals.border(graphics, widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(),
                        0xFF76D7DE);
            }
        } finally {
            pose.popMatrix();
        }
        if (debug) {
            WidgetVisuals.debug(graphics, widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(), scaleY,
                    juice$motion.targetScale(), juice$motion.velocity(), elapsed);
        }
    }

    @Inject(method = "extractDefaultSprite", at = @At("HEAD"))
    private void juice$shadow(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        if (juice$motion == null) {
            return;
        }
        JuiceConfig config = ConfigManager.current();
        AbstractButton widget = (AbstractButton) (Object) this;
        double scale = juice$motion.scale(0);
        int alpha = WidgetVisuals.alpha(config.buttons().shadowOpacity() * widget.getAlpha()
                * Math.clamp((scale - 1) * 22, 0, 1));
        if (alpha != 0) {
            graphics.fill(widget.getX() + 1, widget.getY() + 1, widget.getRight() - 1, widget.getBottom() + 1,
                    alpha << 24);
        }
    }

    @Inject(method = "extractDefaultSprite", at = @At("RETURN"))
    private void juice$face(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        if (juice$motion == null) {
            return;
        }
        JuiceConfig config = ConfigManager.current();
        AbstractButton widget = (AbstractButton) (Object) this;
        float opacity = widget.getAlpha();
        WidgetVisuals.buttonFace(graphics, widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(),
                juice$motion.highlight() * opacity, juice$motion.focus() * opacity, juice$motion.shine(),
                config.extended().reducedMotion() ? 0 : config.buttons().shineOpacity() * config.intensity() * opacity);
    }

    @Inject(method = "onClick", at = @At("HEAD"))
    private void juice$mousePress(MouseButtonEvent event, boolean doubleClick, CallbackInfo callback) {
        juice$press(true);
    }

    @Inject(method = "keyPressed", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/components/AbstractButton;onPress(Lnet/minecraft/client/input/InputWithModifiers;)V"))
    private void juice$keyPress(KeyEvent event, CallbackInfoReturnable<Boolean> callback) {
        juice$press(false);
    }

    @Unique
    private void juice$press(boolean mouse) {
        JuiceConfig config = ConfigManager.current();
        if (!config.enabled() || !config.buttons().enabled() || config.intensity() == 0
                || config.extended().reducedMotion()
                || config.buttons().pressScale() == 1 && config.buttons().pressSink() == 0 && config.buttons().pressSquash() == 0) {
            return;
        }
        if (juice$motion == null) {
            juice$motion = new ButtonMotion();
        }
        juice$motion.press(System.nanoTime(), mouse);
    }

    @Unique
    private void juice$observeToggle(AbstractButton widget, JuiceConfig config) {
        if (!config.buttons().togglePulse() || config.extended().reducedMotion()) {
            juice$hasToggleValue = false;
            juice$toggleValue = null;
            return;
        }
        Object value;
        if (widget instanceof CycleButton<?> cycle) {
            value = cycle.getValue();
        } else if (widget instanceof Checkbox checkbox) {
            value = checkbox.selected();
        } else {
            return;
        }
        if (juice$hasToggleValue && !Objects.equals(juice$toggleValue, value)) {
            if (juice$motion == null) {
                juice$motion = new ButtonMotion();
            }
            juice$motion.toggle();
        }
        juice$hasToggleValue = true;
        juice$toggleValue = value;
    }

    @Unique
    private void juice$clear() {
        juice$motion = null;
        juice$hasToggleValue = false;
        juice$toggleValue = null;
    }
}
