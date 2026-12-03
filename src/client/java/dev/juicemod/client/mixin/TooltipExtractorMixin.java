package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.tooltip.TooltipFollow;
import dev.juicemod.client.tooltip.TooltipMotion;
import dev.juicemod.client.tooltip.TooltipOpacity;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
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
    @Unique private static final TooltipFollow JUICE_TOOLTIP_FOLLOW = new TooltipFollow();
    @Unique private int juice$cursorX;
    @Unique private int juice$cursorY;
    @Unique private boolean juice$cursorAnchored;
    @Unique private boolean juice$deferred;
    @Unique private boolean juice$visible;
    @Unique private double juice$tooltipOpacity = 1;
    @Unique private float juice$tooltipScale = 1;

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
            JUICE_TOOLTIP_FOLLOW.reset();
        }
        juice$visible = false;
    }

    @WrapMethod(method = "tooltip")
    private void juice$wrapTooltip(Font font, List<ClientTooltipComponent> components, int x, int y,
                                   ClientTooltipPositioner positioner, Identifier style, boolean focused,
                                   Operation<Void> original) {
        if (!juice$deferred) {
            original.call(font, components, x, y, positioner, style, focused);
            return;
        }
        boolean previousDeferred = juice$deferred;
        juice$cursorX = x;
        juice$cursorY = y;
        // Widget tooltips use their own positioners and stay put.
        juice$cursorAnchored = positioner == DefaultTooltipPositioner.INSTANCE;
        double previousOpacity = juice$tooltipOpacity;
        float previousScale = juice$tooltipScale;
        Matrix3x2fStack pose = ((GuiGraphicsExtractor) (Object) this).pose().pushMatrix();
        try {
            original.call(font, components, x, y, positioner, style, focused);
        } finally {
            pose.popMatrix();
            juice$deferred = previousDeferred;
            juice$tooltipOpacity = previousOpacity;
            juice$tooltipScale = previousScale;
        }
    }

    @WrapOperation(method = "tooltip", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/screens/inventory/tooltip/TooltipRenderUtil;extractTooltipBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILnet/minecraft/resources/Identifier;)V"))
    private void juice$tooltipPresentation(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                           Identifier style, Operation<Void> original) {
        if (juice$deferred) {
            juice$deferred = false;
            JuiceConfig config = ConfigManager.current();
            Minecraft client = Minecraft.getInstance();
            if (config.enabled() && config.extended().tooltips() && config.intensity() > 0 && client.isWindowActive()) {
                juice$visible = true;
                JUICE_TOOLTIP.sample(client.gui.screen(), width, height, System.nanoTime(), config.speed(),
                        config.intensity(), config.extended().reducedMotion(), config.extended().tooltipScale(),
                        config.extended().tooltipFade());
                juice$tooltipOpacity = JUICE_TOOLTIP.opacity();
                juice$tooltipScale = JUICE_TOOLTIP.scale();
                JUICE_TOOLTIP_FOLLOW.own(client.gui.screen());
                if (config.extended().reducedMotion() || !juice$cursorAnchored) {
                    JUICE_TOOLTIP_FOLLOW.reset();
                } else {
                    JUICE_TOOLTIP_FOLLOW.sample(System.nanoTime(), juice$cursorX, juice$cursorY, x, y, width, height,
                            config.speed(), config.intensity(), config.springFrequency(), config.dampingRatio(),
                            config.extended().tooltipLag(), config.extended().tooltipSwing());
                    JUICE_TOOLTIP_FOLLOW.clipTo(((GuiGraphicsExtractor) (Object) this).guiWidth(),
                            ((GuiGraphicsExtractor) (Object) this).guiHeight());
                }
                if (JUICE_TOOLTIP_FOLLOW.isMoving()) {
                    // The corner nearest the cursor trails it; the rest of the tooltip swings about that corner.
                    float pivotX = JUICE_TOOLTIP_FOLLOW.pivotX();
                    float pivotY = JUICE_TOOLTIP_FOLLOW.pivotY();
                    if (juice$tooltipScale != 1) {
                        // The scale below runs first, so it moves the hinge with the visible corner.
                        float centerX = x + width * 0.5f;
                        float centerY = y + height * 0.5f;
                        pivotX = centerX + (pivotX - centerX) * juice$tooltipScale;
                        pivotY = centerY + (pivotY - centerY) * juice$tooltipScale;
                    }
                    graphics.pose().translate(JUICE_TOOLTIP_FOLLOW.offsetX(), JUICE_TOOLTIP_FOLLOW.offsetY())
                            .translate(pivotX, pivotY).rotate(JUICE_TOOLTIP_FOLLOW.rotation())
                            .translate(-pivotX, -pivotY);
                }
                if (juice$tooltipScale != 1) {
                    float centerX = x + width * 0.5f;
                    float centerY = y + height * 0.5f;
                    graphics.pose().translate(centerX, centerY).scale(juice$tooltipScale)
                            .translate(-centerX, -centerY);
                }
            }
        }
        original.call(graphics, x, y, width, height, style);
    }

    @Override
    public int juice$tooltipAlpha(int color) {
        return juice$tooltipOpacity == 1 ? color
                : ((int) Math.round((color >>> 24) * juice$tooltipOpacity) << 24) | (color & 0x00FFFFFF);
    }
}
