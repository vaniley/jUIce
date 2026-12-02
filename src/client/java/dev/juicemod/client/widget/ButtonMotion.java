package dev.juicemod.client.widget;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.components.AbstractButton;

/** Visual state only. The widget's layout, hover test, and action are owned by Minecraft. */
public final class ButtonMotion {
    private static final double TOGGLE_ATTACK = 0.060;
    private final FrameClock clock = new FrameClock();
    private final Spring hoverScale = new Spring(1);
    private final PressMotion press = new PressMotion();
    private final Spring translationX = new Spring(0);
    private final Spring translationY = new Spring(0);
    private final Spring highlight = new Spring(0);
    private final Spring focus = new Spring(0);
    private final Spring toggle = new Spring(0);
    private final DoubleSupplier random;
    private boolean wasHovered;
    private double pressDepth;
    private double pressSquash;
    private double pressSink;
    private double togglePulseScale;
    private boolean triggeredToggle;
    private double toggleAttackRemaining;
    private double shine = 1;
    private long lastShineTime;
    private boolean hasShineTime;
    private float visualX;
    private float visualY;

    public ButtonMotion() {
        this(ThreadLocalRandom.current()::nextDouble);
    }

    ButtonMotion(DoubleSupplier random) {
        this.random = random;
    }

    public void press(long now, boolean mouse) {
        press.trigger(now, mouse);
    }

    public void toggle() {
        triggeredToggle = true;
    }

    public void advance(AbstractButton widget, JuiceConfig config, int mouseX, int mouseY,
                        boolean hovered, boolean focused, boolean mouseDown, long now) {
        double elapsed = clock.step(now);
        double delta = elapsed * config.speed();
        JuiceConfig.Buttons options = config.buttons();
        double strength = config.intensity();
        double frequency = config.springFrequency();
        double damping = config.dampingRatio();
        if (elapsed > 1.5) {
            hoverScale.snap(1);
            press.reset();
            pressDepth = pressSquash = pressSink = 0;
            translationX.snap(0);
            translationY.snap(0);
            highlight.snap(0);
            focus.snap(0);
            toggle.snap(0);
            toggleAttackRemaining = 0;
            shine = 1;
            delta = 0;
        }
        step(highlight, hovered ? options.highlightOpacity() * strength : 0, delta, frequency, 1);
        step(focus, focused ? options.focusOpacity() * strength : 0, delta, frequency, 1);
        if (config.extended().reducedMotion()) {
            hoverScale.snap(1);
            press.reset();
            pressDepth = pressSquash = pressSink = 0;
            translationX.snap(0);
            translationY.snap(0);
            toggle.snap(0);
            toggleAttackRemaining = 0;
            triggeredToggle = false;
            visualX = visualY = 0;
            shine = 1;
            wasHovered = hovered;
            return;
        }
        if (options.shineOpacity() <= 0 || options.shineChance() <= 0) {
            shine = 1;
        } else if (hovered && !wasHovered) {
            long cooldownNanos = Math.round(options.shineCooldown() * 1_000_000_000.0);
            if (!hasShineTime || now - lastShineTime >= cooldownNanos) {
                lastShineTime = now;
                hasShineTime = true;
                if (options.shineChance() >= 1 || random.getAsDouble() < options.shineChance()) {
                    shine = 0;
                }
            }
        } else if (shine < 1) {
            shine = Math.min(1, shine + delta * 1_000 / options.shineDurationMs());
        }
        wasHovered = hovered;

        step(hoverScale, hovered ? 1 + (options.hoverScale() - 1) * strength : 1, delta,
                frequency * (hovered ? 1 : 0.82), damping);
        press.advance(options, delta, config.speed(), mouseDown, now);
        pressDepth = Math.min(0.75, (1 - options.pressScale()) * strength);
        pressSquash = Math.min(0.75, options.pressSquash() * strength) * press.value();
        pressSink = Math.min(24, options.pressSink() * strength) * press.value();
        togglePulseScale = options.togglePulseScale();
        advanceToggle(delta, frequency);

        double magnetism = hovered ? options.magnetism() * strength : 0;
        double x = 0;
        double y = 0;
        if (magnetism > 0 && widget != null) {
            double radiusX = Math.max(1, widget.getWidth() * 0.5);
            double radiusY = Math.max(1, widget.getHeight() * 0.5);
            x = (mouseX - widget.getX() - radiusX) / radiusX;
            y = (mouseY - widget.getY() - radiusY) / radiusY;
            double lengthSquared = x * x + y * y;
            if (lengthSquared > 1) {
                magnetism /= Math.sqrt(lengthSquared);
            }
        }
        double magneticLimit = options.magnetism() * strength;
        step(translationX, x * magnetism, delta, frequency, 1);
        step(translationY, y * magnetism, delta, frequency, 1);
        double vectorX = translationX.value();
        double vectorY = translationY.value();
        double distanceSquared = vectorX * vectorX + vectorY * vectorY;
        if (distanceSquared > magneticLimit * magneticLimit) {
            double limitScale = magneticLimit / Math.sqrt(distanceSquared);
            visualX = (float) (vectorX * limitScale);
            visualY = (float) (vectorY * limitScale);
        } else {
            visualX = (float) vectorX;
            visualY = (float) vectorY;
        }
    }

    private void advanceToggle(double delta, double frequency) {
        if (triggeredToggle) {
            toggleAttackRemaining = TOGGLE_ATTACK;
            triggeredToggle = false;
        }
        if (toggleAttackRemaining > 0) {
            double attack = Math.min(delta, toggleAttackRemaining);
            step(toggle, 1, attack, frequency * 1.6, 1);
            toggleAttackRemaining -= attack;
            delta -= attack;
        }
        if (toggleAttackRemaining == 0) {
            step(toggle, 0, delta, frequency * 1.28, 1);
        }
    }

    public float scale(double toggleStrength) {
        return (float) (hoverScale.value() * (1 - pressDepth * press.value())
                * (1 + togglePulseScale * toggle.value() * toggleStrength));
    }

    public float scaleX(double toggleStrength) {
        return (float) Math.clamp(scale(toggleStrength) * (1 + 0.25 * pressSquash), 0.25, 2.8);
    }

    public float scaleY(double toggleStrength) {
        return (float) Math.clamp(scale(toggleStrength) * (1 - pressSquash), 0.25, 2.8);
    }

    public float x() { return visualX; }
    public float y() { return (float) (visualY + pressSink); }
    public double highlight() { return highlight.value(); }
    public double focus() { return focus.value(); }
    public double shine() { return shine; }
    public double targetScale() { return hoverScale.target() * (1 - pressDepth * press.target()); }
    public double velocity() { return hoverScale.velocity() - pressDepth * press.velocity(); }

    public boolean isAtRest() {
        return !wasHovered && hoverScale.isAtRest() && press.isAtRest()
                && translationX.isAtRest() && translationY.isAtRest()
                && highlight.isAtRest() && focus.isAtRest() && toggle.isAtRest()
                && toggleAttackRemaining == 0 && !triggeredToggle && shine >= 1;
    }

    public boolean isShineCoolingDown(long now, JuiceConfig.Buttons options) {
        if (!hasShineTime || options.shineOpacity() <= 0 || options.shineChance() <= 0
                || options.shineCooldown() <= 0) {
            return false;
        }
        long cooldownNanos = Math.round(options.shineCooldown() * 1_000_000_000.0);
        return now - lastShineTime < cooldownNanos;
    }

    private static void step(Spring spring, double target, double delta, double frequency, double damping) {
        spring.setTarget(target);
        if (!spring.isAtRest()) {
            spring.advance(delta, frequency, damping);
        }
    }
}
