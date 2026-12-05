package dev.juicemod.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.widget.RenderTransforms;
import dev.juicemod.client.widget.TabHoverMotion;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Animates hover, selection lift, and click bounce on creative inventory category tabs. */
@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeTabsMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
    @Shadow
    private static CreativeModeTab selectedTab;

    @Shadow
    private int getTabX(CreativeModeTab tab) {
        throw new AssertionError();
    }

    @Unique
    private final Map<CreativeModeTab, TabHoverMotion> juice$tabMotions = new IdentityHashMap<>();

    private CreativeTabsMixin(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "selectTab", at = @At("HEAD"))
    private void juice$onSelectTab(CreativeModeTab tab, CallbackInfo callback) {
        if (tab == null || tab == selectedTab) {
            return;
        }
        JuiceConfig config = ConfigManager.current();
        TabHoverMotion motion = juice$tabMotions.computeIfAbsent(tab, ignored -> new TabHoverMotion());
        boolean isTop = tab.row() == CreativeModeTab.Row.TOP;
        motion.pulse(-0.05, isTop ? -2.0 : 2.0, config, config.extended().containers());
    }

    @Inject(method = "removed", at = @At("RETURN"))
    private void juice$clearTabs(CallbackInfo callback) {
        juice$tabMotions.clear();
    }

    @WrapMethod(method = "extractTabButton")
    private void juice$animateCreativeTab(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                          CreativeModeTab tab, Operation<Void> original) {
        JuiceConfig config = ConfigManager.current();
        if (!config.enabled() || config.intensity() <= 0 || config.extended().reducedMotion() || !config.extended().containers()) {
            original.call(graphics, mouseX, mouseY, tab);
            return;
        }

        boolean isSelected = tab == selectedTab;
        boolean isTop = tab.row() == CreativeModeTab.Row.TOP;
        int x = leftPos + getTabX(tab);
        int y = topPos - (isTop ? 28 : -(imageHeight - 4));
        boolean hovered = mouseX >= x + 3 && mouseX < x + 24 && mouseY >= y + 3 && mouseY < y + 30;

        TabHoverMotion motion = juice$tabMotions.computeIfAbsent(tab, ignored -> new TabHoverMotion());
        double lift = isTop ? -1.5 : 1.5;
        TabHoverMotion.Pose pose = motion.advance(
            hovered, isSelected, 0.04, lift, config.extended().containers(), config, System.nanoTime()
        );
        if (pose.isIdentity()) {
            original.call(graphics, mouseX, mouseY, tab);
            return;
        }

        RenderTransforms.pushCentered(graphics, x + 13f, y + 16f, pose);
        try {
            original.call(graphics, mouseX, mouseY, tab);
        } finally {
            graphics.pose().popMatrix();
        }
    }
}
