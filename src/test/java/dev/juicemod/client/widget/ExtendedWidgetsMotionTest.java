package dev.juicemod.client.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.config.Preset;
import dev.juicemod.client.transition.AdvancementsMotion;
import dev.juicemod.client.transition.ContainerArrival;
import org.junit.jupiter.api.Test;

class ExtendedWidgetsMotionTest {
    private static final long STEP_NS = 16_000_000L;

    @Test
    void containerArrivalAndRecipeBookSettleQuickly() {
        JuiceConfig config = JuiceConfig.defaults();
        long start = 2_000_000_000L;

        ContainerArrival arrival = new ContainerArrival(start, config);
        assertFalse(arrival.isDone());
        assertTrue(arrival.scale() < 1f && arrival.offsetY() > 0f);
        arrival.advance(start + 40_000_000L, config);
        assertTrue(arrival.scale() > 0.96f && arrival.scale() < 1f);
        arrival.advance(start + 250_000_000L, config);
        assertTrue(arrival.isDone());
        assertEquals(1f, arrival.scale(), 0.0001f);
        assertEquals(0f, arrival.offsetY(), 0.0001f);

        JuiceConfig containersOff = config.select(Preset.REDUCED_MOTION);
        ContainerArrival disabled = new ContainerArrival(start, containersOff);
        assertTrue(disabled.isDone());

        RecipeBookMotion recipeBook = new RecipeBookMotion();
        recipeBook.advance(config, start);
        recipeBook.setVisible(true, config);
        float slideOffset = recipeBook.advance(config, start + STEP_NS);
        assertTrue(slideOffset < 0f, "recipe book should slide in from the left when opened");
        for (int i = 2; i < 80; i++) {
            recipeBook.advance(config, start + i * STEP_NS);
        }
        assertEquals(0f, recipeBook.advance(config, start + 80 * STEP_NS), 0.05f);
    }

    @Test
    void furnaceSmoothsLitAndBurnButSnapsWhenCycleResets() {
        JuiceConfig config = JuiceConfig.defaults();
        FurnaceMotion furnace = new FurnaceMotion();
        long now = 3_000_000_000L;

        furnace.beginFrame(now, config);
        assertEquals(0.9f, furnace.sampleBurn(0.9f, config), 0.001f);

        furnace.beginFrame(now + STEP_NS, config);
        float rising = furnace.sampleBurn(0.95f, config);
        assertTrue(rising > 0.9f && rising < 0.95f);

        furnace.beginFrame(now + 2 * STEP_NS, config);
        float wrapped = furnace.sampleBurn(0.0f, config);
        assertEquals(0f, wrapped, 0.001f, "completed smelt cycle reset should snap to zero instead of rewinding");

        furnace.beginFrame(now + 3 * STEP_NS, config);
        assertEquals(1.0f, furnace.sampleLit(1.0f, config), 0.001f);
        furnace.beginFrame(now + 4 * STEP_NS, config);
        float litDecay = furnace.sampleLit(0.5f, config);
        assertTrue(litDecay > 0.5f && litDecay < 1.0f);
    }

    @Test
    void tabsHoverAndAdvancementsScrollCoastsSmoothly() {
        JuiceConfig config = JuiceConfig.defaults();
        long now = 4_000_000_000L;

        TabHoverMotion hover = new TabHoverMotion();
        hover.advance(false, false, 0.05, -1.5, true, config, now);
        TabHoverMotion.Pose pose = hover.advance(true, true, 0.05, -1.5, true, config, now + STEP_NS);
        assertTrue(pose.scale() > 1f && pose.offsetY() < 0f);

        AdvancementsMotion adv = new AdvancementsMotion();
        adv.advance(config, now);
        adv.onDrag(10, 4, config, now + STEP_NS);
        adv.onDrag(12, 6, config, now + 2 * STEP_NS);
        adv.onRelease(config, now + 2 * STEP_NS + 2_000_000L);
        AdvancementsMotion.ScrollStep coast = adv.advance(config, now + 3 * STEP_NS);
        assertTrue(coast.dx() > 0 && coast.dy() > 0, "drag release should coast with momentum");

        adv.clearInertia();
        assertTrue(adv.queueWheelScroll(16, -32, config));
        double totalX = 0;
        double totalY = 0;
        for (int i = 4; i < 60; i++) {
            AdvancementsMotion.ScrollStep step = adv.advance(config, now + i * STEP_NS);
            totalX += step.dx();
            totalY += step.dy();
        }
        assertEquals(16.0, totalX, 0.1);
        assertEquals(-32.0, totalY, 0.1);
    }
}
