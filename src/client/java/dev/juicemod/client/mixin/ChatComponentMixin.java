package dev.juicemod.client.mixin;

import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.hud.ChatMotion;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import org.joml.Matrix3x2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Animates newly arriving chat lines and scroll changes without changing hitboxes or chat state. */
@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
    @Unique
    private static final boolean JUICE$CHAT_ANIMATION_PRESENT = FabricLoader.getInstance().isModLoaded("chatanimation");

    @Shadow
    private int chatScrollbarPos;

    @Shadow
    private int getLineHeight() {
        throw new AssertionError();
    }

    @Unique
    private final ChatMotion juice$motion = new ChatMotion();

    @Unique
    private int juice$prevScrollbarPos;

    @Inject(method = "addMessageToDisplayQueue", at = @At("RETURN"))
    private void juice$onMessageAdded(CallbackInfo callback) {
        if (!JUICE$CHAT_ANIMATION_PRESENT) {
            juice$motion.onMessageAdded(getLineHeight(), chatScrollbarPos, ConfigManager.current());
        }
    }

    @Inject(method = {"scrollChat", "resetChatScroll"}, at = @At("HEAD"))
    private void juice$captureScrollBefore(CallbackInfo callback) {
        juice$prevScrollbarPos = chatScrollbarPos;
    }

    @Inject(method = {"scrollChat", "resetChatScroll"}, at = @At("RETURN"))
    private void juice$onScrollAfter(CallbackInfo callback) {
        if (!JUICE$CHAT_ANIMATION_PRESENT) {
            juice$motion.onScroll(juice$prevScrollbarPos, chatScrollbarPos, getLineHeight(), ConfigManager.current());
        }
    }

    @Inject(method = "clearMessages", at = @At("RETURN"))
    private void juice$onClear(CallbackInfo callback) {
        juice$motion.reset();
    }

    @Inject(
        method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
        at = @At("HEAD")
    )
    private void juice$advanceChat(GuiGraphicsExtractor graphics, Font font, int currentTick,
                                   int mouseX, int mouseY, ChatComponent.DisplayMode displayMode,
                                   boolean focused, CallbackInfo callback) {
        if (JUICE$CHAT_ANIMATION_PRESENT) {
            juice$motion.reset();
            return;
        }
        juice$motion.advance(ConfigManager.current(), System.nanoTime());
    }

    @ModifyArg(
        method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;updatePose(Ljava/util/function/Consumer;)V"
        ),
        index = 0
    )
    private Consumer<Matrix3x2f> juice$offsetChatPose(Consumer<Matrix3x2f> original) {
        if (JUICE$CHAT_ANIMATION_PRESENT) {
            return original;
        }
        float offsetY = juice$motion.offsetY();
        if (offsetY == 0f) {
            return original;
        }
        return pose -> {
            original.accept(pose);
            pose.translate(0f, offsetY);
        };
    }
}
