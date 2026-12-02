package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.list.ListScrollAccess;
import dev.juicemod.client.list.ListScrollMotion;
import dev.juicemod.client.widget.WidgetVisuals;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractScrollArea.class)
abstract class ListScrollMixin implements ListScrollAccess {
    @Shadow private boolean scrolling;
    @Shadow protected abstract boolean scrollable();
    @Shadow protected abstract boolean isOverScrollbar(double x, double y);
    @Shadow protected abstract int scrollBarX();
    @Shadow protected abstract int scrollerHeight();
    @Shadow public abstract int scrollbarWidth();
    @Shadow public abstract int scrollBarY();
    @Unique private ListScrollMotion juice$wheel;
    @Unique private boolean juice$applying;
    @Unique private Spring juice$thumb;
    @Unique private FrameClock juice$thumbClock;

    @WrapOperation(method = "mouseScrolled", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/AbstractScrollArea;setScrollAmount(D)V"))
    private void juice$wheelScroll(AbstractScrollArea area, double requested, Operation<Void> original) {
        JuiceConfig config = ConfigManager.current();
        if (!(area instanceof AbstractSelectionList<?>) || !juice$smoothing(config) || !scrollable()) {
            original.call(area, requested);
            return;
        }
        if (scrolling) {
            juice$wheel = null;
            return;
        }
        double distance = requested - area.scrollAmount();
        if (distance == 0 || !Double.isFinite(distance)) {
            return;
        }
        boolean starting = juice$wheel == null;
        if (starting) {
            juice$wheel = new ListScrollMotion(area.scrollAmount(), System.nanoTime());
        }
        juice$wheel.add(distance, area.maxScrollAmount(), config.extended().listOverscroll() * config.intensity());
        if (starting) {
            double first = juice$wheel.prime();
            if (first != area.scrollAmount()) {
                juice$applying = true;
                try {
                    original.call(area, first);
                } finally {
                    juice$applying = false;
                }
            }
        }
    }

    @Inject(method = "setScrollAmount", at = @At("HEAD"))
    private void juice$externalScroll(double amount, CallbackInfo callback) {
        if (!juice$applying) {
            juice$wheel = null;
        }
    }

    @Inject(method = "updateScrolling", at = @At("HEAD"))
    private void juice$stopForClick(MouseButtonEvent event, CallbackInfoReturnable<Boolean> callback) {
        juice$wheel = null;
    }

    @Override
    public void juice$advanceScroll() {
        if (juice$wheel == null) {
            return;
        }
        JuiceConfig config = ConfigManager.current();
        AbstractScrollArea area = (AbstractScrollArea) (Object) this;
        if (!juice$smoothing(config) || scrolling) {
            if (!scrolling) {
                double target = juice$wheel.target(area.maxScrollAmount());
                if (target != area.scrollAmount()) {
                    juice$applying = true;
                    try {
                        area.setScrollAmount(target);
                    } finally {
                        juice$applying = false;
                    }
                }
            }
            juice$wheel = null;
            return;
        }
        double amount = juice$wheel.advance(area.maxScrollAmount(), System.nanoTime(), config.speed(),
                config.extended().listScrollFrequency() / Math.sqrt(config.intensity()));
        boolean atRest = juice$wheel.isAtRest();
        if (Math.abs(amount - area.scrollAmount()) > 1e-4 || atRest && amount != area.scrollAmount()) {
            juice$applying = true;
            try {
                area.setScrollAmount(amount);
            } finally {
                juice$applying = false;
            }
        }
        if (atRest) {
            juice$wheel = null;
        }
    }

    @Override
    public float juice$overscrollOffset() {
        return juice$wheel == null ? 0 : juice$wheel.overscrollOffset();
    }

    @Inject(method = "extractScrollbar", at = @At("RETURN"))
    private void juice$thumbHighlight(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo callback) {
        if (!((Object) this instanceof AbstractSelectionList<?>)) {
            return;
        }
        JuiceConfig config = ConfigManager.current();
        if (!config.enabled() || !config.extended().lists() || config.intensity() == 0 || !scrollable()
                || !Minecraft.getInstance().isWindowActive()) {
            juice$thumb = null;
            juice$thumbClock = null;
            return;
        }
        double target = scrolling ? 1 : isOverScrollbar(mouseX, mouseY) ? 0.75 : juice$wheel == null ? 0 : 0.45;
        if (juice$thumb == null) {
            if (target == 0) {
                return;
            }
            juice$thumb = new Spring(0);
            juice$thumbClock = new FrameClock();
        }
        juice$thumb.setTarget(target);
        double age = juice$thumbClock.step(System.nanoTime());
        if (age > 1) {
            juice$thumb.snap(target);
        }
        double brightness = juice$thumb.advance(age * config.speed(), 27, 1);
        int tint = WidgetVisuals.white(brightness * config.intensity() * 0.10);
        int width = scrollbarWidth();
        int height = scrollerHeight();
        if (tint != 0 && width > 2 && height > 2) {
            int x = scrollBarX();
            int y = scrollBarY();
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, tint);
        }
        if (target == 0 && juice$thumb.isAtRest()) {
            juice$thumb = null;
            juice$thumbClock = null;
        }
    }

    @Unique
    private static boolean juice$smoothing(JuiceConfig config) {
        return config.enabled() && config.extended().lists() && config.intensity() >= 0.05
                && !config.extended().reducedMotion() && Minecraft.getInstance().isWindowActive();
    }
}
