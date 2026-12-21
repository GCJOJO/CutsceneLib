package io.github.gcjojo.cutscenelib.client.editor.panels;

import imgui.ImGui;
import imgui.type.ImBoolean;
import imgui.type.ImString;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.client.editor.CutsceneEditor;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneElement;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;
import io.github.gcjojo.liblib.tween.Easing;
import io.github.gcjojo.liblib.tween.Easings;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

// Claude Slop
public class InspectorPanel {

    static NbtEditor nbtEditor = new NbtEditor();

    public void render(CutsceneEditor ed) {
        ImGui.begin("Inspector");

        anchorSection(ed);
        ImGui.separator();

        CutsceneElement e = ed.entity();
        if (e == null) {
            ImGui.textDisabled("Select an entity in the timeline");
            ImGui.end();
            return;
        }

        ImGui.text("Entity");
        ImGui.textDisabled(e.type().id().toString());
        ImString buf = new ImString(e.getName(), 128);
        if(ImGui.inputText("Entity Name", buf))
            e.setName(buf.get());

        boolean removeEntity = ImGui.button("Delete");
        ImGui.separator();

        ImGui.text("Values at Frame " + Math.round(ed.frame));
        ImGui.textDisabled("Edit to create a new keyframe / update existing keyframe.");
        for (var entry : e.tracks.entrySet()) trackValue(ed, entry.getKey(), entry.getValue());

        keyframeSection(ed);
        ImGui.end();

        if(removeEntity)
            ed.deleteEntity(e);
    }

    private void anchorSection(CutsceneEditor ed) {
        ImGui.text("Anchor Point");
        Cutscene.AnchorPoint a = ed.anchor();
        float[] p = {(float) a.anchorPos().x, (float) a.anchorPos().y, (float) a.anchorPos().z};
        float[] r = {a.rotation().x, a.rotation().y, a.rotation().z}; // (pitch, yaw, roll) en degrés
        boolean changed = ImGui.dragFloat3("Position##anchor", p, 0.1f);
        changed |= ImGui.dragFloat3("Rotation##anchor", r, 0.5f);
        if (changed) ed.cutscene.setAnchor(new Cutscene.AnchorPoint(new Vec3(p[0], p[1], p[2]), new Vector3f(r[0], r[1], r[2])));
        if (ImGui.button("Set Anchor to Player Position")) ed.anchorToPlayer();
    }

    private <T> void trackValue(CutsceneEditor ed, String name, CutsceneTrack<T> track) {
        T value = track.sample(ed.frame);
        if (value == null) return;
        Object edited = track.type() == TrackTypes.TEXT ? editText(name, (String) value) : edit(name, value);

        if (edited != null) ed.setKey(track, Math.round(ed.frame), edited);
    }

    /** Widget selon le type de la donnée. Renvoie la nouvelle valeur si elle a changé, sinon null. */
    private static Object edit(String label, Object v) {
        if (v instanceof Vec2 p) {
            float[] a = { p.x, p.y };
            return ImGui.dragFloat2(label, a, 0.05f) ? new Vec2(a[0], a[1]) : null;
        }
        if (v instanceof Vec3 p) {
            float[] a = {(float) p.x, (float) p.y, (float) p.z};
            return ImGui.dragFloat3(label, a, 0.05f) ? new Vec3(a[0], a[1], a[2]) : null;
        }
        if (v instanceof Vector3f r) {
            float[] a = {r.x, r.y, r.z};
            return ImGui.dragFloat3(label, a, 0.5f) ? new Vector3f(a[0], a[1], a[2]) : null;
        }
        if (v instanceof Double d) {
            float[] a = {d.floatValue()};
            return ImGui.dragFloat(label, a, 0.1f) ? (Object) (double) a[0] : null;
        }
        if (v instanceof Float f) {
            float[] a = {f};
            return ImGui.dragFloat(label, a, 0.1f) ? (Object) a[0] : null;
        }
        if(v instanceof Boolean b) {
            ImBoolean state = new ImBoolean(b);
            if (ImGui.checkbox(label, state)) CutsceneLib.getLogger().info("checkbox {} : {} -> {}", label, b, state.get());
            return state.get() != b ? (Object) state.get() : null;
        }
        if(v instanceof String str) {
            ImString buf = new ImString(str, 128);
            if(ImGui.inputText(label, buf)) {
                return buf.get();
            }
            return null;
        }
        if(v instanceof CompoundTag tag) {
            var out = nbtEditor.edit(label, tag);
            return out != tag ? out : null;
        }
        ImGui.textDisabled(label + " : Uneditable type");
        return null;
    }

    private static Object editText(String label, String value) {
        ImString buf = new ImString(value, 2048);
        return ImGui.inputTextMultiline(label, buf, 0, 80) ? buf.get() : null;
    }

    private void keyframeSection(CutsceneEditor ed) {
        CutsceneTrack<?> t = ed.track();
        if (t == null || Float.isNaN(ed.selectedKey)) return;
        var kf = t.keyframes().get(ed.selectedKey);
        if (kf == null) return;

        ImGui.separator();
        ImGui.text("Selected Keyframe");
        int[] f = {(int) ed.selectedKey};
        if (ImGui.dragInt("Frame", f, 0.2f, 0, 100000)) ed.moveSelectedKey(f[0]);

        Easing current = kf.easing();
        String name = Easings.nameOf(current);
        float key = ed.selectedKey;
        if (ImGui.button((name == null ? "(custom)" : name) + "##ease")) ImGui.openPopup("ease_pick");
        ImGui.sameLine();
        ImGui.text("Easing");
        if (ImGui.beginPopup("ease_pick")) {
            EasingMenu.render(current, easing -> ed.setEasing(t, key, easing));
            ImGui.endPopup();
        }
    }

}
