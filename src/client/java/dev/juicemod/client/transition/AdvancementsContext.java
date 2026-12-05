package dev.juicemod.client.transition;

/** Holds the currently hovered advancement widget for the duration of tab content rendering. */
public final class AdvancementsContext {
    private static Object hoveredWidget;

    private AdvancementsContext() {
    }

    public static Object hoveredWidget() {
        return hoveredWidget;
    }

    public static void setHoveredWidget(Object widget) {
        hoveredWidget = widget;
    }
}
