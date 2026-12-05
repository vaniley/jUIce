package dev.juicemod.client.mixin;

import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.screen.JuiceConfigScreen;
import dev.juicemod.client.transition.ScreenArrival;
import dev.juicemod.client.transition.ScreenArrivalTarget;
import dev.juicemod.client.widget.SliderImpactPresentation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiScreenTransitionMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private Screen screen;

    @Inject(method = "setScreen", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
        target = "Lnet/minecraft/client/gui/Gui;screen:Lnet/minecraft/client/gui/screens/Screen;"))
    private void juice$onScreenChange(Screen next, CallbackInfo callback) {
        if (next == screen) {
            return;
        }
        SliderImpactPresentation.cancel();
        if (screen != null) {
            ((ScreenArrivalTarget) screen).juice$setArrival(null);
            ((ScreenArrivalTarget) screen).juice$setContainerArrival(null);
        }
        JuiceConfig config = ConfigManager.current();
        boolean eligible = config.enabled() && config.intensity() > 0
            && !config.extended().reducedMotion() && minecraft.isWindowActive();
        if (next instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) {
            if (eligible && config.extended().containers()) {
                ((ScreenArrivalTarget) next).juice$setContainerArrival(new dev.juicemod.client.transition.ContainerArrival(System.nanoTime(), config));
            }
            return;
        }
        if (!(next instanceof TitleScreen || next instanceof PauseScreen || next instanceof OptionsScreen
            || next instanceof OptionsSubScreen || next instanceof JoinMultiplayerScreen
            || next instanceof SelectWorldScreen || next instanceof CreateWorldScreen
            || next instanceof PackSelectionScreen || next instanceof JuiceConfigScreen)) {
            return;
        }
        if (eligible && config.extended().transitions()) {
            ((ScreenArrivalTarget) next).juice$setArrival(new ScreenArrival(System.nanoTime(), config));
        }
    }
}
