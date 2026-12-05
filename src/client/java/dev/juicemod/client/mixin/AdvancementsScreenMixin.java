package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.transition.AdvancementsMotion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds inertial drag coasting and smooth wheel scrolling to the advancements tree. */
@Mixin(AdvancementsScreen.class)
abstract class AdvancementsScreenMixin {
    @Shadow
    private AdvancementTab selectedTab;

    @Unique
    private final AdvancementsMotion juice$motion = new AdvancementsMotion();

    @WrapOperation(
        method = "mouseDragged",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/advancements/AdvancementTab;scroll(DD)V")
    )
    private void juice$recordDragPan(AdvancementTab tab, double dx, double dy, Operation<Void> original) {
        original.call(tab, dx, dy);
        juice$motion.onDrag(dx, dy, ConfigManager.current(), System.nanoTime());
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"))
    private void juice$releasePan(MouseButtonEvent event, CallbackInfoReturnable<Boolean> callback) {
        juice$motion.onRelease(ConfigManager.current(), System.nanoTime());
    }

    @WrapOperation(
        method = "mouseScrolled",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/advancements/AdvancementTab;scroll(DD)V")
    )
    private void juice$smoothWheelScroll(AdvancementTab tab, double dx, double dy, Operation<Void> original) {
        if (!juice$motion.queueWheelScroll(dx, dy, ConfigManager.current())) {
            original.call(tab, dx, dy);
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void juice$stepScrollInertia(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                         float delta, CallbackInfo callback) {
        if (selectedTab == null) {
            juice$motion.clearInertia();
            return;
        }
        AdvancementsMotion.ScrollStep step = juice$motion.advance(ConfigManager.current(), System.nanoTime());
        if (!step.isZero()) {
            selectedTab.scroll(step.dx(), step.dy());
        }
    }

    @Inject(method = {"onSelectedTabChanged", "onAdvancementsCleared", "removed"}, at = @At("HEAD"))
    private void juice$clearScrollInertia(CallbackInfo callback) {
        juice$motion.clearInertia();
    }
}
