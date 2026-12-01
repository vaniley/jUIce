package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.tooltip.TooltipOpacity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientTextTooltip.class)
abstract class TooltipTextMixin {
    @WrapOperation(method = "extractText", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V"))
    private void juice$textAlpha(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence text, int x, int y,
                                 int color, boolean shadow, Operation<Void> original) {
        int tint = ((TooltipOpacity) graphics).juice$tooltipAlpha(color);
        original.call(graphics, font, text, x, y, tint, shadow);
    }
}
