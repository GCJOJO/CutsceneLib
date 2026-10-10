package io.github.gcjojo.cutscenelib.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.cutscenelib.network.payloads.StartCutscenePayload;
import net.fabricmc.api.EnvType;

public class CutsceneNetwork {

    public static void registerPackets() {
        if (Platform.getEnv() == EnvType.CLIENT) return;

        NetworkManager.registerS2CPayloadType(StartCutscenePayload.TYPE, StartCutscenePayload.STREAM_CODEC);
    }

    public static void registerClientListeners() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, StartCutscenePayload.TYPE, StartCutscenePayload.STREAM_CODEC, (payload, context) -> {
            var cutscenes = CutsceneManager.getCutscenes();
            var cutsceneArr = cutscenes.keySet().stream().toList();
            context.queue(() -> CutsceneManager.playCutscene(cutsceneArr.getFirst()));
        });
    }

}
