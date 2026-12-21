package io.github.gcjojo.cutscenelib.cutscene.entities;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityTypes;
import io.github.gcjojo.cutscenelib.serialization.TrackType;
import io.github.gcjojo.liblib.tween.Easing;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public abstract class CutsceneElement {
    @Getter
    @Setter
    private String name;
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

    public CutsceneElement() {
        name = type().id().getPath();
    }

    public void addTrack(String name) {
        Binding<?> b = bindings.get(name);
        if(b != null && !tracks.containsKey(name)) tracks.put(name, newTrack(b));
    }

    public void addTrack(String trackName, CutsceneTrack<?> track) {
        tracks.put(trackName, track);
    }

    public CutsceneTrack<?> createTrack(String name) {
        Binding<?> b = bindings.get(name);
        return b == null || tracks.containsKey(name) ? null : newTrack(b);
    }

    private <T> CutsceneTrack<T> newTrack(Binding<T> b) {
        CutsceneTrack<T> t = new CutsceneTrack<>(b.type());
        t.addKeyframe(0, Easing.LINEAR, b.type().copy(b.getter().get()));
        return t;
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

    public void onPlayback(float from, float to) { }
    public void stopPlayback() { }

    public Map<String, Object> snapshot() {
        Map<String, Object> out = new HashMap<>();
        bindings.forEach((name, b) -> out.put(name, b.getter().get()));
        return out;
    }

    public Map<String, TrackType<?>> availableTracks() {
        Map<String, TrackType<?>> out = new LinkedHashMap<>();
        bindings.forEach((name, b) -> out.put(name, b.type()));
        return out;
    }

    // Fin Claude Slop

    public Map<String, CutsceneTrack<?>> tracks() { return tracks; }

    public abstract CutsceneEntityType<?> type();

    // Claude Slop
    protected static <E extends CutsceneElement> MapCodec<E> tracksOnlyCodec(Supplier<E> factory) {
        return  RecordCodecBuilder.mapCodec( instance -> instance.group(
                Codec.STRING.optionalFieldOf("name", "").forGetter(E::getName),
                Codec.unboundedMap(Codec.STRING, CutsceneTrack.CODEC)
                .optionalFieldOf("tracks", Map.of())
                .forGetter(entity -> entity.tracks)
            ).apply(instance, (name, tracks) -> {
                E entity = factory.get();
                entity.setName(name);
                entity.tracks.putAll(tracks);
                return entity;
            }));
    }

    public static final Codec<CutsceneElement> CODEC = CutsceneEntityTypes.CODEC.dispatch(CutsceneElement::type, CutsceneEntityType::codec);
}
