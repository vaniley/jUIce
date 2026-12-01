package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.inventory.DurabilityOverlay;
import dev.juicemod.client.inventory.InventoryMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
    @Shadow @Final private static Identifier SLOT_HIGHLIGHT_BACK_SPRITE;
    @Shadow @Final private static Identifier SLOT_HIGHLIGHT_FRONT_SPRITE;
    @Shadow @Final protected AbstractContainerMenu menu;
    @Shadow protected Slot hoveredSlot;
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow protected boolean isQuickCrafting;
    @Unique private InventoryMotion juice$motion;
    @Unique private boolean juice$active;
    @Unique private boolean juice$fadeHighlight;
    @Unique private boolean juice$debug;
    @Unique private long juice$updateNanos;

    @Inject(method = "init", at = @At("HEAD"))
    private void juice$resetOnInit(CallbackInfo ci) {
        juice$deactivate();
    }

    @Inject(method = "extractContents", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractSlotHighlightBack(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void juice$prepare(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        JuiceConfig config = ConfigManager.current();
        if (!config.enabled() || !config.inventory().enabled() || config.intensity() <= 0
            || !Minecraft.getInstance().isWindowActive()) {
            juice$deactivate();
            return;
        }
        if (juice$motion == null) {
            juice$motion = new InventoryMotion();
        }
        juice$active = true;
        juice$fadeHighlight = config.inventory().slotOpacity() > 0;
        juice$debug = config.debug();
        long now = System.nanoTime();
        juice$motion.begin(config, now, hoveredSlot, menu.getCarried(), isQuickCrafting, menu.slots,
            mouseX - leftPos, mouseY - topPos);
        if (juice$debug) {
            juice$updateNanos = System.nanoTime() - now;
        }
    }

    @Unique
    private void juice$deactivate() {
        if (juice$active) {
            juice$motion.reset();
        }
        juice$active = false;
    }

    @WrapOperation(method = "extractContents", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractSlotHighlightBack(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void juice$backHighlight(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, Operation<Void> original) {
        if (juice$active && juice$fadeHighlight) {
            juice$motion.drawHighlights(graphics, RenderPipelines.GUI_TEXTURED, SLOT_HIGHLIGHT_BACK_SPRITE);
        } else {
            original.call(screen, graphics);
        }
    }

    @WrapOperation(method = "extractContents", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractSlotHighlightFront(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void juice$frontHighlight(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, Operation<Void> original) {
        if (juice$active && juice$fadeHighlight) {
            juice$motion.drawHighlights(graphics, RenderPipelines.GUI_TEXTURED, SLOT_HIGHLIGHT_FRONT_SPRITE);
        } else {
            original.call(screen, graphics);
        }
    }

    @WrapOperation(method = "extractSlot", at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/item/ItemStack;III)V"),
        @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fakeItem(Lnet/minecraft/world/item/ItemStack;III)V")
    })
    private void juice$slotItem(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int seed,
                                 Operation<Void> original, GuiGraphicsExtractor context, Slot slot) {
        InventoryMotion.SlotMotion motion = juice$active && !isQuickCrafting && !stack.isEmpty() ? juice$motion.find(slot) : null;
        if (motion == null || !motion.hasTransform()) {
            original.call(graphics, stack, x, y, seed);
            return;
        }
        Matrix3x2fStack pose = graphics.pose();
        InventoryMotion.pushItemPose(pose, x, y, motion.dx(), motion.dy(), motion.angle(), motion.scale());
        try {
            original.call(graphics, stack, x, y, seed);
        } finally {
            pose.popMatrix();
        }
    }

    @WrapOperation(method = "extractSlot", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"))
    private void juice$slotDecorations(GuiGraphicsExtractor graphics, Font font, ItemStack stack, int x, int y,
                                        String count, Operation<Void> original, GuiGraphicsExtractor context, Slot slot) {
        InventoryMotion.SlotMotion motion = juice$active && !isQuickCrafting ? juice$motion.find(slot) : null;
        int width = motion == null ? -1 : motion.barWidth(stack);
        if (width < 0) {
            original.call(graphics, font, stack, x, y, count);
            return;
        }
        DurabilityOverlay overlay = (DurabilityOverlay) graphics;
        overlay.juice$setBarWidth(width);
        try {
            original.call(graphics, font, stack, x, y, count);
        } finally {
            overlay.juice$setBarWidth(-1);
        }
    }

    @WrapOperation(method = "extractFloatingItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/item/ItemStack;II)V"))
    private void juice$carriedItem(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, Operation<Void> original) {
        float scale = juice$active ? juice$motion.carriedScale() : 1;
        if (scale == 1) {
            original.call(graphics, stack, x, y);
            return;
        }
        Matrix3x2fStack pose = graphics.pose();
        InventoryMotion.pushItemPose(pose, x, y, 0, 0, 0, scale);
        try {
            original.call(graphics, stack, x, y);
        } finally {
            pose.popMatrix();
        }
    }

    @Inject(method = "extractContents", at = @At("TAIL"))
    private void juice$drawDebug(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (juice$active && juice$debug) {
            juice$motion.drawDebug(graphics, Minecraft.getInstance().font, hoveredSlot, leftPos, topPos, juice$updateNanos);
        }
    }
}
