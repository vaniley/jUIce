package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.widget.FurnaceMotion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Spring-smooths furnace flame burn height and smelting progress arrow width. */
@Mixin(AbstractFurnaceScreen.class)
abstract class AbstractFurnaceScreenMixin {
    @Unique
    private final FurnaceMotion juice$motion = new FurnaceMotion();

    @Inject(method = "extractBackground", at = @At("HEAD"))
    private void juice$beginFurnace(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                    float delta, CallbackInfo callback) {
        juice$motion.beginFrame(System.nanoTime(), ConfigManager.current());
    }

    @WrapOperation(
        method = "extractBackground",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractFurnaceMenu;getLitProgress()F")
    )
    private float juice$smoothLitProgress(AbstractFurnaceMenu menu, Operation<Float> original) {
        return juice$motion.sampleLit(original.call(menu), ConfigManager.current());
    }

    @WrapOperation(
        method = "extractBackground",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractFurnaceMenu;getBurnProgress()F")
    )
    private float juice$smoothBurnProgress(AbstractFurnaceMenu menu, Operation<Float> original) {
        return juice$motion.sampleBurn(original.call(menu), ConfigManager.current());
    }
}
