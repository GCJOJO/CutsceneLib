package io.github.gcjojo.cutscenelib.serialization;

import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.github.gcjojo.liblib.tween.Interpolator;
import net.minecraft.resources.ResourceLocation;

public record TrackType<T> (ResourceLocation id, Codec<T> codec, Interpolator<T> interpolator) {
    // Claude Slop
    public T copy(T value) {
        return codec.encodeStart(JsonOps.INSTANCE, value)
                .flatMap(json -> codec.parse(JsonOps.INSTANCE, json))
                .getOrThrow(IllegalStateException::new);
    }
}

