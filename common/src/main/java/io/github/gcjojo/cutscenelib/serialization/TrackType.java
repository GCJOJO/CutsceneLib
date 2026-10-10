package io.github.gcjojo.cutscenelib.serialization;

import com.mojang.serialization.Codec;
import io.github.gcjojo.liblib.tween.Interpolator;
import net.minecraft.resources.ResourceLocation;

public record TrackType<T> (ResourceLocation id, Codec<T> codec, Interpolator<T> interpolator) { }

