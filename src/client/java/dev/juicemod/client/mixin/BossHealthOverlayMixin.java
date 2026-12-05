package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.hud.BossBarMotion;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Spring-smooths boss bar health drain/fill and applies a brief vertical impulse on damage. */
@Mixin(BossHealthOverlay.class)
abstract class BossHealthOverlayMixin {
    @Unique
    private final BossBarMotion juice$motion = new BossBarMotion();

    @Unique
    private double juice$frameDelta;

    @Unique
    private BossBarMotion.Sample juice$activeSample;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void juice$beginBossBars(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        juice$frameDelta = juice$motion.beginFrame(System.nanoTime(), ConfigManager.current());
        juice$activeSample = null;
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/BossHealthOverlay;extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V"
        )
    )
    private void juice$wrapExtractBar(BossHealthOverlay instance, GuiGraphicsExtractor graphics,
                                      int x, int y, BossEvent event, Operation<Void> original) {
        BossBarMotion.Sample sample = juice$motion.sample(event.getId(), event.getProgress(), juice$frameDelta, ConfigManager.current());
        juice$activeSample = sample;
        if (sample.offsetY() == 0f) {
            original.call(instance, graphics, x, y, event);
            return;
        }
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(0f, sample.offsetY());
            original.call(instance, graphics, x, y, event);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"
        )
    )
    private void juice$wrapBossTitle(GuiGraphicsExtractor graphics, Font font, Component text,
                                     int x, int y, int color, Operation<Void> original) {
        float offsetY = juice$activeSample == null ? 0f : juice$activeSample.offsetY();
        if (offsetY == 0f) {
            original.call(graphics, font, text, x, y, color);
            return;
        }
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(0f, offsetY);
            original.call(graphics, font, text, x, y, color);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    @WrapOperation(
        method = "extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/BossEvent;getProgress()F")
    )
    private float juice$smoothedBossProgress(BossEvent event, Operation<Float> original) {
        if (juice$activeSample != null) {
            return juice$activeSample.progress();
        }
        return original.call(event);
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void juice$endBossBars(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        juice$activeSample = null;
        juice$motion.endFrame();
    }

    @Inject(method = "reset", at = @At("RETURN"))
    private void juice$resetBossBars(CallbackInfo callback) {
        juice$activeSample = null;
        juice$motion.reset();
    }
}
