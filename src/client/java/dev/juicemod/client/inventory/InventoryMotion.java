package dev.juicemod.client.inventory;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

import java.util.List;
import java.util.Locale;

public final class InventoryMotion {
    private static final int TRAIL_SLOTS = 4;
    private static final double MAX_CONTINUOUS_FRAME = 1.5;

    private final FrameClock clock = new FrameClock();
    private final SlotMotion[] slots = new SlotMotion[TRAIL_SLOTS];
    private final Spring pickup = new Spring(0);
    private Item carriedItem;
    private int carriedCount;
    private boolean sampledCarried;
    private boolean wasQuickCrafting;
    private JuiceConfig config;

    public void begin(JuiceConfig nextConfig, long now, Slot hovered, ItemStack carried, boolean quickCrafting,
                      List<Slot> liveSlots, int mouseX, int mouseY) {
        config = nextConfig;
        double seconds = clock.step(now);
        if (seconds > MAX_CONTINUOUS_FRAME) {
            clearMotions();
            seconds = MAX_CONTINUOUS_FRAME;
        }
        int count = carried.getCount();
        Item item = count > 0 ? carried.getItem() : null;
        boolean animatePickup = config.inventory().pickup() && !config.extended().reducedMotion() && !quickCrafting;
        if (sampledCarried && carriedCount == 0 && count > 0 && animatePickup) {
            pickup.snap(1);
            pickup.setTarget(0);
        }
        if (count == 0 || !animatePickup) {
            pickup.snap(0);
        }
        double speed = config.springFrequency() * config.speed();
        pickup.advance(seconds, Math.min(1000, speed * 1.25), 0.85);
        boolean placing = sampledCarried && !quickCrafting && !wasQuickCrafting && carriedCount > 0
            && (item != carriedItem || count < carriedCount);
        if (hovered != null && find(hovered) == null) {
            track(hovered);
        }
        for (SlotMotion motion : slots) {
            if (motion != null && motion.slot != null) {
                boolean targeted = motion.slot == hovered;
                if (!targeted && !isLive(motion.slot, liveSlots)) {
                    motion.detach();
                    continue;
                }
                motion.update(config, seconds, targeted, placing && targeted ? carriedItem : null,
                    targeted && !quickCrafting && !wasQuickCrafting, mouseX, mouseY);
                if (!targeted && motion.isAtRest()) {
                    motion.detach();
                }
            }
        }
        carriedCount = count;
        carriedItem = item;
        sampledCarried = true;
        wasQuickCrafting = quickCrafting;
    }

    public SlotMotion find(Slot slot) {
        for (SlotMotion motion : slots) {
            if (motion != null && motion.slot == slot) {
                return motion;
            }
        }
        return null;
    }

    private static boolean isLive(Slot slot, List<Slot> liveSlots) {
        if (!slot.isActive()) {
            return false;
        }
        int index = slot.index;
        if (index >= 0 && index < liveSlots.size() && liveSlots.get(index) == slot) {
            return true;
        }
        // Creative wrappers may be inserted directly and carry no menu index.
        for (int i = 0; i < liveSlots.size(); i++) {
            if (liveSlots.get(i) == slot) {
                return true;
            }
        }
        return false;
    }

    private void track(Slot slot) {
        int index = 0;
        while (index < slots.length && slots[index] != null && slots[index].slot != null) {
            index++;
        }
        if (index == slots.length) {
            index = 0;
            for (int candidate = 1; candidate < slots.length; candidate++) {
                if (slots[candidate].highlight.value() < slots[index].highlight.value()) {
                    index = candidate;
                }
            }
        }
        if (slots[index] == null) {
            slots[index] = new SlotMotion();
        }
        slots[index].attach(slot);
    }

    public void drawHighlights(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite) {
        double opacity = Math.min(1, config.inventory().slotOpacity() * config.intensity());
        for (SlotMotion motion : slots) {
            if (motion != null && motion.slot != null && motion.slot.isHighlightable()) {
                float alpha = (float) Math.min(1, motion.highlight.value() * opacity);
                if (alpha >= 1F / 255) {
                    graphics.blitSprite(pipeline, sprite, motion.slot.x - 4, motion.slot.y - 4, 24, 24, alpha);
                }
            }
        }
    }

    public void drawDebug(GuiGraphicsExtractor graphics, Font font, Slot hovered, int left, int top, long nanos) {
        SlotMotion motion = hovered == null ? null : find(hovered);
        int active = 0;
        for (SlotMotion candidate : slots) {
            if (candidate != null && candidate.slot != null && !candidate.isAtRest()) {
                active++;
            }
        }
        if (!pickup.isAtRest()) {
            active++;
        }
        graphics.nextStratum();
        String status = String.format(Locale.ROOT, "jUIce inventory | active %d | %.1f us", active, nanos / 1_000.0);
        graphics.text(font, status, 5, graphics.guiHeight() - 13, 0xFFFFFFFF);
        if (motion != null) {
            int x = left + hovered.x;
            int y = top + hovered.y;
            graphics.outline(x, y, 16, 16, 0xA000FFFF);
            Matrix3x2fStack pose = graphics.pose();
            pushItemPose(pose, x, y, motion.dx(), motion.dy(), motion.angle(), motion.scale());
            try {
                graphics.outline(x, y, 16, 16, 0xA0FFFF00);
            } finally {
                pose.popMatrix();
            }
            String values = String.format(Locale.ROOT, "scale %.3f | hover %.2f -> %.0f | velocity %.2f/s",
                motion.scale(), motion.hover.value(), motion.hover.target(), motion.hover.velocity());
            graphics.text(font, values, 5, graphics.guiHeight() - 24, 0xFFFFFFFF);
        }
    }

    public float carriedScale() {
        return (float) Math.clamp(1 + (config.inventory().pickupScale() - 1) * pickup.value() * config.intensity(), 0.35, 2.5);
    }

    public void reset() {
        clock.reset();
        clearMotions();
    }

    private void clearMotions() {
        for (SlotMotion motion : slots) {
            if (motion != null) {
                motion.detach();
            }
        }
        carriedItem = null;
        sampledCarried = false;
        wasQuickCrafting = false;
        pickup.snap(0);
    }

    public static void pushItemPose(Matrix3x2fStack pose, int x, int y, float dx, float dy, float angle, float scale) {
        float centerX = x + 8;
        float centerY = y + 8;
        pose.pushMatrix();
        pose.translate(centerX + dx, centerY + dy).rotate(angle).scale(scale).translate(-centerX, -centerY);
    }

    public static final class SlotMotion {
        private final Spring hover = new Spring(0);
        private final Spring x = new Spring(0);
        private final Spring y = new Spring(0);
        private final Spring highlight = new Spring(0);
        private final Spring impact = new Spring(0);
        private final Spring durability = new Spring(0);
        private Slot slot;
        private Item item;
        private int count;
        private boolean hadBar;
        private boolean sampled;
        private float intensity;
        private float tilt;
        private float hoverScale;
        private float distance;

        private void detach() {
            slot = null;
            item = null;
        }

        private void attach(Slot newSlot) {
            slot = newSlot;
            item = null;
            count = 0;
            hadBar = false;
            sampled = false;
            hover.snap(0);
            x.snap(0);
            y.snap(0);
            highlight.snap(0);
            impact.snap(0);
        }

        private void update(JuiceConfig config, double seconds, boolean targeted, Item placing,
                            boolean allowStackEffects, int mouseX, int mouseY) {
            JuiceConfig.Inventory effects = config.inventory();
            intensity = (float) config.intensity();
            boolean spatial = !config.extended().reducedMotion();
            tilt = spatial ? (float) Math.toRadians(effects.tiltDegrees()) : 0;
            hoverScale = spatial ? (float) effects.hoverScale() - 1 : 0;
            distance = spatial ? (float) effects.magnetism() : 0;

            ItemStack stack = slot.getItem();
            int newCount = stack.getCount();
            Item newItem = newCount > 0 ? stack.getItem() : null;
            boolean entered = item != newItem;
            if (entered || !spatial) {
                impact.snap(0);
            }
            if (spatial && sampled && allowStackEffects && newItem != null) {
                if (effects.placement() && placing == newItem && (entered || newCount > count)) {
                    impact.snap(effects.placementScale() - 1);
                    impact.setTarget(0);
                } else if (effects.stackPulse() && !entered && count != newCount && impact.isAtRest()) {
                    impact.snap(effects.stackPulseScale() - 1);
                    impact.setTarget(0);
                }
            }
            item = newItem;
            count = newCount;
            sampled = true;

            double omega = config.speed() * config.springFrequency();
            double damping = config.dampingRatio();
            boolean overItem = targeted && newCount > 0;
            updateSpring(hover, overItem ? 1 : 0, seconds, omega, damping);
            boolean point = overItem && (distance != 0 || tilt != 0);
            double offsetX = point ? (mouseX - slot.x - 8) / 8.0 : 0;
            double offsetY = point ? (mouseY - slot.y - 8) / 8.0 : 0;
            double normalizer = point ? Math.max(1, Math.hypot(offsetX, offsetY)) : 1;
            updateSpring(x, offsetX / normalizer, seconds, omega, damping);
            updateSpring(y, offsetY / normalizer, seconds, omega, damping);
            updateSpring(highlight, targeted && effects.slotOpacity() > 0 ? 1 : 0, seconds, omega, 1);
            impact.advance(seconds, Math.min(1000, omega * 1.25), damping);

            boolean hasBar = spatial && effects.durability() && stack.isBarVisible();
            if (hasBar) {
                int width = stack.getBarWidth();
                if (entered || !hadBar) {
                    durability.snap(width);
                } else {
                    updateSpring(durability, width, seconds, omega * 0.7, 1);
                }
            }
            hadBar = hasBar;
        }

        private static void updateSpring(Spring spring, double target, double seconds, double omega, double damping) {
            spring.setTarget(target);
            spring.advance(seconds, Math.min(1000, omega), damping);
        }

        private boolean isAtRest() {
            return hover.isAtRest() && x.isAtRest() && y.isAtRest() && highlight.isAtRest()
                && impact.isAtRest() && (!hadBar || durability.isAtRest());
        }

        public boolean hasTransform() {
            return scale() != 1 || dx() != 0 || dy() != 0 || angle() != 0;
        }

        public float scale() {
            return (float) Math.clamp(1 + intensity * (hoverScale * hover.value() + impact.value()), 0.35, 2.5);
        }

        public float dx() {
            return (float) x.value() * distance * intensity;
        }

        public float dy() {
            return (float) y.value() * distance * intensity;
        }

        public float angle() {
            return (float) Math.clamp(x.value() * tilt * intensity, -Math.PI / 3, Math.PI / 3);
        }

        public int barWidth(ItemStack stack) {
            if (!hadBar || item != stack.getItem() || count != stack.getCount()) {
                return -1;
            }
            return Math.clamp((int) Math.round(durability.value()), 0, 13);
        }
    }
}
