package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.hud.ToastMotion;
import net.minecraft.client.gui.components.toasts.Toast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies spring slide-in/out and vertical slot gliding to HUD toasts. */
@Mixin(targets = "net.minecraft.client.gui.components.toasts.ToastManager$ToastInstance")
abstract class ToastInstanceMixin {
    @Shadow
    private Toast.Visibility visibility;

    @Unique
    private final ToastMotion juice$motion = new ToastMotion();

    @Inject(method = "resetToast", at = @At("RETURN"))
    private void juice$onReset(CallbackInfo callback) {
        juice$motion.reset();
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/Toast;xPos(IF)F")
    )
    private float juice$smoothXPos(Toast toast, int guiWidth, float visiblePortion, Operation<Float> original) {
        boolean showing = visibility == Toast.Visibility.SHOW;
        float smoothed = juice$motion.advanceVisiblePortion(visiblePortion, showing, ConfigManager.current(), System.nanoTime());
        return original.call(toast, guiWidth, smoothed);
    }

    @WrapOperation(
        method = "extractRenderState",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/Toast;yPos(I)F")
    )
    private float juice$smoothYPos(Toast toast, int firstSlotIndex, Operation<Float> original) {
        float targetY = original.call(toast, firstSlotIndex);
        return juice$motion.advanceSlotY(targetY, ConfigManager.current());
    }
}
