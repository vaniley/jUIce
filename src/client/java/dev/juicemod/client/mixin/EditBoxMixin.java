package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.textfield.TextFieldMotion;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.IMEPreeditOverlay;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EditBox.class)
abstract class EditBoxMixin {
    @Shadow @Final private static WidgetSprites SPRITES;
    @Shadow private String value;
    @Shadow private int displayPos;
    @Shadow private int cursorPos;
    @Shadow private int highlightPos;
    @Shadow private long focusedTime;
    @Shadow private boolean isEditable;
    @Shadow private IMEPreeditOverlay preeditOverlay;
    @Unique private TextFieldMotion juice$motion;
    @Unique private boolean juice$frameActive;

    @Inject(method = "onClick", at = @At("HEAD"))
    private void juice$onClickField(MouseButtonEvent event, boolean doubleClick, CallbackInfo callback) {
        JuiceConfig config = ConfigManager.current();
        EditBox field = (EditBox) (Object) this;
        if (event.button() == 0 && juice$animate(config, field)) {
            juice$ensureMotion().onPress(config, System.nanoTime());
        }
    }

    @WrapMethod(method = "insertText")
    private void juice$onInsertText(String text, Operation<Void> original) {
        String before = value;
        int preStart = Math.min(cursorPos, highlightPos);
        int preEnd = Math.max(cursorPos, highlightPos);
        original.call(text);
        JuiceConfig config = ConfigManager.current();
        EditBox field = (EditBox) (Object) this;
        if (!Objects.equals(before, value) && juice$animate(config, field)) {
            int inserted = Math.max(0, cursorPos - preStart);
            int removed = Math.max(0, preEnd - preStart);
            long now = System.nanoTime();
            if (inserted > 0) {
                juice$ensureMotion().onInsert(config, preStart, removed, inserted, value, now);
            } else if (removed > 0) {
                juice$ensureMotion().onDelete(config, preStart, removed, value, now);
            }
        }
    }

    @WrapMethod(method = "deleteCharsToPos")
    private void juice$onDeleteChars(int pos, Operation<Void> original) {
        if (highlightPos != cursorPos) {
            original.call(pos);
            return;
        }
        String before = value;
        int start = Math.min(pos, cursorPos);
        int end = Math.max(pos, cursorPos);
        original.call(pos);
        JuiceConfig config = ConfigManager.current();
        EditBox field = (EditBox) (Object) this;
        if (!Objects.equals(before, value) && end > start && juice$animate(config, field)) {
            juice$ensureMotion().onDelete(config, start, end - start, value, System.nanoTime());
        }
    }

    @WrapMethod(method = "extractWidgetRenderState")
    private void juice$wrapField(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta,
                                 Operation<Void> original) {
        JuiceConfig config = ConfigManager.current();
        EditBox field = (EditBox) (Object) this;
        if (!juice$animate(config, field)) {
            juice$motion = null;
            juice$frameActive = false;
            original.call(graphics, mouseX, mouseY, delta);
            return;
        }
        if (juice$motion == null) {
            juice$frameActive = false;
            if (!field.isFocused()) {
                original.call(graphics, mouseX, mouseY, delta);
                return;
            }
            juice$motion = new TextFieldMotion();
        }
        juice$motion.advance(config, value, System.nanoTime());
        juice$frameActive = true;
        float shakeX = juice$motion.shakeX();
        float shakeY = juice$motion.shakeY();
        try {
            if (shakeX == 0 && shakeY == 0) {
                original.call(graphics, mouseX, mouseY, delta);
            } else {
                Matrix3x2fStack pose = graphics.pose().pushMatrix();
                try {
                    pose.translate(shakeX, shakeY);
                    original.call(graphics, mouseX, mouseY, delta);
                } finally {
                    pose.popMatrix();
                }
            }
        } finally {
            juice$frameActive = false;
            if (!field.isFocused() && juice$motion != null && juice$motion.atRest()) {
                juice$motion = null;
            }
        }
    }

    @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/"
                    + "RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void juice$blendBorder(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite,
                                   int x, int y, int width, int height, Operation<Void> original) {
        if (!juice$frameActive || juice$motion == null) {
            original.call(graphics, pipeline, sprite, x, y, width, height);
            return;
        }
        JuiceConfig config = ConfigManager.current();
        EditBox field = (EditBox) (Object) this;
        boolean focused = field.isFocused();
        float progress = juice$motion.focus(config, focused, System.nanoTime());
        if ((focused && progress >= 1F - 1F / 255) || (!focused && progress <= 1F / 255)) {
            original.call(graphics, pipeline, sprite, x, y, width, height);
            return;
        }
        original.call(graphics, pipeline, SPRITES.get(field.isActive(), false), x, y, width, height);
        if (progress > 1F / 255) {
            graphics.blitSprite(pipeline, SPRITES.get(field.isActive(), true), x, y, width, height, progress);
        }
    }

    @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", ordinal = 0, target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;"
                    + "Lnet/minecraft/util/FormattedCharSequence;IIIZ)V"))
    private void juice$textBeforeCursor(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence sequence,
                                        int x, int y, int color, boolean shadow, Operation<Void> original) {
        juice$renderAnimatedText(graphics, font, sequence, displayPos, x, y, color, shadow, original);
    }

    @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", ordinal = 1, target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;"
                    + "Lnet/minecraft/util/FormattedCharSequence;IIIZ)V"))
    private void juice$textAfterCursor(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence sequence,
                                       int x, int y, int color, boolean shadow, Operation<Void> original) {
        juice$renderAnimatedText(graphics, font, sequence, cursorPos, x, y, color, shadow, original);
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
    private void juice$renderAnimatedText(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence sequence,
                                          int baseIndex, int x, int y, int color, boolean shadow,
                                          Operation<Void> original) {
        if (!juice$frameActive || juice$motion == null || !juice$motion.hasGlyphAnimations()) {
            original.call(graphics, font, sequence, x, y, color, shadow);
            return;
        }
        List<RenderedGlyph> glyphs = new ArrayList<>();
        int[] offset = {0};
        boolean[] hasAnimated = {false};
        sequence.accept((sinkIndex, style, codePoint) -> {
            if (sinkIndex > offset[0]) {
                offset[0] = sinkIndex;
            }
            int valueIndex = baseIndex + offset[0];
            TextFieldMotion.Glyph anim = juice$motion.glyphAt(valueIndex);
            if (anim != null) {
                hasAnimated[0] = true;
            }
            glyphs.add(new RenderedGlyph(style, codePoint, anim));
            offset[0] += Character.charCount(codePoint);
            return true;
        });
        if (!hasAnimated[0] || glyphs.isEmpty()) {
            original.call(graphics, font, sequence, x, y, color, shadow);
            return;
        }
        EditBox field = (EditBox) (Object) this;
        int pad = field.isBordered() ? 1 : 0;
        graphics.enableScissor(field.getX() + pad, field.getY() + pad, field.getRight() - pad, field.getBottom() - pad);
        try {
            int runStart = 0;
            int count = glyphs.size();
            for (int i = 0; i <= count; i++) {
                boolean animated = i < count && glyphs.get(i).animation() != null;
                if (i == count || animated) {
                    if (i > runStart) {
                        int runX = x + (runStart == 0 ? 0 : font.width(juice$slice(glyphs, 0, runStart)));
                        original.call(graphics, font, juice$slice(glyphs, runStart, i), runX, y, color, shadow);
                    }
                    if (animated) {
                        RenderedGlyph glyph = glyphs.get(i);
                        TextFieldMotion.Glyph anim = glyph.animation();
                        int alpha = Math.clamp(Math.round((color >>> 24) * anim.alpha()), 0, 255);
                        if (alpha > 0) {
                            int glyphX = x + (i == 0 ? 0 : font.width(juice$slice(glyphs, 0, i)));
                            int glyphColor = (alpha << 24) | (color & 0x00FFFFFF);
                            Matrix3x2fStack pose = graphics.pose().pushMatrix();
                            try {
                                pose.translate(0, anim.offsetY());
                                original.call(graphics, font,
                                        FormattedCharSequence.codepoint(glyph.codePoint(), glyph.style()),
                                        glyphX, y, glyphColor, shadow);
                            } finally {
                                pose.popMatrix();
                            }
                        }
                    }
                    runStart = i + 1;
                }
            }
        } finally {
            graphics.disableScissor();
        }
    }

    @Unique
    private static FormattedCharSequence juice$slice(List<RenderedGlyph> glyphs, int from, int to) {
        return sink -> {
            for (int i = from; i < to; i++) {
                RenderedGlyph g = glyphs.get(i);
                if (!sink.accept(i, g.style(), g.codePoint())) {
                    return false;
                }
            }
            return true;
        };
    }

    @Unique
    private TextFieldMotion juice$ensureMotion() {
        if (juice$motion == null) {
            juice$motion = new TextFieldMotion();
        }
        return juice$motion;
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

    @Unique
    private record RenderedGlyph(Style style, int codePoint, TextFieldMotion.Glyph animation) {}
}
