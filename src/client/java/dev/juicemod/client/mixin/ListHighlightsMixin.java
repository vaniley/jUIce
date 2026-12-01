package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.list.ListHighlight;
import dev.juicemod.client.list.ListScrollAccess;
import dev.juicemod.client.widget.WidgetVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.layouts.LayoutElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
abstract class ListHighlightsMixin {
    @Unique private ListHighlight juice$highlight;
    @Unique private double juice$highlightStrength;
    @Unique private boolean juice$pendingHighlight;

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void juice$advanceWheel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta,
                                    CallbackInfo callback) {
        ((ListScrollAccess) this).juice$advanceScroll();
        juice$pendingHighlight = true;
    }

    @Inject(method = "extractWidgetRenderState", at = @At("RETURN"))
    private void juice$clearUnrenderedHighlight(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta,
                                                CallbackInfo callback) {
        if (juice$pendingHighlight) {
            juice$highlight = null;
        }
    }

    @Unique
    private void juice$advanceHighlight(Object hovered) {
        JuiceConfig config = ConfigManager.current();
        if (!config.enabled() || !config.extended().lists() || config.intensity() == 0
                || !Minecraft.getInstance().isWindowActive()) {
            juice$highlight = null;
            return;
        }
        if (juice$highlight == null) {
            if (hovered == null) {
                return;
            }
            juice$highlight = new ListHighlight();
        }
        juice$highlightStrength = 0.055 * config.intensity();
        juice$highlight.advance(hovered, System.nanoTime(), config.speed());
        if (juice$highlight.idle()) {
            juice$highlight = null;
        }
    }

    @WrapOperation(method = "extractItem", at = @At(value = "INVOKE", target =
            "Ljava/util/Objects;equals(Ljava/lang/Object;Ljava/lang/Object;)Z"))
    private boolean juice$rowHighlight(Object hovered, Object rendered, Operation<Boolean> original,
                                       @Local(argsOnly = true) GuiGraphicsExtractor graphics) {
        if (juice$pendingHighlight) {
            juice$pendingHighlight = false;
            juice$advanceHighlight(hovered);
        }
        if (juice$highlight != null && rendered instanceof LayoutElement entry) {
            int tint = WidgetVisuals.white(juice$highlight.opacity(entry) * juice$highlightStrength);
            if (tint != 0 && entry.getWidth() > 2 && entry.getHeight() > 2) {
                int x = entry.getX();
                int y = entry.getY();
                graphics.fill(x + 1, y + 1, x + entry.getWidth() - 1, y + entry.getHeight() - 1, tint);
            }
        }
        return original.call(hovered, rendered);
    }
}
