package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.juicemod.client.transition.AdvancementsContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Exposes the hovered advancement widget for node scale animation without scanning widgets. */
@Mixin(AdvancementTab.class)
abstract class AdvancementTabMixin {
    @Shadow
    private AdvancementWidget hovered;

    @WrapMethod(method = "extractContents")
    private void juice$provideHoveredNode(GuiGraphicsExtractor graphics, int x, int y, Operation<Void> original) {
        AdvancementsContext.setHoveredWidget(hovered);
        try {
            original.call(graphics, x, y);
        } finally {
            AdvancementsContext.setHoveredWidget(null);
        }
    }
}
