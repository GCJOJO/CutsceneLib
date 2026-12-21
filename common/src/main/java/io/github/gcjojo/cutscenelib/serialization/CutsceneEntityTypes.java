package io.github.gcjojo.cutscenelib.serialization;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneElement;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

// Claude Slop
public class CutsceneEntityTypes {
    private static final Map<ResourceLocation, CutsceneEntityType<?>> REGISTRY = new HashMap<>();

    public static <E extends CutsceneElement> CutsceneEntityType<?> register(CutsceneEntityType<E> type) {
        if (REGISTRY.putIfAbsent(type.id(), type) != null) {
            CutsceneLib.getLogger().warn("Cutscene Entity Type already registered : {}", type.id());
            return REGISTRY.get(type.id());
        }

        REGISTRY.put(type.id(), type);
        return type;
    }

    public static final Codec<CutsceneEntityType<?>> CODEC = ResourceLocation.CODEC.flatXmap(
            id -> Optional.ofNullable(REGISTRY.get(id))
                    .map(DataResult::<CutsceneEntityType<?>>success)
                    .orElseGet(() -> DataResult.error(() -> "Unknown entity type : " + id)),
            type -> DataResult.success(type.id()));

    public static Collection<CutsceneEntityType<?>> all(){
        return Collections.unmodifiableCollection(REGISTRY.values());
    }
}
