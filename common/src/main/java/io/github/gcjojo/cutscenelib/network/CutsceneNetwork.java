package io.github.gcjojo.cutscenelib.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.cutscenelib.network.payloads.CutsceneFinishedPayload;
import io.github.gcjojo.cutscenelib.network.payloads.PlayCutscenePayload;
import io.github.gcjojo.cutscenelib.network.payloads.PlayerCutsceneIdsPayload;
import io.github.gcjojo.liblib.api.CutsceneLibAPI;
import net.fabricmc.api.EnvType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

public class CutsceneNetwork {

    public static void registerPackets() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, PlayerCutsceneIdsPayload.TYPE, PlayerCutsceneIdsPayload.STREAM_CODEC, (payload, context) -> {
            context.queue(() -> {
                UUID playerId = context.getPlayer().getUUID();
                CutsceneManager.cutsceneIdsByPlayers.put(playerId, payload.cutsceneIds());
            });
        });

        NetworkManager.registerReceiver(NetworkManager.Side.C2S, CutsceneFinishedPayload.TYPE, CutsceneFinishedPayload.STREAM_CODEC, (payload, context) -> {
            context.queue(() -> {
                Player player = context.getPlayer();
                if(player instanceof ServerPlayer serverPlayer)
                    CutsceneLibAPI.CUTSCENE_COMPLETED.invoker().onCutsceneCompleted(serverPlayer, payload.cutsceneId());
            });
        });

        if (Platform.getEnv() == EnvType.CLIENT) return;

        NetworkManager.registerS2CPayloadType(PlayCutscenePayload.TYPE, PlayCutscenePayload.STREAM_CODEC);
    }

    public static void registerClientListeners() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, PlayCutscenePayload.TYPE, PlayCutscenePayload.STREAM_CODEC, (payload, context) -> {
            context.queue(() -> CutsceneManager.playCutscene(payload.cutsceneId(), payload.anchorPos(), payload.anchorRot()));
        });
    }

}
