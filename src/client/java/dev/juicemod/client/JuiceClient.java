package dev.juicemod.client;

import dev.juicemod.client.config.ConfigManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class JuiceClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ConfigManager.initialize(FabricLoader.getInstance().getConfigDir().resolve("juice.json"));
    }
}
