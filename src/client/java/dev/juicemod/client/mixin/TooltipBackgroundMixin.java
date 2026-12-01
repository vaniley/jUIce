package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.juicemod.client.tooltip.TooltipOpacity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TooltipRenderUtil.class)
abstract class TooltipBackgroundMixin {
    @WrapOperation(method = "extractTooltipBackground", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private static void juice$backgroundAlpha(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite,
                                              int x, int y, int width, int height, Operation<Void> original) {
        int color = ((TooltipOpacity) graphics).juice$tooltipAlpha(-1);
        if (color == -1) {
            original.call(graphics, pipeline, sprite, x, y, width, height);
        } else {
            graphics.blitSprite(pipeline, sprite, x, y, width, height, color);
        }
    }
}
