package dev.juicemod.client.widget;

/** Classifies accepted mouse drags using signed pointer travel in slider track lengths per second. */
public final class SliderImpactGesture {
    private static final long PAUSE_NANOS = 200_000_000;
    private static final double SPEED_WINDOW_SECONDS = 0.035;
    private static final double MIN_TRAVEL = 0.04;
    private double previousX;
    private long previousTime;
    private double recentTravel;
    private double recentTime;
    private int edge;

    public void begin(double mouseX, double value, long now) {
        previousX = mouseX;
        previousTime = now;
        recentTravel = 0;
        recentTime = 0;
        edge = edge(value);
    }

    public double drag(double mouseX, double value, double trackWidth, double threshold, long now) {
        int nextEdge = edge(value);
        boolean arrived = nextEdge != 0 && nextEdge != edge;
        edge = nextEdge;

        long elapsed = now - previousTime;
        double displacement = (mouseX - previousX) / trackWidth;
        previousTime = now;
        previousX = mouseX;
        if (elapsed < 0 || elapsed > PAUSE_NANOS || !Double.isFinite(displacement)) {
            recentTravel = 0;
            recentTime = 0;
            return 0;
        }
        double seconds = Math.max(0.001, elapsed * 1e-9);
        double retained = Math.exp(-seconds / SPEED_WINDOW_SECONDS);
        recentTravel = recentTravel * retained + displacement;
        recentTime = recentTime * retained + seconds;
        if (!arrived || nextEdge * displacement <= 0 || nextEdge * recentTravel < MIN_TRAVEL) {
            return 0;
        }
        double speed = nextEdge * recentTravel / recentTime;
        if (speed < threshold) {
            return 0;
        }
        return nextEdge * Math.min(1, 0.65 + 0.35 * (speed / threshold - 1));
    }

    private static int edge(double value) {
        return value <= 0 ? -1 : value >= 1 ? 1 : 0;
    }
}
