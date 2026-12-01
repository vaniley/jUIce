package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.textfield.TextFieldMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.IMEPreeditOverlay;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(EditBox.class)
abstract class EditBoxMixin {
    @Shadow @Final private static WidgetSprites SPRITES;
    @Shadow private long focusedTime;
    @Shadow private boolean isEditable;
    @Shadow private IMEPreeditOverlay preeditOverlay;
    @Unique private TextFieldMotion juice$focus;

    @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/"
                    + "RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void juice$blendBorder(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite,
                                   int x, int y, int width, int height, Operation<Void> original) {
        JuiceConfig config = ConfigManager.current();
        EditBox field = (EditBox) (Object) this;
        boolean focused = field.isFocused();
        if (!juice$animate(config, field)) {
            juice$focus = null;
            original.call(graphics, pipeline, sprite, x, y, width, height);
            return;
        }
        if (juice$focus == null) {
            if (!focused) {
                original.call(graphics, pipeline, sprite, x, y, width, height);
                return;
            }
            juice$focus = new TextFieldMotion();
        }
        float progress = juice$focus.focus(config, focused, System.nanoTime());
        if (!focused && juice$focus.atRest()) {
            juice$focus = null;
        }
        if ((focused && progress >= 1F - 1F / 255) || (!focused && progress <= 1F / 255)) {
            original.call(graphics, pipeline, sprite, x, y, width, height);
            return;
        }
        original.call(graphics, pipeline, SPRITES.get(field.isActive(), false), x, y, width, height);
        if (progress > 1F / 255) {
            graphics.blitSprite(pipeline, SPRITES.get(field.isActive(), true), x, y, width, height, progress);
        }
    }

    @ModifyArg(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/components/TextCursorUtils;extractInsertCursor("
                    + "Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V"), index = 3)
    private int juice$insertCaretColor(int color) {
        return juice$caretColor(color);
    }

    @ModifyArg(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/components/TextCursorUtils;extractAppendCursor("
                    + "Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIIZ)V"), index = 4)
    private int juice$appendCaretColor(int color) {
        return juice$caretColor(color);
    }

    @Unique
    private int juice$caretColor(int color) {
        JuiceConfig config = ConfigManager.current();
        EditBox field = (EditBox) (Object) this;
        if (preeditOverlay != null || config.extended().reducedMotion() || !juice$animate(config, field)) {
            return color;
        }
        return TextFieldMotion.caretColor(config, color, Util.getMillis() - focusedTime);
    }

    @Unique
    private boolean juice$animate(JuiceConfig config, EditBox field) {
        return config.enabled() && config.extended().textFields() && config.intensity() > 0
                && field.isActive() && isEditable && Minecraft.getInstance().isWindowActive();
    }
}
