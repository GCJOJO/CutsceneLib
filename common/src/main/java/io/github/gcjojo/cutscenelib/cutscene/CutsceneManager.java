package io.github.gcjojo.cutscenelib.cutscene;

import dev.architectury.networking.NetworkManager;
import io.github.gcjojo.cutscenelib.network.payloads.StartCutscenePayload;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

public class CutsceneManager {
    @Getter
    @Setter
    public static Map<ResourceLocation, Cutscene> cutscenes = new HashMap<>();

    public static Cutscene currentCutscene = null;

    public static void update(float deltaTicks) {
        if(currentCutscene != null)
            currentCutscene.updateCutscene(deltaTicks);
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
    }

    public static void sendCutsceneToPlayer(ServerPlayer player) {
        NetworkManager.sendToPlayer(player, new StartCutscenePayload());
    }

}
