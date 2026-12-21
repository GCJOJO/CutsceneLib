package io.github.gcjojo.cutscenelib.serialization;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.liblib.tween.Interpolator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Merci Claudeslop
public class TrackTypes {
    private static final Map<ResourceLocation, TrackType<?>> REGISTRY = new HashMap<>();

    public static <T> TrackType<T> register(TrackType<T> type) {
        REGISTRY.put(type.id(), type);
        return type;
    }

    public static final Codec<TrackType<?>> CODEC = ResourceLocation.CODEC.flatXmap(
            id -> Optional.ofNullable(REGISTRY.get(id))
                    .map(DataResult::<TrackType<?>>success)
                    .orElseGet(() -> DataResult.error(() -> "Unknown track type : " + id)),
            type -> DataResult.success(type.id()));

    public static final TrackType<Float> NUMBER = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "number"),
            Codec.FLOAT,
            Interpolator.FLOAT
    ));

    public static final TrackType<String> TEXT = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "text"),
            Codec.STRING,
            Interpolator.constant()
    ));

    public static final TrackType<Vec3> POSITION = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "position"),
            Vec3.CODEC,
            Interpolator.VEC3
    ));

    public static final TrackType<Vector3f> ROTATION = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "rotation"),
            ExtraCodecs.VECTOR3F,
            Interpolator.VECTOR3F
    ));

    public static final TrackType<Float> HEAD_ROTATION = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "head_rotation"),
            Codec.FLOAT,
            Interpolator.FLOAT
    ));

    public static final TrackType<Double> FOV = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "fov"),
            Codec.DOUBLE,
            Interpolator.DOUBLE
    ));

    public static final TrackType<Vec2> SCREEN_POSITION = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "screen_position"),
            Codec.FLOAT.listOf(2, 2).xmap(l -> new Vec2(l.get(0), l.get(1)), v -> List.of(v.x, v.y)),
            Interpolator.VEC2
    ));

    public static final TrackType<Boolean> ACTIVE = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "active"),
            Codec.BOOL,
            Interpolator.BOOL
    ));

    public static final TrackType<Boolean> VISIBLE = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "visible"),
            Codec.BOOL,
            Interpolator.BOOL
    ));

    public static final TrackType<String> MOB_ID = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "mob_id"),
            Codec.STRING,
            Interpolator.constant()
    ));

    public static final TrackType<CompoundTag> NBT = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "nbt"),
            CompoundTag.CODEC,
            Interpolator.constant()
    ));

    public static final TrackType<String> SOUND_ID = register(new TrackType<>(
            ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "sound_id"),
            Codec.STRING,
            Interpolator.constant()
    ));
}
