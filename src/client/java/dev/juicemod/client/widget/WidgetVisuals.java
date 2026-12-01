package dev.juicemod.client.widget;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class WidgetVisuals {
    private static final Identifier SHINE = Identifier.fromNamespaceAndPath("juice", "textures/gui/shine.png");
    private static final int SHINE_WIDTH = 40;
    private static final int SHINE_HEIGHT = 32;

    private WidgetVisuals() {}

    public static void buttonFace(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                  double highlight, double focus, double shine, double shineOpacity) {
        int tint = white(highlight);
        if (width > 2 && height > 2 && tint != 0) {
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, tint);
        }
        int shineTint = white(shineOpacity);
        if (shine < 1 && shineTint != 0 && width > 2 && height > 2) {
            int band = x + 1 - SHINE_WIDTH + (int) Math.round((width - 2 + SHINE_WIDTH) * shine);
            int left = Math.max(x + 1, band);
            int right = Math.min(x + width - 1, band + SHINE_WIDTH);
            if (right > left) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, SHINE, left, y + 1, left - band, 0,
                        right - left, height - 2, right - left, SHINE_HEIGHT,
                        SHINE_WIDTH, SHINE_HEIGHT, shineTint);
            }
        }
        int focusTint = white(focus);
        if (width > 4 && height > 4 && focusTint != 0) {
            border(graphics, x + 1, y + 1, width - 2, height - 2, focusTint);
        }
    }

    public static void border(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        int right = x + width;
        int bottom = y + height;
        graphics.fill(x, y, right, y + 1, color);
        graphics.fill(x, bottom - 1, right, bottom, color);
        graphics.fill(x, y + 1, x + 1, bottom - 1, color);
        graphics.fill(right - 1, y + 1, right, bottom - 1, color);
    }

    public static int alpha(double opacity) {
        return (int) Math.round(Math.clamp(opacity, 0, 1) * 255);
    }

    public static int white(double opacity) {
        int alpha = alpha(opacity);
        return alpha == 0 ? 0 : (alpha << 24) | 0x00FFFFFF;
    }

    public static void debug(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                             double current, double target, double velocity, long elapsed) {
        border(graphics, x, y, width, height, 0xFFE2C781);
        String text = String.format(Locale.ROOT, "%.2f → %.2f  v %.2f  %d µs", current, target, velocity,
                elapsed / 1_000);
        graphics.text(Minecraft.getInstance().font, text, x, y - 10, 0xFFFFE6A3, true);
    }
}
