package dev.juicemod.client.list;

import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

public final class ListHighlight {
    private final FrameClock clock = new FrameClock();
    private final Spring currentOpacity = new Spring(0);
    private final Spring lastOpacity = new Spring(0);
    private Object current;
    private Object last;

    public void advance(Object hovered, long now, double speed) {
        double delta = clock.step(now) * speed;
        if (current != hovered) {
            double startingOpacity = last == hovered ? lastOpacity.value() : 0;
            if (current != null || last == hovered) {
                last = current;
                lastOpacity.snap(currentOpacity.value());
                lastOpacity.setTarget(0);
            }
            current = hovered;
            currentOpacity.snap(startingOpacity);
            currentOpacity.setTarget(hovered == null ? 0 : 1);
        }
        if (delta > 1) {
            currentOpacity.snap(currentOpacity.target());
            lastOpacity.snap(0);
        } else {
            currentOpacity.advance(delta, 34, 1);
            lastOpacity.advance(delta, 30, 1);
        }
        if (lastOpacity.isAtRest()) {
            last = null;
        }
    }

    public double opacity(Object entry) {
        if (entry == current) {
            return currentOpacity.value();
        }
        return entry == last ? lastOpacity.value() : 0;
    }

    public boolean idle() { return current == null && last == null; }
}
