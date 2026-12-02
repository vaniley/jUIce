package dev.juicemod.client.screen;

import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.inventory.InventoryMotion;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

final class ItemPreview extends AbstractWidget {
    private static final Identifier DIAMOND_TEXTURE = Identifier.withDefaultNamespace("textures/item/diamond.png");
    private static final String STACK_COUNT = "2";
    private final FrameClock clock = new FrameClock();
    private final Spring scale = new Spring(1);
    private final Spring dx = new Spring(0);
    private final Spring dy = new Spring(0);
    private final Spring angle = new Spring(0);
    private final Spring highlight = new Spring(0);
    private final Spring pulse = new Spring(0);
    private boolean doubled;

    ItemPreview(int x, int y) {
        super(x, y, 20, 20, Component.translatable("juice.config.preview.item"));
        setTooltip(Tooltip.create(getMessage()));
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int x = getX();
        int y = getY();
        JuiceConfig config = ConfigManager.current();
        JuiceConfig.Inventory options = config.inventory();
        Minecraft client = Minecraft.getInstance();
        boolean available = config.enabled() && options.enabled() && active && client.isWindowActive();
        boolean spatial = available && !config.extended().reducedMotion();
        if (!available) {
            clock.reset();
            highlight.snap(0);
        }
        if (!spatial) {
            scale.snap(1);
            dx.snap(0);
            dy.snap(0);
            angle.snap(0);
            pulse.snap(0);
        }

        double strength = available ? config.intensity() : 0;
        boolean keyboardFocus = isFocused() && client.getLastInputType().isKeyboard();
        double factor = isHovered() || keyboardFocus ? strength : 0;
        double spatialFactor = spatial ? factor : 0;
        double relativeX = isHovered() ? Math.clamp((mouseX - (x + 10)) / 10.0, -1, 1) : 0;
        double relativeY = isHovered() ? Math.clamp((mouseY - (y + 10)) / 10.0, -1, 1) : 0;
        double magnetism = spatialFactor * options.magnetism() / Math.max(1, Math.hypot(relativeX, relativeY));
        scale.setTarget(1 + spatialFactor * (options.hoverScale() - 1));
        dx.setTarget(magnetism * relativeX);
        dy.setTarget(magnetism * relativeY);
        angle.setTarget(spatialFactor * Math.toRadians(options.tiltDegrees() * relativeX));
        highlight.setTarget(Math.min(1, factor * options.slotOpacity()));

        double elapsed = available ? clock.step(System.nanoTime()) : 0;
        double frequency = config.springFrequency() * config.speed();
        double damping = config.dampingRatio();
        float magnification = (float) Math.clamp(scale.advance(elapsed, frequency, damping)
                + pulse.advance(elapsed, frequency * 1.4, damping), 0.35, 2.5);
        float offsetX = (float) dx.advance(elapsed, frequency, damping);
        float offsetY = (float) dy.advance(elapsed, frequency, damping);
        float radians = (float) angle.advance(elapsed, frequency, damping);

        graphics.fill(x, y, x + 20, y + 20, keyboardFocus ? 0xfff6d878 : 0xff8b8b8b);
        graphics.fill(x + 1, y + 1, x + 19, y + 19, 0xff373737);
        int alpha = Math.clamp((int) (50 * highlight.advance(elapsed, frequency, 1)), 0, 50);
        if (alpha != 0) {
            graphics.fill(x + 1, y + 1, x + 19, y + 19, alpha << 24 | 0x00ffffff);
        }

        Matrix3x2fStack pose = graphics.pose();
        InventoryMotion.pushItemPose(pose, x + 2, y + 2, offsetX, offsetY, radians, magnification);
        try {
            // A settings screen can open before the game binds item components to registry holders.
            graphics.blit(RenderPipelines.GUI_TEXTURED, DIAMOND_TEXTURE, x + 2, y + 2, 0, 0, 16, 16, 16, 16);
        } finally {
            pose.popMatrix();
        }
        if (doubled) {
            graphics.text(client.font, STACK_COUNT, x + 18 - client.font.width(STACK_COUNT), y + 10, 0xffffffff);
        }
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        changeStack();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (active && visible && event.isSelection()) {
            changeStack();
            return true;
        }
        return false;
    }

    private void changeStack() {
        doubled = !doubled;
        JuiceConfig config = ConfigManager.current();
        if (config.enabled() && config.inventory().enabled() && config.inventory().stackPulse()
                && !config.extended().reducedMotion()) {
            pulse.snap(config.intensity() * (config.inventory().stackPulseScale() - 1));
            pulse.setTarget(0);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
