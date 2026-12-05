package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.widget.RenderTransforms;
import dev.juicemod.client.widget.TabHoverMotion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Adds responsive hover/selection scale and lift to menu bar tabs. */
@Mixin(MenuTabBar.MenuTabButton.class)
abstract class TabButtonMixin extends TabButton {
    @Unique
    private final TabHoverMotion juice$motion = new TabHoverMotion();

    @Unique
    private boolean juice$wasSelected;

    @Unique
    private boolean juice$trackedSelection;

    private TabButtonMixin(TabManager manager, Tab tab, int width, int height) {
        super(manager, tab, width, height);
    }

    @WrapMethod(method = "extractWidgetRenderState")
    private void juice$animateTabButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                        float delta, Operation<Void> original) {
        JuiceConfig config = ConfigManager.current();
        boolean selected = isSelected();
        if (juice$trackedSelection && selected && !juice$wasSelected) {
            juice$motion.pulse(-0.04, -1.5, config, config.extended().containers());
        }
        juice$wasSelected = selected;
        juice$trackedSelection = true;

        TabHoverMotion.Pose pose = juice$motion.advance(
            isHoveredOrFocused(), selected, 0.035, -1.2, config.extended().containers(), config, System.nanoTime()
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
