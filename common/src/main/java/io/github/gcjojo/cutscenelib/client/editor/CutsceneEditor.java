package io.github.gcjojo.cutscenelib.client.editor;

import dev.architectury.platform.Platform;
import imgui.extension.imguizmo.flag.Mode;
import imgui.extension.imguizmo.flag.Operation;
import io.github.gcjojo.cutscenelib.client.editor.panels.CutsceneFileDialogue;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneFiles;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneTime;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneCamera;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneEntity;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;
import io.github.gcjojo.liblib.math.CameraMath;
import io.github.gcjojo.liblib.tween.Easing;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

// Claude Slop
public class CutsceneEditor {

    public final ResourceLocation id;
    public final Cutscene cutscene;
    public Path file = null;
    public final EditorHistory history = new EditorHistory();

    public float frame;
    public boolean playing, loop, showFrustums = true, previewCamera = false;

    public int selectedEntity = -1;
    public String selectedTrack;
    public float selectedKey = Float.NaN;
    public int gizmoOperation = Operation.TRANSLATE;
    public int gizmoCoordinateMode = Mode.WORLD;

    public CutsceneEditor(ResourceLocation newId, Cutscene newCutscene) {
        id = newId;
        cutscene = newCutscene;
        anchorToPlayer();
    }

    public Cutscene.AnchorPoint anchor() {
        var anchor = cutscene.getAnchor();
        return anchor != null ? anchor : Cutscene.AnchorPoint.ORIGIN;
    }

    public void setAnchor(Cutscene.AnchorPoint anchor) {
        cutscene.setAnchor(anchor);
    }

    public void anchorToPlayer() {
        var p = Minecraft.getInstance().player;
        if(p != null)
            setAnchor(new Cutscene.AnchorPoint(p.position(), new Vector3f(0, p.getYRot(), 0)));
    }

    public CutsceneEntity entity() {
        var list = cutscene.entities();
        return selectedEntity >= 0 && selectedEntity < list.size() ? list.get(selectedEntity) : null;
    }

    public CutsceneTrack<?> track() {
        CutsceneEntity e = entity();
        return e != null && selectedTrack != null ? e.tracks.get(selectedTrack) : null;
    }

    public void select(int entity, String track, float key) {
        selectedEntity = entity;
        selectedTrack = track;
        selectedKey = key;
    }

    public boolean isSelected(int entity, String track, float key) {
        return entity == selectedEntity && Objects.equals(track, selectedTrack) && key == selectedKey;
    }

    public float length() {
        float max = 0;
        for(CutsceneEntity e : cutscene.entities()){
            for(CutsceneTrack<?> track : e.tracks().values()){
                if(!track.keyframes().isEmpty()) max = Math.max(max, track.keyframes().lastKey());
            }
        }
        return Math.max(max, 40.0f);
    }

    public void setFrame(float f) {
        frame = Math.clamp(Math.round(f), 0, length() + 40);
    }

    public void togglePlay() {
        playing = !playing;
        if(!playing) frame = Math.round(frame);
    }

    public void advance(float dt) {
        if(!playing) return;

        frame += CutsceneTime.framesFor(dt);
        float len = length();
        if(frame >= len)
        {
            if(loop) {
                frame = 0;
            }
            else {
                frame = len;
                playing = false;
            }
        }
    }

    public void applyPreview() {
        for(CutsceneEntity e : cutscene.entities()) {
            if(e instanceof CutsceneCamera cam && !previewCamera) continue;
            e.apply(frame);
        }
    }

    public void undo() { if(history.undo()) fixSelection(); }
    public void redo() { if(history.redo()) fixSelection(); }

    public void fixSelection() {
        if(selectedEntity >= cutscene.entities().size()) selectedEntity = -1;
        CutsceneEntity e = entity();
        if(e == null || selectedTrack == null || e.tracks.containsKey(selectedTrack)) {
            selectedTrack = null;
            selectedKey = Float.NaN;
            return;
        }
        if(!Float.isNaN(selectedKey) && !track().keyframes().containsKey(selectedKey))
            selectedKey = Float.NaN;
    }

    public Vec3 toWorldPos(CutsceneEntity e, float f) {
        CutsceneTrack<?> t = e.tracks.get("pos");
        if(t == null || t.type() != TrackTypes.POSITION) return null;
        Vec3 local = (Vec3) t.sample(f);
        return local != null ? anchor().toWorld(local) : null;
    }

    public Quaternionf toWorldQuat(CutsceneEntity e, float f) {
        CutsceneTrack<?> t = e.tracks.get("rot");
        Vector3f local = t != null && t.type() == TrackTypes.ROTATION ? (Vector3f) t.sample(f) : null;
        if (local == null) local = new Vector3f();
        return anchor().quat().mul(CameraMath.toQuat(local));
    }

    public double fov(CutsceneEntity e, float f) {
        CutsceneTrack<?> t = e.tracks.get("fov");
        if (t != null && t.type() == TrackTypes.FOV && t.sample(f) instanceof Double d) return d;
        return Minecraft.getInstance().options.fov().get();
    }

    public void onGizmo(CutsceneEntity e, Vec3 worldPos, Quaternionf worldQuat) {
        int f = Math.round(frame);
        if(gizmoOperation == Operation.TRANSLATE)
        {
            CutsceneTrack<?> t = e.tracks().get("pos");
            if(t != null) setKey(t, f, anchor().toLocal(worldPos));
        }
        if(gizmoOperation == Operation.ROTATE)
        {
            CutsceneTrack<?> t = e.tracks().get("rot");
            if(t != null) setKey(t, f, anchor().toLocalRot(worldQuat));
        }
    }

    @SuppressWarnings("unchecked")
    public <T> void setKey(CutsceneTrack<T> track, float f, Object data) {
        var old = track.keyframes().get(f);
        var next = new CutsceneTrack.Keyframe<>(old != null ? old.easing() : Easing.LINEAR, (T) data);
        history.execute(EditorHistory.keyframe(track, f, next));
    }

    public <T> void addKeyAt(CutsceneTrack<T> track, float f) {
        T v = track.sample(f);
        if(v == null || track.keyframes().containsKey(f)) return;
        history.execute(EditorHistory.keyframe(track, f, new CutsceneTrack.Keyframe<>(Easing.LINEAR, track.type().copy(v))));
        selectedKey = f;
    }

    public <T> void setEasing(CutsceneTrack<T> track, float f, Easing easing) {
        var keyframe = track.keyframes().get(f);
        if (keyframe != null) history.execute(EditorHistory.keyframe(track, f, new CutsceneTrack.Keyframe<>(easing, keyframe.data())));
    }

    public void moveSelectedKey(float to) {
        CutsceneTrack<?> t = track();
        if(t != null && history.execute(EditorHistory.move(t, selectedKey, to))) selectedKey = to;
    }

    public void deleteSelectedKey() {
        CutsceneTrack<?> t = track();
        if(t == null || Float.isNaN(selectedKey)) return;
        history.execute(deleteKey(t, selectedKey));
        selectedKey = Float.NaN;
    }

    public void deleteEntity(CutsceneEntity entity) {
        cutscene.entities().remove(entity);
        fixSelection();
        entity.deactivate();
    }

    private static <T> EditorHistory.Command deleteKey(CutsceneTrack<T> t, float f) {
        return EditorHistory.keyframe(t, f, null);
    }

    public void addTrack(CutsceneEntity e, String name) {
        CutsceneTrack<?> t = e.createTrack(name);
        if(t == null) return;
        history.execute(EditorHistory.track(e, name, t));
        select(selectedEntity, name, 0f);
    }

    public void deleteSelectedTrack() {
        CutsceneEntity e = entity();
        if(e != null && selectedTrack != null) history.execute(EditorHistory.track(e, selectedTrack, null));
        selectedTrack = null;
        selectedKey = Float.NaN;
    }

    public void addEntity(CutsceneEntityType<?> type) {
        var list = cutscene.entities();
        history.execute(EditorHistory.entity(list, list.size(), type.factory().get(), true));
        int newEntityId = cutscene.entities().size() - 1;
        select(newEntityId, null, Float.NaN);
        CutsceneEntity entity = entity();
        if(entity != null)
            entity.activate();
    }

    public void save() throws IOException {
        CutsceneFiles.write(file, cutscene);
    }

    public boolean shouldShowFrustums() {
        return showFrustums && !previewCamera;
    }
}
