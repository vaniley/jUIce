package dev.juicemod.client.widget;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared scoped matrix transform helper for centered hover/selection spring scales. */
public final class RenderTransforms {
    private RenderTransforms() {
    }

    public static void pushCentered(GuiGraphicsExtractor graphics, float centerX, float centerY, TabHoverMotion.Pose pose) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, centerY + pose.offsetY());
        graphics.pose().scale(pose.scale(), pose.scale());
        graphics.pose().translate(-centerX, -centerY);
    }
}
