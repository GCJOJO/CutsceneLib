package io.github.gcjojo.cutscenelib.api;

import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.liblib.api.CutsceneLibAPI;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Collection;

public class CutsceneLibAPIImpl extends CutsceneLibAPI {
    @Override
    public void playCutsceneLocal(ResourceLocation cutsceneId) {
        CutsceneManager.playCutscene(cutsceneId);
    }

    @Override
    public void playCutsceneLocal(ResourceLocation cutsceneId, Vec3 anchorPosition, Vector3f anchorRotation) {
        CutsceneManager.playCutscene(cutsceneId, anchorPosition, anchorRotation);
    }

    @Override
    public void playCutscene(ServerPlayer player, ResourceLocation cutsceneId) {
        playCutscene(player, cutsceneId, Vec3.ZERO, new Vector3f(0f));
    }

    @Override
    public void playCutscene(ServerPlayer player, ResourceLocation cutsceneId, Vec3 anchorPosition, Vector3f anchorRotation) {
        CutsceneManager.sendCutsceneToPlayer(player, cutsceneId, anchorPosition, anchorRotation);
    }

    @Override
    public void playCutscene(Collection<ServerPlayer> players, ResourceLocation cutsceneId) {
        playCutscene(players, cutsceneId, Vec3.ZERO, new Vector3f(0f));
    }

    @Override
    public void playCutscene(Collection<ServerPlayer> players, ResourceLocation cutsceneId, Vec3 anchorPosition, Vector3f anchorRotation) {
        CutsceneManager.sendCutsceneToPlayers(players, cutsceneId, anchorPosition, anchorRotation);
    }
}
