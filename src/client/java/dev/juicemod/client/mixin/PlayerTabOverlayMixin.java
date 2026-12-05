package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.hud.TabListMotion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Animates the player tab list reveal when holding Tab. */
@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
    @Unique
    private final TabListMotion juice$motion = new TabListMotion();

    @Inject(method = "setVisible", at = @At("HEAD"))
    private void juice$onSetVisible(boolean visible, CallbackInfo callback) {
        juice$motion.setVisible(visible, ConfigManager.current());
    }

    @Inject(method = "reset", at = @At("RETURN"))
    private void juice$onReset(CallbackInfo callback) {
        juice$motion.reset();
    }

    @WrapMethod(method = "extractRenderState")
    private void juice$wrapTabList(GuiGraphicsExtractor graphics, int width, Scoreboard scoreboard,
                                   Objective objective, Operation<Void> original) {
        TabListMotion.Pose pose = juice$motion.advance(ConfigManager.current(), System.nanoTime());
        if (pose.isIdentity()) {
            original.call(graphics, width, scoreboard, objective);
            return;
        }
        float centerX = width * 0.5f;
        float pivotY = 10f;
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(centerX, pivotY + pose.offsetY());
            graphics.pose().scale(pose.scale(), pose.scale());
            graphics.pose().translate(-centerX, -pivotY);
            original.call(graphics, width, scoreboard, objective);
        } finally {
            graphics.pose().popMatrix();
        }
    }
}
