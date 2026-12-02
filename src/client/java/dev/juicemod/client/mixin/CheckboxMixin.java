package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.widget.WidgetVisuals;
import dev.juicemod.core.Easings;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Tween;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Checkbox.class)
abstract class CheckboxMixin {
    @Shadow @Final private static Identifier CHECKBOX_SPRITE;
    @Shadow @Final private static Identifier CHECKBOX_HIGHLIGHTED_SPRITE;
    @Shadow @Final private static Identifier CHECKBOX_SELECTED_SPRITE;
    @Shadow @Final private static Identifier CHECKBOX_SELECTED_HIGHLIGHTED_SPRITE;
    @Unique private FrameClock juice$checkClock;
    @Unique private Tween juice$checkFade;
    @Unique private boolean juice$previousSelection;
    @Unique private boolean juice$selectionKnown;

    @WrapOperation(method = "extractContents", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
    private void juice$check(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x,
                             int y, int width, int height, int color, Operation<Void> original) {
        Checkbox widget = (Checkbox) (Object) this;
        JuiceConfig config = ConfigManager.current();
        boolean selected = widget.selected();
        if (!config.enabled() || !config.buttons().enabled() || !config.buttons().togglePulse()
                || config.intensity() == 0 || !widget.isActive() || !Minecraft.getInstance().isWindowActive()) {
            juice$selectionKnown = false;
            juice$checkFade = null;
            original.call(graphics, pipeline, sprite, x, y, width, height, color);
            return;
        }
        if (juice$selectionKnown && selected != juice$previousSelection) {
            if (juice$checkFade == null) {
                juice$checkFade = new Tween(juice$previousSelection ? 1 : 0);
                juice$checkClock = new FrameClock();
            }
            juice$checkFade.retarget(selected ? 1 : 0, 0.135 * Math.max(0.01, Math.min(1, config.intensity())),
                    Easings.EASE_IN_OUT);
            juice$checkClock.reset();
        }
        juice$selectionKnown = true;
        juice$previousSelection = selected;
        if (juice$checkFade == null) {
            original.call(graphics, pipeline, sprite, x, y, width, height, color);
            return;
        }
        double progress = juice$checkFade.advance(juice$checkClock.step(System.nanoTime()) * config.speed());
        if (juice$checkFade.isAtRest()) {
            juice$checkFade = null;
            original.call(graphics, pipeline, sprite, x, y, width, height, color);
            return;
        }
        boolean focused = widget.isFocused();
        Identifier empty = focused ? CHECKBOX_HIGHLIGHTED_SPRITE : CHECKBOX_SPRITE;
        Identifier checked = focused ? CHECKBOX_SELECTED_HIGHLIGHTED_SPRITE : CHECKBOX_SELECTED_SPRITE;
        original.call(graphics, pipeline, empty, x, y, width, height, color);
        int overlayAlpha = (int) Math.round((color >>> 24) * Math.clamp(progress, 0, 1));
        if (overlayAlpha > 0) {
            graphics.blitSprite(pipeline, checked, x, y, width, height, (overlayAlpha << 24) | (color & 0x00FFFFFF));
        }
    }
}
