package com.bossskin;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BossSkinClient implements ClientModInitializer {
    public static final String MOD_ID = "bossskin";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static BossSkinConfig config;

    @Override
    public void onInitializeClient() {
        config = BossSkinConfig.load();
        ClientTickEvents.END_CLIENT_TICK.register(BossSkinManager::tick);
        ClientCommandRegistrationCallback.EVENT.register(BossSkinCommands::register);
        LOGGER.info("Boss Skin yuklendi.");
    }
}
