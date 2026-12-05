package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.widget.RecipeBookMotion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Slides the recipe book panel smoothly into place when toggled open. */
@Mixin(RecipeBookComponent.class)
abstract class RecipeBookMixin {
    @Shadow
    public abstract boolean isVisible();

    @Unique
    private final RecipeBookMotion juice$motion = new RecipeBookMotion();

    @Inject(method = "setVisible", at = @At("HEAD"))
    private void juice$onSetVisible(boolean nextVisible, CallbackInfo callback) {
        juice$motion.setVisible(nextVisible, ConfigManager.current());
    }

    @WrapMethod(method = "extractRenderState")
    private void juice$slideRecipeBook(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                       float delta, Operation<Void> original) {
        if (!isVisible()) {
            original.call(graphics, mouseX, mouseY, delta);
            return;
        }
        float offsetX = juice$motion.advance(ConfigManager.current(), System.nanoTime());
        if (offsetX == 0f) {
            original.call(graphics, mouseX, mouseY, delta);
            return;
        }
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(offsetX, 0f);
            original.call(graphics, mouseX, mouseY, delta);
        } finally {
            graphics.pose().popMatrix();
        }
    }
}
