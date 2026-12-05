package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.hud.SubtitleMotion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SubtitleOverlay;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Animates newly audible HUD subtitles sliding smoothly into view. */
@Mixin(SubtitleOverlay.class)
abstract class SubtitleOverlayMixin {
    @Unique
    private final SubtitleMotion juice$motion = new SubtitleMotion();

    @Unique
    private double juice$frameDelta;

    @Unique
    private SubtitleMotion.Pose juice$activePose = SubtitleMotion.Pose.IDENTITY;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void juice$beginSubtitles(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        juice$frameDelta = juice$motion.beginFrame(System.nanoTime(), ConfigManager.current());
        juice$activePose = SubtitleMotion.Pose.IDENTITY;
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/SubtitleOverlay$Subtitle;getBrightness(Lnet/minecraft/client/gui/components/SubtitleOverlay$SoundPlayedAt;D)I"
        )
    )
    private int juice$captureSubtitleRow(@Coerce Object subtitle, @Coerce Object playedAt,
                                         double time, Operation<Integer> original) {
        juice$activePose = juice$motion.sample(subtitle, juice$frameDelta, ConfigManager.current());
        return original.call(subtitle, playedAt, time);
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;scale(FF)Lorg/joml/Matrix3x2f;")
    )
    private Matrix3x2f juice$applySubtitleEntrance(Matrix3x2fStack stack, float x, float y,
                                                   Operation<Matrix3x2f> original) {
        SubtitleMotion.Pose pose = juice$activePose;
        if (!pose.isIdentity()) {
            stack.translate(pose.offsetX(), 0f);
            return original.call(stack, x * pose.scale(), y * pose.scale());
        }
        return original.call(stack, x, y);
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void juice$endSubtitles(GuiGraphicsExtractor graphics, CallbackInfo callback) {
        juice$activePose = SubtitleMotion.Pose.IDENTITY;
        juice$motion.endFrame();
    }
}
