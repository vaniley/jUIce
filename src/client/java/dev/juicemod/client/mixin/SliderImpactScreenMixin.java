package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.widget.SliderImpactPresentation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Screen.class)
abstract class SliderImpactScreenMixin {
    @WrapOperation(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void juice$impactScreen(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                    float delta, Operation<Void> original) {
        float offsetX = SliderImpactPresentation.offset(screen);
        float offsetY = SliderImpactPresentation.offsetY();
        float tilt = SliderImpactPresentation.tilt();
        if (offsetX == 0 && offsetY == 0 && tilt == 0) {
            original.call(screen, graphics, mouseX, mouseY, delta);
            return;
        }
        Matrix3x2fStack pose = graphics.pose().pushMatrix();
        try {
            if (tilt != 0) {
                float centerX = screen.width * 0.5f;
                float centerY = screen.height * 0.5f;
                pose.translate(centerX + offsetX, centerY + offsetY).rotate(tilt).translate(-centerX, -centerY);
            } else {
                pose.translate(offsetX, offsetY);
            }
            original.call(screen, graphics, mouseX, mouseY, delta);
        } finally {
            pose.popMatrix();
        }
    }
}
