package dev.juicemod.client.mixin;

import dev.juicemod.client.screen.JuiceConfigScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(OptionsScreen.class)
abstract class OptionsScreenMixin extends Screen {
    protected OptionsScreenMixin(Component title) {
        super(title);
    }

    @ModifyArg(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/layouts/"
            + "HeaderAndFooterLayout;addToContents(Lnet/minecraft/client/gui/layouts/LayoutElement;)"
            + "Lnet/minecraft/client/gui/layouts/LayoutElement;"))
    private LayoutElement juice$addSettings(LayoutElement contents) {
        if (contents instanceof GridLayout grid) {
            Button button = Button.builder(Component.translatable("juice.config.title"),
                    ignored -> minecraft.gui.setScreen(new JuiceConfigScreen(this))).build();
            int[] count = {0};
            grid.visitChildren(ignored -> count[0]++);
            grid.addChild(button, count[0] / 2, count[0] % 2);
        }
        return contents;
    }
}
