package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.widget.RenderTransforms;
import dev.juicemod.client.widget.TabHoverMotion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Adds crisp spring hover scaling to recipe book tiles. */
@Mixin(RecipeButton.class)
abstract class RecipeButtonMixin extends AbstractWidget {
    @Unique
    private final TabHoverMotion juice$motion = new TabHoverMotion();

    private RecipeButtonMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @WrapMethod(method = "extractWidgetRenderState")
    private void juice$scaleRecipeTile(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                       float delta, Operation<Void> original) {
        JuiceConfig config = ConfigManager.current();
        TabHoverMotion.Pose pose = juice$motion.advance(
            isHoveredOrFocused(), false, 0.06, -0.5, config.extended().containers(), config, System.nanoTime()
        );
        if (pose.isIdentity()) {
            original.call(graphics, mouseX, mouseY, delta);
            return;
        }
        float centerX = getX() + width * 0.5f;
        float centerY = getY() + height * 0.5f;
        RenderTransforms.pushCentered(graphics, centerX, centerY, pose);
        try {
            original.call(graphics, mouseX, mouseY, delta);
        } finally {
            graphics.pose().popMatrix();
        }
    }
}
