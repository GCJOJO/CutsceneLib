package io.github.gcjojo.cutscenelib.cutscene;

import dev.architectury.networking.NetworkManager;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.network.CutsceneNetwork;
import io.github.gcjojo.cutscenelib.network.payloads.CutsceneFinishedPayload;
import io.github.gcjojo.cutscenelib.network.payloads.PlayCutscenePayload;
import io.github.gcjojo.liblib.CameraChunkLoader;
import io.github.gcjojo.liblib.CameraManager;
import io.github.gcjojo.liblib.LibLib;
import io.github.gcjojo.liblib.api.CutsceneLibAPI;
import io.github.gcjojo.liblib.network.LibLibNetwork;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;

public class CutsceneManager {
    @Getter
    @Setter
    public static Map<ResourceLocation, Cutscene> cutscenes = new HashMap<>();

    @Getter
    @Setter
    public static boolean isEditor = false;

    @Getter
    @Setter
    public static Map<UUID, List<ResourceLocation>> cutsceneIdsByPlayers = new HashMap<>();

    public static Cutscene currentCutscene = null;

    private static boolean playing = false;

    public static void update(float deltaTime) {
        if(currentCutscene != null && playing && !isEditor) {
            currentCutscene.updateCutscene(deltaTime);
            if(currentCutscene.hasFinished())
                onCutsceneFinished();
        }
    }

    public static void onCutsceneFinished() {
        ResourceLocation cutsceneId = currentCutscene.getId();
        playing = false;

        currentCutscene.deactivate();
        currentCutscene = null;

        LibLib.setHideHand(false);
        LibLib.setHideHud(false);

        LibLib.setLockMouseInput(false);
        LibLib.setLockKeyboardInput(false);

        if(NetworkManager.canServerReceive(CutsceneFinishedPayload.TYPE))
            NetworkManager.sendToServer(new CutsceneFinishedPayload(cutsceneId));
        CutsceneLibAPI.LOCAL_CUTSCENE_COMPLETED.invoker().onLocalCutsceneCompleted(cutsceneId);
    }

    public static void playCutscene(ResourceLocation cutsceneId) {
        playCutscene(cutsceneId, Vec3.ZERO, new Vector3f(0f));
    }

    public static void playCutscene(ResourceLocation cutsceneId, Vec3 anchorPosition) {
        playCutscene(cutsceneId, anchorPosition, new Vector3f(0f));
    }

    public static void playCutscene(ResourceLocation cutsceneId, Vec3 anchorPosition, Vector3f anchorRotation) {
        if(!cutscenes.containsKey(cutsceneId))
            return;

        if(currentCutscene != null) currentCutscene.deactivate();
        currentCutscene = cutscenes.get(cutsceneId).copy();
        playing = true;
        //LocalPlayer player = Minecraft.getInstance().player;
        //if(player == null) return;
        //Cutscene.AnchorPoint anchor = new Cutscene.AnchorPoint(player.position(), new Vector3f(player.getXRot(), player.getYRot(), 0));
        Cutscene.AnchorPoint anchor = new Cutscene.AnchorPoint(anchorPosition, anchorRotation);
        currentCutscene.setAnchor(anchor);
        currentCutscene.activate();

        LibLib.setHideHand(true);
        LibLib.setHideHud(true);

        LibLib.setLockMouseInput(true);
        LibLib.setLockKeyboardInput(true);
    }

    public static void sendCutsceneToPlayer(ServerPlayer player, ResourceLocation cutsceneId) {
        sendCutsceneToPlayer(player, cutsceneId, Vec3.ZERO, new Vector3f(0f));
    }

    public static void sendCutsceneToPlayer(ServerPlayer player, ResourceLocation cutsceneId, Vec3 anchorPos, Vector3f anchorRot) {
        CameraChunkLoader.allow(player);
        NetworkManager.sendToPlayer(player, new PlayCutscenePayload(cutsceneId, anchorPos, anchorRot));
    }

    public static void sendCutsceneToPlayer(Collection<ServerPlayer> players, ResourceLocation cutsceneId) {
        sendCutsceneToPlayers(players, cutsceneId, Vec3.ZERO, new Vector3f(0f));
    }

    public static void sendCutsceneToPlayers(Collection<ServerPlayer> players, ResourceLocation cutsceneId, Vec3 anchorPos, Vector3f anchorRot) {
        players.forEach(CameraChunkLoader::allow);
        NetworkManager.sendToPlayers(players, new PlayCutscenePayload(cutsceneId, anchorPos, anchorRot));
    }

    public static List<ResourceLocation> getAvailableCutscenesForPlayer(UUID playerUUID) {
        if(!cutsceneIdsByPlayers.containsKey(playerUUID))
            return List.of();
        return cutsceneIdsByPlayers.get(playerUUID);
    }
}
