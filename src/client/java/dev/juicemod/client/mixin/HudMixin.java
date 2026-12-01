package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.hud.HudMotion;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class HudMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow public abstract boolean isHidden();
    @Unique private HudMotion juice$motion;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void juice$beginFrame(GuiGraphicsExtractor graphics, DeltaTracker tracker, CallbackInfo callback) {
        JuiceConfig config = ConfigManager.current();
        LocalPlayer player = minecraft.player;
        if (!HudMotion.enabled(config) || player == null || minecraft.getCameraEntity() != player
                || player.isSpectator() || isHidden() || !minecraft.isWindowActive()
                || minecraft.gui.screen() instanceof LevelLoadingScreen) {
            juice$motion = null;
            return;
        }
        if (juice$motion == null) {
            juice$motion = new HudMotion();
        }
        juice$motion.beginFrame(config, player, graphics.guiWidth(), graphics.guiHeight(), System.nanoTime());
    }

    @Inject(method = "onDisconnected", at = @At("HEAD"))
    private void juice$releasePlayer(CallbackInfo callback) {
        juice$motion = null;
    }

    @WrapOperation(method = "extractItemHotbar", at = @At(value = "INVOKE", ordinal = 1, target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;"
                    + "Lnet/minecraft/resources/Identifier;IIII)V"))
    private void juice$moveSelectedFrame(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite,
                                        int x, int y, int width, int height, Operation<Void> original) {
        float offset = juice$motion == null ? 0
                : juice$motion.hotbarOffset(minecraft.player.getInventory().getSelectedSlot());
        if (offset == 0) {
            original.call(graphics, pipeline, sprite, x, y, width, height);
            return;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        try {
            pose.translate(offset, 0);
            original.call(graphics, pipeline, sprite, x, y, width, height);
        } finally {
            pose.popMatrix();
        }
    }

    @WrapOperation(method = "extractSlot", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/world/item/ItemStack;III)V"))
    private void juice$pulseSelectedItem(GuiGraphicsExtractor graphics, LivingEntity owner, ItemStack stack,
                                        int x, int y, int seed, Operation<Void> original) {
        // The nine vanilla hotbar calls assign seeds 1–9 in slot order.
        float scale = juice$motion == null || stack.getPopTime() > 0 ? 1 : juice$motion.itemScale(seed - 1);
        if (scale == 1) {
            original.call(graphics, owner, stack, x, y, seed);
            return;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        try {
            pose.translate(x + 8, y + 8).scale(scale, scale).translate(-x - 8, -y - 8);
            original.call(graphics, owner, stack, x, y, seed);
        } finally {
            pose.popMatrix();
        }
    }

    @WrapOperation(method = "extractPlayerHealth", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/Hud;extractHearts(Lnet/minecraft/client/gui/GuiGraphicsExtractor;"
                    + "Lnet/minecraft/world/entity/player/Player;IIIIFIIIZ)V"))
    private void juice$liftHearts(Hud hud, GuiGraphicsExtractor graphics, Player player, int x, int y, int rowHeight,
                                 int regeneration, float maximum, int health, int displayed, int absorption,
                                 boolean blinking, Operation<Void> original) {
        float offset = juice$motion == null ? 0 : juice$motion.healthLift(health, absorption, maximum);
        if (offset == 0) {
            original.call(hud, graphics, player, x, y, rowHeight, regeneration, maximum, health, displayed,
                    absorption, blinking);
            return;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        try {
            pose.translate(0, -offset);
            original.call(hud, graphics, player, x, y, rowHeight, regeneration, maximum, health, displayed,
                    absorption, blinking);
        } finally {
            pose.popMatrix();
        }
    }

    @WrapOperation(method = "extractPlayerHealth", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/Hud;extractFood(Lnet/minecraft/client/gui/GuiGraphicsExtractor;"
                    + "Lnet/minecraft/world/entity/player/Player;II)V"))
    private void juice$liftFood(Hud hud, GuiGraphicsExtractor graphics, Player player, int y, int right,
                               Operation<Void> original) {
        float offset = juice$motion == null ? 0 : juice$motion.foodLift(player.getFoodData().getFoodLevel());
        if (offset == 0) {
            original.call(hud, graphics, player, y, right);
            return;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        try {
            pose.translate(0, -offset);
            original.call(hud, graphics, player, y, right);
        } finally {
            pose.popMatrix();
        }
    }

    @ModifyArg(method = "extractEffects", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;"
                    + "Lnet/minecraft/resources/Identifier;IIIII)V"), index = 6)
    private int juice$revealEffectIcon(int color, @Local MobEffectInstance effect) {
        return juice$motion == null ? color : juice$motion.effectColor(effect, color);
    }

    @WrapOperation(method = "extractOverlayMessage", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;"
                    + "Lnet/minecraft/network/chat/Component;IIII)V"))
    private void juice$moveActionbar(GuiGraphicsExtractor graphics, Font font, Component message, int x, int y,
                                    int width, int color, Operation<Void> original) {
        float offset = juice$motion == null ? 0 : juice$motion.messageOffset();
        if (offset == 0) {
            original.call(graphics, font, message, x, y, width, color);
            return;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        try {
            pose.translate(0, offset);
            original.call(graphics, font, message, x, y, width, color);
        } finally {
            pose.popMatrix();
        }
    }
}
