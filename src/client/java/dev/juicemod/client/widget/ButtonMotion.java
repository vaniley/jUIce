package dev.juicemod.client.widget;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;
import net.minecraft.client.gui.components.AbstractButton;

/** Visual state only. The widget's layout, hover test, and action are owned by Minecraft. */
public final class ButtonMotion {
    private static final double PRESS_HOLD = 0.065;
    private static final double TOGGLE_ATTACK = 0.060;
    private final FrameClock clock = new FrameClock();
    private final Spring hoverScale = new Spring(1);
    private final Spring pressScale = new Spring(1);
    private final Spring translationX = new Spring(0);
    private final Spring translationY = new Spring(0);
    private final Spring highlight = new Spring(0);
    private final Spring focus = new Spring(0);
    private final Spring toggle = new Spring(0);
    private boolean wasHovered;
    private boolean pressing;
    private boolean mousePress;
    private boolean sampledPress;
    private long pressStart;
    private boolean triggeredToggle;
    private double toggleAttackRemaining;
    private double shine = 1;
    private float visualX;
    private float visualY;

    public void press(long now, boolean mouse) {
        pressing = true;
        mousePress = mouse;
        sampledPress = false;
        pressStart = now;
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
            pressScale.snap(1);
            translationX.snap(0);
            translationY.snap(0);
            highlight.snap(0);
            focus.snap(0);
            toggle.snap(0);
            toggleAttackRemaining = 0;
            shine = 1;
            delta = 1.5 * config.speed();
            if ((now - pressStart) * 1e-9 > 1) {
                pressing = false;
            }
        }
        step(highlight, hovered ? options.highlightOpacity() * strength : 0, delta, frequency, 1);
        step(focus, focused ? options.focusOpacity() * strength : 0, delta, frequency, 1);
        if (config.extended().reducedMotion()) {
            hoverScale.snap(1);
            pressScale.snap(1);
            translationX.snap(0);
            translationY.snap(0);
            toggle.snap(0);
            toggleAttackRemaining = 0;
            triggeredToggle = false;
            pressing = false;
            visualX = visualY = 0;
            shine = 1;
            wasHovered = hovered;
            return;
        }
        if (hovered && !wasHovered && options.shineOpacity() > 0) {
            shine = 0;
        } else if (shine < 1) {
            shine = Math.min(1, shine + delta / 0.55);
        }
        wasHovered = hovered;

        step(hoverScale, hovered ? 1 + (options.hoverScale() - 1) * strength : 1, delta,
                frequency * (hovered ? 1 : 0.82), damping);
        advancePress(config, mouseDown, now, delta, frequency, damping);
        advanceToggle(delta, frequency);

        double magnetism = hovered ? options.magnetism() * strength : 0;
        double x = 0;
        double y = 0;
        if (magnetism > 0) {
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

    private void advancePress(JuiceConfig config, boolean mouseDown, long now, double delta, double frequency,
                              double damping) {
        if (pressing) {
            double age = Math.max(0, (now - pressStart) * 1e-9 * config.speed());
            double stepTime = sampledPress ? Math.min(delta, age) : age;
            double pressedScale = 1 + (config.buttons().pressScale() - 1) * config.intensity();
            sampledPress = true;
            if (age < PRESS_HOLD || (mousePress && mouseDown)) {
                step(pressScale, pressedScale, stepTime, frequency * 3, 1);
                return;
            }
            // Integrate an input that began and ended between two rendered frames.
            double ageAtStart = age - stepTime;
            double attack = Math.clamp(PRESS_HOLD - ageAtStart, 0, stepTime);
            step(pressScale, pressedScale, attack, frequency * 3, 1);
            delta = stepTime - attack;
            pressing = false;
        }
        step(pressScale, 1, delta, frequency * 1.15, damping);
    }

    private void advanceToggle(double delta, double frequency) {
        if (triggeredToggle) {
            toggleAttackRemaining = TOGGLE_ATTACK;
            triggeredToggle = false;
            return;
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
        return (float) (hoverScale.value() * pressScale.value() * (1 + 0.025 * toggle.value() * toggleStrength));
    }

    public float x() { return visualX; }
    public float y() { return visualY; }
    public double highlight() { return highlight.value(); }
    public double focus() { return focus.value(); }
    public double shine() { return shine; }
    public double targetScale() { return hoverScale.target() * pressScale.target(); }
    public double velocity() { return hoverScale.velocity() + pressScale.velocity(); }

    private static void step(Spring spring, double target, double delta, double frequency, double damping) {
        spring.setTarget(target);
        if (!spring.isAtRest()) {
            spring.advance(delta, frequency, damping);
        }
    }
}
