package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.juicemod.client.inventory.DurabilityOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsExtractorMixin implements DurabilityOverlay {
    @Unique private int juice$barWidth = -1;

    @Override
    public void juice$setBarWidth(int width) {
        juice$barWidth = width;
    }

    @ModifyExpressionValue(method = "itemBar", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;getBarWidth()I"))
    private int juice$smoothDurabilityWidth(int original) {
        return juice$barWidth < 0 ? original : juice$barWidth;
    }
}
