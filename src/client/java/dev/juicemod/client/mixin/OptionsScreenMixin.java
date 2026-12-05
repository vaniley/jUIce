package dev.juicemod.client.mixin;

import dev.juicemod.client.screen.JuiceConfigScreen;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OptionsScreen.class)
abstract class OptionsScreenMixin extends Screen {
    @Unique private AbstractWidget juice$doneButton;
    @Unique private Button juice$settingsButton;

    protected OptionsScreenMixin(Component title) {
        super(title);
    }

    @ModifyArg(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/layouts/"
            + "HeaderAndFooterLayout;addToFooter(Lnet/minecraft/client/gui/layouts/LayoutElement;)"
            + "Lnet/minecraft/client/gui/layouts/LayoutElement;"))
    private LayoutElement juice$captureDone(LayoutElement footer) {
        juice$doneButton = footer instanceof AbstractWidget widget ? widget : null;
        return footer;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void juice$addSettings(CallbackInfo callback) {
        Component title = Component.translatable("juice.config.title");
        juice$settingsButton = Button.builder(Component.literal("j").withColor(0xF6D878),
                        ignored -> minecraft.gui.setScreen(new JuiceConfigScreen(this)))
                .size(20, 20)
                .tooltip(Tooltip.create(title))
                .createNarration(ignored -> Component.translatable("gui.narrate.button", title))
                .build();
        juice$placeSettingsButton();
        addRenderableWidget(juice$settingsButton);
    }

    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void juice$repositionSettings(CallbackInfo callback) {
        juice$placeSettingsButton();
    }

    @Unique
    private void juice$placeSettingsButton() {
        if (juice$settingsButton == null || juice$doneButton == null) {
            return;
        }
        int x = Math.min(width - 24, juice$doneButton.getRight() + 6);
        juice$settingsButton.setPosition(x, juice$doneButton.getY());
    }
}
