package dev.juicemod.client.tooltip;

/**
 * Cursor-follow response for a cursor-anchored tooltip.
 *
 * <p>The tooltip corner nearest the cursor trails it on a stiff, critically damped spring, so it stays
 * attached and only lags by a few GUI pixels. The rest of the tooltip is treated as a rigid plate hinged at
 * that corner: the corner's acceleration produces an inertial torque about the hinge and a softer angular
 * spring pulls the plate back to level. A sudden downward move therefore drags the corner along immediately
 * while the far side swings behind it and settles.
 *
 * <p>The state holds no screen or tooltip references and takes monotonic time from the caller.
 */
public final class TooltipFollow {
    private static final double MAX_STEP = 1.0 / 240;
    private static final int MAX_STEPS = 48;
    private static final double MAX_FRAME = 0.1;
    private static final long RESTART_GAP = 250_000_000L;
    /** A tooltip whose nearest corner is farther from the cursor than this is positioned by something else. */
    private static final double ANCHOR_RANGE = 40;
    /** Upper bound for the far corner's travel caused by the swing, in GUI pixels at strength 1. */
    private static final double MAX_EDGE_TRAVEL = 6;
    /** m|r|^2 / I for a uniform rectangle rotating about one of its corners. */
    private static final double PLATE_INERTIA = 0.75;
    /** Scales the physical torque into a restrained visual response. */
    private static final double SWING_GAIN = 0.8;
    private static final double REST_ANGLE = 1e-4;
    private static final double REST_OFFSET = 0.01;

    private boolean active;
    private long previousFrame;
    private double anchorX;
    private double anchorY;
    private double velocityX;
    private double velocityY;
    private double angle;
    private double angularVelocity;

    private float offsetX;
    private float offsetY;
    private float rotation;
    private float pivotX;
    private float pivotY;

    /** Drops all motion so the next sample starts attached and level. */
    public void reset() {
        active = false;
        velocityX = 0;
        velocityY = 0;
        angle = 0;
        angularVelocity = 0;
        offsetX = 0;
        offsetY = 0;
        rotation = 0;
    }

    /**
     * Advances the response for one frame.
     *
     * @param now monotonic time in nanoseconds
     * @param cursorX cursor position in GUI pixels
     * @param cursorY cursor position in GUI pixels
     * @param x tooltip rectangle chosen by the vanilla positioner
     * @param y tooltip rectangle chosen by the vanilla positioner
     * @param width tooltip rectangle width
     * @param height tooltip rectangle height
     * @param speed global speed multiplier
     * @param strength global intensity multiplier
     * @param frequency global spring angular frequency in rad/s
     * @param damping global spring damping ratio
     * @param maxLag furthest the anchor corner may trail the cursor, in GUI pixels
     * @param maxSwingDegrees largest swing angle, further limited by {@link #MAX_EDGE_TRAVEL}
     */
    public void sample(long now, double cursorX, double cursorY, int x, int y, int width, int height,
                       double speed, double strength, double frequency, double damping,
                       double maxLag, double maxSwingDegrees) {
        double left = x;
        double right = (double) x + width;
        double top = y;
        double bottom = (double) y + height;
        pivotX = (float) (Math.abs(cursorX - left) <= Math.abs(cursorX - right) ? left : right);
        pivotY = (float) (Math.abs(cursorY - top) <= Math.abs(cursorY - bottom) ? top : bottom);

        double lag = Math.max(0, maxLag * strength);
        double farCorner = Math.hypot(width, height);
        double swingLimit = farCorner <= 0 ? 0 : Math.min(Math.toRadians(Math.max(0, maxSwingDegrees)) * strength,
                Math.atan(MAX_EDGE_TRAVEL * strength / farCorner));
        boolean anchored = Math.hypot(cursorX - pivotX, cursorY - pivotY) <= ANCHOR_RANGE;
        if (!anchored || speed <= 0 || (lag <= 0 && swingLimit <= 0)) {
            reset();
            return;
        }
        if (!active || now - previousFrame > RESTART_GAP || now < previousFrame) {
            active = true;
            previousFrame = now;
            anchorX = cursorX;
            anchorY = cursorY;
            velocityX = 0;
            velocityY = 0;
            angle = 0;
            angularVelocity = 0;
            present(lag, swingLimit, cursorX, cursorY);
            return;
        }

        double elapsed = Math.min(MAX_FRAME, (now - previousFrame) * 1e-9) * speed;
        previousFrame = now;
        int steps = Math.clamp((int) Math.ceil(elapsed / MAX_STEP), 1, MAX_STEPS);
        double h = elapsed / steps;

        double anchorOmega = Math.clamp(frequency * 1.6, 8, 160);
        double swingOmega = Math.clamp(frequency * 0.6, 4, 60);
        double swingDamping = Math.clamp(damping * 0.6, 0.2, 1);
        // Internal travel is bounded so the anchor returns promptly after a fast flick.
        double travel = 2.5 * Math.max(lag, 1.5);

        double armX = x + width * 0.5 - pivotX;
        double armY = y + height * 0.5 - pivotY;
        double arm2 = Math.max(1, armX * armX + armY * armY);
        double angleBound = 3 * swingLimit;

        for (int i = 0; i < steps; i++) {
            double accelerationX = anchorOmega * anchorOmega * (cursorX - anchorX) - 2 * anchorOmega * velocityX;
            double accelerationY = anchorOmega * anchorOmega * (cursorY - anchorY) - 2 * anchorOmega * velocityY;
            velocityX += accelerationX * h;
            velocityY += accelerationY * h;
            anchorX += velocityX * h;
            anchorY += velocityY * h;
            double dx = anchorX - cursorX;
            double dy = anchorY - cursorY;
            double distance = Math.hypot(dx, dy);
            if (distance > travel) {
                double keep = travel / distance;
                anchorX = cursorX + dx * keep;
                anchorY = cursorY + dy * keep;
            }

            if (swingLimit > 0) {
                // The plate feels the opposite of the hinge acceleration at its center of mass.
                double torque = armX * -accelerationY - armY * -accelerationX;
                double angularAcceleration = SWING_GAIN * PLATE_INERTIA * torque / arm2
                        - swingOmega * swingOmega * angle - 2 * swingDamping * swingOmega * angularVelocity;
                angularVelocity += angularAcceleration * h;
                angle = Math.clamp(angle + angularVelocity * h, -angleBound, angleBound);
            } else {
                angle = 0;
                angularVelocity = 0;
            }
        }

        if (Math.abs(angle) < REST_ANGLE && Math.abs(angularVelocity) < REST_ANGLE * swingOmega
                && Math.hypot(anchorX - cursorX, anchorY - cursorY) < REST_OFFSET
                && Math.hypot(velocityX, velocityY) < REST_OFFSET * anchorOmega) {
            anchorX = cursorX;
            anchorY = cursorY;
            velocityX = 0;
            velocityY = 0;
            angle = 0;
            angularVelocity = 0;
        }
        present(lag, swingLimit, cursorX, cursorY);
    }

    private void present(double lag, double swingLimit, double cursorX, double cursorY) {
        double dx = anchorX - cursorX;
        double dy = anchorY - cursorY;
        double distance = Math.hypot(dx, dy);
        if (lag > 0 && distance > 0) {
            double shown = lag * Math.tanh(distance / lag) / distance;
            offsetX = (float) (dx * shown);
            offsetY = (float) (dy * shown);
        } else {
            offsetX = 0;
            offsetY = 0;
        }
        rotation = swingLimit > 0 ? (float) (swingLimit * Math.tanh(angle / swingLimit)) : 0;
    }

    /** Whether the current frame needs a transform. */
    public boolean isMoving() {
        return offsetX != 0 || offsetY != 0 || rotation != 0;
    }

    public float offsetX() { return offsetX; }
    public float offsetY() { return offsetY; }
    /** Swing angle in radians about {@link #pivotX()}, {@link #pivotY()}; positive is clockwise on screen. */
    public float rotation() { return rotation; }
    public float pivotX() { return pivotX; }
    public float pivotY() { return pivotY; }
}
