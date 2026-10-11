package io.github.gcjojo.cutscenelib.client.editor.panels;

import imgui.ImGui;
import io.github.gcjojo.cutscenelib.client.editor.CutsceneEditor;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneEntity;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import io.github.gcjojo.liblib.tween.Easing;
import io.github.gcjojo.liblib.tween.Easings;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

// Claude Slop
public class InspectorPanel {

    public void render(CutsceneEditor ed) {
        ImGui.begin("Inspecteur");

        anchorSection(ed);
        ImGui.separator();

        CutsceneEntity e = ed.entity();
        if (e == null) {
            ImGui.textDisabled("Sélectionne une entité dans la timeline.");
            ImGui.end();
            return;
        }

        ImGui.text("Entité");
        ImGui.textDisabled(e.type().id().toString());
        ImGui.separator();

        ImGui.text("Valeurs à la frame " + Math.round(ed.frame));
        ImGui.textDisabled("Modifier une valeur crée / met à jour la keyframe de cette frame.");
        for (var entry : e.tracks.entrySet()) trackValue(ed, entry.getKey(), entry.getValue());

        keyframeSection(ed);
        ImGui.end();
    }

    private void anchorSection(CutsceneEditor ed) {
        ImGui.text("Ancre de lecture");
        Cutscene.AnchorPoint a = ed.anchor;
        float[] p = {(float) a.anchorPos().x, (float) a.anchorPos().y, (float) a.anchorPos().z};
        float[] r = {a.rotation().x, a.rotation().y, a.rotation().z}; // (pitch, yaw, roll) en degrés
        boolean changed = ImGui.dragFloat3("Position##anchor", p, 0.1f);
        changed |= ImGui.dragFloat3("Rotation##anchor", r, 0.5f);
        if (changed) ed.anchor = new Cutscene.AnchorPoint(new Vec3(p[0], p[1], p[2]), new Vector3f(r[0], r[1], r[2]));
        if (ImGui.button("Ancre = position du joueur")) ed.anchorToPlayer();
    }

    private <T> void trackValue(CutsceneEditor ed, String name, CutsceneTrack<T> track) {
        T value = track.sample(ed.frame);
        if (value == null) return;
        Object edited = edit(name, value);
        if (edited != null) ed.setKey(track, Math.round(ed.frame), edited);
    }

    /** Widget selon le type de la donnée. Renvoie la nouvelle valeur si elle a changé, sinon null. */
    private static Object edit(String label, Object v) {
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
        ImGui.textDisabled(label + " : type non éditable");
        return null;
    }

    private void keyframeSection(CutsceneEditor ed) {
        CutsceneTrack<?> t = ed.track();
        if (t == null || Float.isNaN(ed.selectedKey)) return;
        var kf = t.keyframes().get(ed.selectedKey);
        if (kf == null) return;

        ImGui.separator();
        ImGui.text("Keyframe sélectionnée");
        int[] f = {(int) ed.selectedKey};
        if (ImGui.dragInt("Frame", f, 0.2f, 0, 100000)) ed.moveSelectedKey(f[0]);

        Easing current = kf.easing();
        String name = Easings.nameOf(current);
        float key = ed.selectedKey;
        if (ImGui.button((name == null ? "(personnalisé)" : name) + "##ease")) ImGui.openPopup("ease_pick");
        ImGui.sameLine();
        ImGui.text("Easing");
        if (ImGui.beginPopup("ease_pick")) {
            EasingMenu.render(current, easing -> ed.setEasing(t, key, easing));
            ImGui.endPopup();
        }
    }

}
