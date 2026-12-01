package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.config.Preset;
import dev.juicemod.client.tooltip.TooltipMotion;
import dev.juicemod.client.tooltip.TooltipOpacity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
abstract class TooltipExtractorMixin implements TooltipOpacity {
    @Unique private static final TooltipMotion JUICE_TOOLTIP = new TooltipMotion();
    @Unique private boolean juice$deferred;
    @Unique private boolean juice$visible;
    @Unique private double juice$tooltipOpacity = 1;
    @Unique private float juice$tooltipScale = 1;
    @Unique private float juice$tooltipCenterX;
    @Unique private float juice$tooltipCenterY;

    @WrapOperation(method = "extractDeferredElements", at = @At(value = "INVOKE",
            target = "Ljava/lang/Runnable;run()V"))
    private void juice$deferredTooltip(Runnable tooltip, Operation<Void> original) {
        juice$deferred = true;
        try {
            original.call(tooltip);
        } finally {
            juice$deferred = false;
            juice$tooltipOpacity = 1;
            juice$tooltipScale = 1;
        }
    }

    @Inject(method = "extractDeferredElements", at = @At("RETURN"))
    private void juice$finishTooltip(int mouseX, int mouseY, float delta, CallbackInfo callback) {
        if (!juice$visible) {
            JUICE_TOOLTIP.hide();
        }
        juice$visible = false;
    }

    @WrapOperation(method = "tooltip", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/screens/inventory/tooltip/TooltipRenderUtil;extractTooltipBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILnet/minecraft/resources/Identifier;)V"))
    private void juice$tooltipPresentation(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                           Identifier style, Operation<Void> original) {
        if (juice$deferred) {
            JuiceConfig config = ConfigManager.current();
            Minecraft client = Minecraft.getInstance();
            if (config.enabled() && config.extended().tooltips() && config.intensity() > 0 && client.isWindowActive()) {
                juice$visible = true;
                JUICE_TOOLTIP.sample(client.gui.screen(), width, height, System.nanoTime(), config.speed(),
                        config.intensity(), config.preset() == Preset.REDUCED_MOTION);
                juice$tooltipOpacity = JUICE_TOOLTIP.opacity();
                juice$tooltipScale = JUICE_TOOLTIP.scale();
                juice$tooltipCenterX = x + width * 0.5f;
                juice$tooltipCenterY = y + height * 0.5f;
            }
        }
        Matrix3x2fStack pose = juice$pushTooltipPose(graphics);
        try {
            original.call(graphics, x, y, width, height, style);
        } finally {
            if (pose != null) {
                pose.popMatrix();
            }
        }
    }

    @WrapOperation(method = "tooltip", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;extractText(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;II)V"))
    private void juice$tooltipText(ClientTooltipComponent component, GuiGraphicsExtractor graphics, Font font,
                                   int x, int y, Operation<Void> original) {
        Matrix3x2fStack pose = juice$pushTooltipPose(graphics);
        try {
            original.call(component, graphics, font, x, y);
        } finally {
            if (pose != null) {
                pose.popMatrix();
            }
        }
    }

    @WrapOperation(method = "tooltip", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;extractImage(Lnet/minecraft/client/gui/Font;IIIILnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void juice$tooltipImage(ClientTooltipComponent component, Font font, int x, int y, int width, int height,
                                    GuiGraphicsExtractor graphics, Operation<Void> original) {
        Matrix3x2fStack pose = juice$pushTooltipPose(graphics);
        try {
            original.call(component, font, x, y, width, height, graphics);
        } finally {
            if (pose != null) {
                pose.popMatrix();
            }
        }
    }

    @Unique
    private Matrix3x2fStack juice$pushTooltipPose(GuiGraphicsExtractor graphics) {
        if (juice$tooltipScale == 1) {
            return null;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        pose.translate(juice$tooltipCenterX, juice$tooltipCenterY).scale(juice$tooltipScale)
                .translate(-juice$tooltipCenterX, -juice$tooltipCenterY);
        return pose;
    }

    @Override
    public int juice$tooltipAlpha(int color) {
        return juice$tooltipOpacity == 1 ? color
                : ((int) Math.round((color >>> 24) * juice$tooltipOpacity) << 24) | (color & 0x00FFFFFF);
    }
}
