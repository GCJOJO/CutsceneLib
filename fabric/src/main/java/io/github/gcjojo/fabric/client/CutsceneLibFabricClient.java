package io.github.gcjojo.fabric.client;

import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.CutsceneLibClient;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public final class CutsceneLibFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CutsceneLibClient.initClient();

        WorldRenderEvents.START.register((context) -> {
            CutsceneManager.update(context.tickCounter().getGameTimeDeltaTicks());
        });
    }
}
