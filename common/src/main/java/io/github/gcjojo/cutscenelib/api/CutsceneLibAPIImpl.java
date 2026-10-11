package io.github.gcjojo.cutscenelib.api;

import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.liblib.api.CutsceneLibAPI;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class CutsceneLibAPIImpl extends CutsceneLibAPI {
    @Override
    public void playCutscene(ServerPlayer player, ResourceLocation cutsceneId) {
        CutsceneManager.sendCutsceneToPlayer(player, cutsceneId);
    }

    @Override
    public void playCutscene(Collection<ServerPlayer> players, ResourceLocation cutsceneId) {
        CutsceneManager.sendCutsceneToPlayers(players, cutsceneId);
    }
}
