package io.github.gcjojo.cutscenelib.cutscene;

import dev.architectury.networking.NetworkManager;
import io.github.gcjojo.cutscenelib.network.payloads.PlayCutscenePayload;
import io.github.gcjojo.liblib.CameraManager;
import io.github.gcjojo.liblib.LibLib;
import io.github.gcjojo.liblib.network.LibLibNetwork;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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

    public static void update(float deltaTime) {
        if(currentCutscene != null && !isEditor) {
            currentCutscene.updateCutscene(deltaTime);
            if(currentCutscene.hasFinished())
                onCutsceneFinished();
        }
    }

    public static void onCutsceneFinished() {
        currentCutscene.deactivate();
        currentCutscene = null;

        LibLib.setHideHand(false);
        LibLib.setHideHud(false);

        LibLib.setLockMouseInput(false);
        LibLib.setLockKeyboardInput(false);
    }

    public static void playCutscene(ResourceLocation cutsceneId) {
        if(!cutscenes.containsKey(cutsceneId))
            return;

        currentCutscene = cutscenes.get(cutsceneId).copy();
        LocalPlayer player = Minecraft.getInstance().player;
        if(player == null) return;
        Cutscene.AnchorPoint anchor = new Cutscene.AnchorPoint(player.position(), new Vector3f(player.getXRot(), player.getYRot(), 0));
        currentCutscene.setAnchor(anchor);
        currentCutscene.activate();

        LibLib.setHideHand(true);
        LibLib.setHideHud(true);

        LibLib.setLockMouseInput(true);
        LibLib.setLockKeyboardInput(true);
    }

    public static void sendCutsceneToPlayer(ServerPlayer player, ResourceLocation cutsceneId) {
        NetworkManager.sendToPlayer(player, new PlayCutscenePayload(cutsceneId));
    }

    public static void sendCutsceneToPlayers(Collection<ServerPlayer> players, ResourceLocation cutsceneId) {
        NetworkManager.sendToPlayers(players, new PlayCutscenePayload(cutsceneId));
    }

    public static List<ResourceLocation> getAvailableCutscenesForPlayer(UUID playerUUID) {
        if(!cutsceneIdsByPlayers.containsKey(playerUUID))
            return List.of();
        return cutsceneIdsByPlayers.get(playerUUID);
    }
}
