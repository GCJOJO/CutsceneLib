package io.github.gcjojo.cutscenelib.client.editor;

import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneElement;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

// Claude Slop
public class EditorHistory {
    private static final int MAX_HISTORY_LENGTH = 200;
    private static final long MERGE_WINDOW_NS = 600_000_000L; // 0.6s when dragging

    public interface Command {
        void apply();

        void revert();

        default @Nullable Command merge(Command next) { return null; }
    }

    private final Deque<Command> undo = new ArrayDeque<>();
    private final Deque<Command> redo = new ArrayDeque<>();

    private long lastNs;
    private Command savedTop;

    public boolean execute(@Nullable Command c) {
        if (c == null) return false;
        c.apply();
        redo.clear();

        long now = System.nanoTime();
        Command top = undo.peek();
        Command merged = top != null && now - lastNs < MERGE_WINDOW_NS ? top.merge(c) : null;

        if(merged != null) {
            undo.pop();
            undo.push(merged);
        } else {
            undo.push(c);
            if(undo.size() > MAX_HISTORY_LENGTH) undo.removeLast();
        }
        lastNs = now;
        return true;
    }

    public boolean undo() {
        Command c = undo.poll();
        if(c == null) return false;
        c.revert();
        redo.push(c);
        lastNs = 0;
        return true;
    }

    public boolean redo() {
        Command c = redo.poll();
        if(c == null) return false;
        c.apply();
        undo.push(c);
        lastNs = 0;
        return true;
    }

    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean canRedo() { return !redo.isEmpty(); }

    public void markSaved() { savedTop = undo.peek(); }
    public boolean isDirty() { return undo.peek() != savedTop; }

    public void clear() {
        undo.clear();
        redo.clear();
        savedTop = null;
    }

    public static <T> Command keyframe(CutsceneTrack<T> track, float frame, @Nullable CutsceneTrack.Keyframe<T> after) {
        return new KeyframeChange<>(track, frame, track.keyframes().get(frame), after);
    }

    public static <T> @Nullable Command move(CutsceneTrack<T> track, float from, float to) {
        var keys = track.keyframes();
        if (from == to || !keys.containsKey(from) || keys.containsKey(to)) return null;
        return new Move<>(track, from, to);
    }

    public static Command track(CutsceneElement element, String name, @Nullable CutsceneTrack<?> after) {
        return new TrackChange(element, name, element.tracks.get(name), after);
    }

    public static Command entity(List<CutsceneElement> list, int index, CutsceneElement element, boolean added) {
        return new EntityChange(list, index, element, added);
    }

    public static Command composite(List<Command> commands) {
        return new Composite(List.copyOf(commands));
    }


    private record KeyframeChange<T>(CutsceneTrack<T> track, float frame,
                                     CutsceneTrack.Keyframe<T> before,
                                     CutsceneTrack.Keyframe<T> after) implements Command {

        @Override
        public void apply() {
            set(after);
        }

        @Override
        public void revert() {
            set(before);
        }

        private void set(CutsceneTrack.Keyframe<T> keyframe) {
            if(keyframe == null) track.removeKeyframe(frame);
            else track.addKeyframe(frame, keyframe.easing(), keyframe.data());
        }

        @Override
        @SuppressWarnings("unchecked")
        public Command merge(Command next) {
            if(next instanceof KeyframeChange<?> n && n.track() == track() && n.frame() == frame())
                return new KeyframeChange<>(track, frame, before, (CutsceneTrack.Keyframe<T>) n.after());

            return null;
        }
    }

    private record Move<T>(CutsceneTrack<T> track, float from, float to) implements Command {
        @Override public void apply() { track.moveKeyframe(from, to); }

        @Override public void revert() { track.moveKeyframe(to, from); }

        @Override
        public Command merge(Command next) {
            if (next instanceof Move<?> m && m.track == track && m.from == to)
                return new Move<>(track, from, m.to);
            return null;
        }
    }

    private record TrackChange(CutsceneElement element, String name,
                               CutsceneTrack<?> before, CutsceneTrack<?> after) implements Command {
        @Override public void apply() { set(after); }

        @Override public void revert() { set(before); }

        private void set(CutsceneTrack<?> t) {
            if (t == null) element.tracks.remove(name);
            else element.tracks.put(name, t);
        }
    }

    private record EntityChange(List<CutsceneElement> list, int index, CutsceneElement element,
                                boolean added) implements Command {
        @Override public void apply() { change(added); }

        @Override public void revert() { change(!added); }

        private void change(boolean add) {
            if (add) list.add(Math.min(index, list.size()), element);
            else {
                element.stopPlayback();
                list.remove(element);
            }
        }
    }

    private record Composite(List<Command> commands) implements Command {
        @Override public void apply() { commands.forEach(Command::apply); }

        @Override public void revert() {
            for (int i = commands.size() - 1; i >= 0; i--) commands.get(i).revert(); // ordre inverse
        }
    }
}
