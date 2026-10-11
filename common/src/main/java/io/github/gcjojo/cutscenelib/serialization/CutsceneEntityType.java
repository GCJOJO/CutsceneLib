package io.github.gcjojo.cutscenelib.serialization;

import com.mojang.serialization.MapCodec;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneEntity;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

public record CutsceneEntityType<E extends CutsceneEntity>(ResourceLocation id, MapCodec<E> codec, Supplier<E> factory) { }
