package io.github.gcjojo.cutscenelib.cutscene.entities;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityTypes;
import io.github.gcjojo.cutscenelib.serialization.TrackType;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public abstract class CutsceneEntity {
    public final Map<String, CutsceneTrack<?>> tracks = new HashMap<>();

    // Claude Slop
    private record Binding<T>(TrackType<T> type, Supplier<T> getter, Consumer<T> setter) { }
    private final Map<String, Binding<?>> bindings = new LinkedHashMap<>();

    protected <T> void bind(String name, TrackType<T> type, Supplier<T> getter, Consumer<T> setter) {
        bindings.put(name, new Binding<>(type, getter, setter));
    }
    // Fin Claude Slop

    public abstract void activate();
    public abstract void deactivate();


    public void addTrack(String trackName, CutsceneTrack<?> track) {
        tracks.put(trackName, track);
    }

    public void apply(float currentFrame) {
        tracks.forEach((name, track) -> {
            Binding<?> binding = bindings.get(name);
            if(binding == null) return;
            applyTrack(name, track, binding, currentFrame);
        });
        onApplied();
    }

    // Claude Slop
    @SuppressWarnings("unchecked")
    private <T> void applyTrack(String name, CutsceneTrack<?> track, Binding<T> binding, float currentFrame) {
        if(track.type() != binding.type()) {
            CutsceneLib.getLogger().warn("Track \"{}\", need type {}, got {}", name, binding.type().id(), track.type().id());
            return;
        }

        T value = ((CutsceneTrack<T>) track).sample(currentFrame);
        if(value != null) binding.setter().accept(value);
    }

    protected abstract void onApplied();

    public Map<String, Object> snapshot() {
        Map<String, Object> out = new HashMap<>();
        bindings.forEach((name, b) -> out.put(name, b.getter().get()));
        return out;
    }

    // Fin Claude Slop

    public abstract CutsceneEntityType<?> type();

    protected static <E extends CutsceneEntity> MapCodec<E> tracksOnlyCodec(Supplier<E> factory) {
        return Codec.unboundedMap(Codec.STRING, CutsceneTrack.CODEC)
                .optionalFieldOf("tracks", Map.of())
                .xmap(tracks -> {
                    E entity = factory.get();
                    entity.tracks.putAll(tracks);
                    return entity;
                }, entity-> entity.tracks);
    }

    public static final Codec<CutsceneEntity> CODEC = CutsceneEntityTypes.CODEC.dispatch(CutsceneEntity::type, CutsceneEntityType::codec);
}
