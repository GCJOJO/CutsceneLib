package io.github.gcjojo.cutscenelib.serialization;

import com.mojang.serialization.MapCodec;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneElement;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

public record CutsceneEntityType<E extends CutsceneElement>(ResourceLocation id, MapCodec<E> codec, Supplier<E> factory) { }
