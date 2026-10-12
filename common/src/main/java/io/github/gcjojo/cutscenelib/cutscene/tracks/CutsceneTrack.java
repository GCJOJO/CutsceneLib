package io.github.gcjojo.cutscenelib.cutscene.tracks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.gcjojo.liblib.tween.Easing;
import io.github.gcjojo.liblib.tween.Easings;
import io.github.gcjojo.cutscenelib.serialization.TrackType;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;

import java.util.*;

public class CutsceneTrack<T> {
    public record Keyframe<T>(Easing easing, T data) { }
    public record Entry<T>(float frame, Easing easing, T data) { }

    private final TrackType<T> type;
    private final NavigableMap<Float, Keyframe<T>> keyframes = new TreeMap<>();

    public TrackType<T> type() { return type; }
    public NavigableMap<Float, Keyframe<T>> keyframes() { return keyframes; }

    public CutsceneTrack(TrackType<T> trackType) {
        type = trackType;
    }

    public void addKeyframe(float frame, Easing easing, T data) {
        keyframes.put(frame, new Keyframe<>(easing, data));
    }

    public Optional<Keyframe<T>> getKeyframe(float frame) {
        if(!keyframes.containsKey(frame))
            return Optional.empty();

        return Optional.of(keyframes.get(frame));
    }

    public void removeKeyframe(float frame) {
        keyframes.remove(frame);
    }

    // Claude Slop
    public boolean moveKeyframe(float from, float to) {
        if(from == to || keyframes.containsKey(to)) return false;
        Keyframe<T> keyframe = keyframes.remove(from);
        if(keyframe == null) return false;
        keyframes.put(to, keyframe);
        return true;
    }

    // Claude Slop
    public T sample(float frame) {
        if(keyframes.isEmpty())
            return null;

        var prev = keyframes.floorEntry(frame);
        var next = keyframes.higherEntry(frame);

        if(prev == null) return next.getValue().data();
        if(next == null) return prev.getValue().data();

        float span = next.getKey() - prev.getKey();

        float t = (frame - prev.getKey()) / span;

        float progress = prev.getValue().easing().apply(t);
        return type.interpolator().interpolate(prev.getValue().data(), next.getValue().data(), progress);
    }

    // Claude L Slop
    private static <T> MapCodec<CutsceneTrack<T>> codecFor(TrackType<T> type) {
        Codec<Entry<T>> entryCodec = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.fieldOf("frame").forGetter(Entry::frame),
                Easings.CODEC.optionalFieldOf("easing", Easing.LINEAR).forGetter(Entry::easing),
                type.codec().fieldOf("data").forGetter(Entry::data)
        ).apply(i, Entry::new));

        return entryCodec.listOf().fieldOf("keyframes").xmap(
                entries -> {
                    var track = new CutsceneTrack<>(type);
                    entries.forEach(e -> track.addKeyframe(e.frame(), e.easing(), e.data()));
                    return track;
                },
                track -> track.keyframes.entrySet().stream()
                        .map(e -> new Entry<>(e.getKey(), e.getValue().easing(), e.getValue().data()))
                        .toList());
    }

    public static final Codec<CutsceneTrack<?>> CODEC = TrackTypes.CODEC.dispatch(CutsceneTrack::type, CutsceneTrack::codecFor);
}
