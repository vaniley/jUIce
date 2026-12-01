package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.hud.ExperienceMotion;
import dev.juicemod.client.hud.HudMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ExperienceBar;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ExperienceBar.class)
abstract class ExperienceBarMixin {
    @Shadow @Final private Minecraft minecraft;
    @Unique private ExperienceMotion juice$motion;

    @WrapOperation(method = "extractBackground", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;"
                    + "Lnet/minecraft/resources/Identifier;IIII)V"))
    private void juice$observeXp(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite,
                                 int x, int y, int width, int height, Operation<Void> original) {
        JuiceConfig config = ConfigManager.current();
        LocalPlayer player = minecraft.player;
        if (!HudMotion.enabled(config) || config.extended().reducedMotion()
                || !minecraft.isWindowActive() || player == null || minecraft.getCameraEntity() != player
                || player.isSpectator()) {
            juice$motion = null;
        } else {
            if (juice$motion == null) {
                juice$motion = new ExperienceMotion();
            }
            // The background is extracted even at zero XP, where vanilla skips the fill call.
            juice$motion.advance(config, player.getId(), player.experienceLevel, player.experienceProgress,
                    x, y, System.nanoTime());
        }
        original.call(graphics, pipeline, sprite, x, y, width, height);
    }

    @ModifyArg(method = "extractBackground", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;"
                    + "Lnet/minecraft/resources/Identifier;IIIIIIII)V"), index = 8)
    private int juice$smoothFillWidth(int fillWidth) {
        return juice$motion == null ? fillWidth : juice$motion.visibleWidth(fillWidth);
    }
}
