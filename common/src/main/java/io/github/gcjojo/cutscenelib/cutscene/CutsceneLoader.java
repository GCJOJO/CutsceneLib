package io.github.gcjojo.cutscenelib.cutscene;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.HashMap;
import java.util.Map;

public class CutsceneLoader extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();

    public CutsceneLoader() {
        super(GSON, "cutscenes");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resourceManager, ProfilerFiller profilerFiller) {
        Map<ResourceLocation, Cutscene> cutscenes = new HashMap<>();

        files.forEach((id, json) -> {
            Cutscene.codec(id).parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(error -> CutsceneLib.getLogger().error("Invalid Cutscene {} : {}", id, error))
                    .ifPresent(cutscene -> cutscenes.put(id, cutscene));
        });

        CutsceneManager.setCutscenes(cutscenes);
    }
}
