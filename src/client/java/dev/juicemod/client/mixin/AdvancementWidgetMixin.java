package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.transition.AdvancementsContext;
import dev.juicemod.client.widget.RenderTransforms;
import dev.juicemod.client.widget.TabHoverMotion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies a smooth hover pop to individual advancement nodes without affecting child nodes. */
@Mixin(AdvancementWidget.class)
abstract class AdvancementWidgetMixin {
    @Shadow
    @Final
    private int x;

    @Shadow
    @Final
    private int y;

    @Unique
    private final TabHoverMotion juice$motion = new TabHoverMotion();

    @Unique
    private TabHoverMotion.Pose juice$activePose = TabHoverMotion.Pose.IDENTITY;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void juice$advanceNodeHover(GuiGraphicsExtractor graphics, int scrollX, int scrollY, CallbackInfo callback) {
        JuiceConfig config = ConfigManager.current();
        boolean hovered = (Object) this == AdvancementsContext.hoveredWidget();
        juice$activePose = juice$motion.advance(
            hovered, false, 0.10, -0.5, config.extended().advancements(), config, System.nanoTime()
        );
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"
        )
    )
    private void juice$scaleNodeFrame(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite,
                                      int bx, int by, int bw, int bh, Operation<Void> original) {
        if (juice$activePose.isIdentity()) {
            original.call(graphics, pipeline, sprite, bx, by, bw, bh);
            return;
        }
        RenderTransforms.pushCentered(graphics, bx + bw * 0.5f, by + bh * 0.5f, juice$activePose);
        try {
            original.call(graphics, pipeline, sprite, bx, by, bw, bh);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fakeItem(Lnet/minecraft/world/item/ItemStack;II)V")
    )
    private void juice$scaleNodeIcon(GuiGraphicsExtractor graphics, ItemStack stack,
                                     int ix, int iy, Operation<Void> original) {
        if (juice$activePose.isIdentity()) {
            original.call(graphics, stack, ix, iy);
            return;
        }
        RenderTransforms.pushCentered(graphics, ix + 8f, iy + 8f, juice$activePose);
        try {
            original.call(graphics, stack, ix, iy);
        } finally {
            graphics.pose().popMatrix();
        }
    }
}
