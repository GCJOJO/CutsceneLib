package io.github.gcjojo.cutscenelib.client.editor.panels;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiComboFlags;
import imgui.type.ImBoolean;
import imgui.type.ImString;
import io.github.gcjojo.cutscenelib.client.editor.CutsceneEditor;
import io.github.gcjojo.cutscenelib.client.editor.Ui;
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

import java.util.Set;

import static io.github.gcjojo.cutscenelib.client.editor.Ui.px;

// Claude Slop
public class InspectorPanel {
    /** Pistes numériques qui vont de 0 à 1. */
    private static final Set<String> UNIT_TRACKS = Set.of("opacity", "reveal", "volume");

    static NbtEditor nbtEditor = new NbtEditor();
    private boolean anchorOpen;

    public void render(CutsceneEditor ed) {
        Ui.nextPanel();
        ImGui.begin("Inspector");

        CutsceneElement e = ed.entity();
        boolean remove = false;
        if (e == null) ImGui.textDisabled("Select an element in the timeline");
        else {
            remove = header(ed, e);
            Ui.heading("Values", "frame " + Math.round(ed.frame));
            for (String name : ed.trackNames(e)) trackValue(ed, name, e.tracks.get(name));
            keyframeSection(ed);
        }
        anchorSection(ed);
        ImGui.end();

        if (remove) ed.deleteEntity(e);
    }

    /** @return true si l'élément doit être supprimé */
    private static boolean header(CutsceneEditor ed, CutsceneElement e) {
        ImGui.alignTextToFramePadding();
        ImGui.textColored(Ui.typeColor(e.type()), Ui.typeIcon(e.type()));
        Ui.tooltip(e.type().id().toString());
        ImGui.sameLine();

        ImString name = new ImString(e.getName(), 128);
        ImGui.setNextItemWidth(-Ui.buttonWidth(Ui.TRASH) - ImGui.getStyle().getItemSpacingX());
        if (ImGui.inputTextWithHint("##name", e.type().id().getPath(), name)) ed.rename(e, name.get());
        ImGui.sameLine();
        boolean remove = Ui.ghost(Ui.TRASH);
        Ui.tooltip("Delete this element");
        return remove;
    }

    private <T> void trackValue(CutsceneEditor ed, String name, CutsceneTrack<T> track) {
        ImGui.pushID(name);
        float frame = Math.round(ed.frame);
        boolean onKey = track.keyframes().containsKey(frame);
        boolean onlyKey = onKey && track.keyframes().size() == 1;
        if (Ui.keyButton("##key", onKey) && !onlyKey) ed.toggleKey(name, frame);
        Ui.tooltip(onlyKey ? "The only keyframe of this track" : onKey ? "Remove the keyframe at this frame" : "Add a keyframe at this frame");
        rowLabel(name);

        T value = track.sample(ed.frame);
        if (value == null) ImGui.textDisabled("No keyframe");
        else {
            Object edited = edit(name, track, value);
            if (edited != null) ed.setKey(track, frame, edited);
        }
        ImGui.popID();
    }

    /** Écrit le nom d'une ligne, puis place le curseur au début du champ. */
    private static void rowLabel(String label) {
        ImGui.sameLine();
        ImGui.setCursorPosX(px(38));
        ImGui.alignTextToFramePadding();
        ImGui.text(label);
        ImGui.sameLine();
        ImGui.setCursorPosX(Math.max(ImGui.getCursorPosX(), px(122)));
    }

    /** Widget selon le type de la donnée. Renvoie la nouvelle valeur si elle a changé, sinon null. */
    private static Object edit(String name, CutsceneTrack<?> track, Object v) {
        if (v instanceof Vec2 p) {
            float[] a = {p.x, p.y};
            return Ui.vector("##v", a, 0.05f) ? new Vec2(a[0], a[1]) : null;
        }
        if (v instanceof Vec3 p) {
            float[] a = {(float) p.x, (float) p.y, (float) p.z};
            return Ui.vector("##v", a, 0.05f) ? new Vec3(a[0], a[1], a[2]) : null;
        }
        if (v instanceof Vector3f r) {
            float[] a = {r.x, r.y, r.z};
            return Ui.vector("##v", a, 0.5f) ? new Vector3f(a[0], a[1], a[2]) : null;
        }
        if (v instanceof Float f && UNIT_TRACKS.contains(name)) {
            float[] a = {f};
            return Ui.unit("##v", a) ? (Object) a[0] : null;
        }
        if (v instanceof CompoundTag tag) {
            ImGui.newLine();
            var out = nbtEditor.edit("##v", tag);
            return out != tag ? out : null;
        }

        ImGui.setNextItemWidth(-1);
        if (v instanceof Double d) {
            float[] a = {d.floatValue()};
            return ImGui.dragFloat("##v", a, 0.1f, 0, 0, "%.2f") ? (Object) (double) a[0] : null;
        }
        if (v instanceof Float f) {
            float[] a = {f};
            return ImGui.dragFloat("##v", a, 0.1f, 0, 0, "%.2f") ? (Object) a[0] : null;
        }
        if (v instanceof Boolean b) return ImGui.checkbox("##v", new ImBoolean(b)) ? (Object) !b : null;
        if (v instanceof String s) {
            boolean text = track.type() == TrackTypes.TEXT;
            ImString buf = new ImString(s, text ? 2048 : 256);
            boolean changed = text
                    ? ImGui.inputTextMultiline("##v", buf, ImGui.getContentRegionAvailX(), px(76))
                    : ImGui.inputText("##v", buf);
            return changed ? buf.get() : null;
        }
        ImGui.textDisabled("This type can't be edited here");
        return null;
    }

    private void keyframeSection(CutsceneEditor ed) {
        CutsceneTrack<?> t = ed.track();
        if (t == null || Float.isNaN(ed.selectedKey)) return;
        var kf = t.keyframes().get(ed.selectedKey);
        if (kf == null) return;

        Ui.heading("Keyframe", ed.selectedTrack);
        ImGui.dummy(0, 0);
        rowLabel("frame");
        int[] f = {(int) ed.selectedKey};
        ImGui.setNextItemWidth(-1);
        if (ImGui.dragInt("##frame", f, 0.2f, 0, 100000)) ed.moveSelectedKey(f[0]);

        if (TimelinePanel.isHeld(kf.data())) return; // pas d'animation, donc pas d'easing

        Easing current = kf.easing();
        float key = ed.selectedKey;
        String name = Easings.nameOf(current);
        ImGui.dummy(0, 0);
        rowLabel("easing");
        float x = ImGui.getCursorPosX();
        ImGui.setNextItemWidth(-1);
        if (ImGui.beginCombo("##ease", name == null ? "Custom" : EasingMenu.pretty(name), ImGuiComboFlags.HeightLargest)) {
            EasingMenu.render(current, easing -> ed.setEasing(t, key, easing));
            ImGui.endCombo();
        }
        ImGui.setCursorPosX(x);
        curve(current);
    }

    private static void curve(Easing easing) {
        float w = ImGui.getContentRegionAvailX(), h = px(100), pad = px(12);
        float x = ImGui.getCursorScreenPosX(), y = ImGui.getCursorScreenPosY();
        ImGui.dummy(w, h);

        // Certains easings dépassent 0 ou 1 (back, elastic) : on ajuste l'échelle pour tout voir
        final int steps = 64;
        float min = 0, max = 1;
        float[] v = new float[steps + 1];
        for (int i = 0; i <= steps; i++) {
            v[i] = easing.apply(i / (float) steps);
            min = Math.min(min, v[i]);
            max = Math.max(max, v[i]);
        }
        float left = x + pad, bottom = y + h - pad, sx = (w - pad * 2) / steps, sy = (h - pad * 2) / (max - min);

        ImDrawList dl = ImGui.getWindowDrawList();
        dl.addRectFilled(x, y, x + w, y + h, Ui.BG, px(5));
        for (int level = 0; level <= 1; level++) {
            float ly = bottom - (level - min) * sy;
            dl.addLine(left, ly, x + w - pad, ly, Ui.HOVER);
        }
        for (int i = 0; i < steps; i++)
            dl.addLine(left + i * sx, bottom - (v[i] - min) * sy, left + (i + 1) * sx, bottom - (v[i + 1] - min) * sy, Ui.ACCENT, px(2));
    }

    private void anchorSection(CutsceneEditor ed) {
        anchorOpen = Ui.collapsible("Anchor point", anchorOpen);
        if (!anchorOpen) return;

        Cutscene.AnchorPoint a = ed.anchor();
        float[] p = {(float) a.anchorPos().x, (float) a.anchorPos().y, (float) a.anchorPos().z};
        float[] r = {a.rotation().x, a.rotation().y, a.rotation().z}; // (pitch, yaw, roll) en degrés
        ImGui.dummy(0, 0);
        rowLabel("position");
        boolean changed = Ui.vector("##anchor_pos", p, 0.1f);
        ImGui.dummy(0, 0);
        rowLabel("rotation");
        changed |= Ui.vector("##anchor_rot", r, 0.5f);
        if (changed) ed.setAnchor(new Cutscene.AnchorPoint(new Vec3(p[0], p[1], p[2]), new Vector3f(r[0], r[1], r[2])));
        if (ImGui.button(Ui.iconLabel(Ui.PIN, "Move to player"), ImGui.getContentRegionAvailX(), 0)) ed.anchorToPlayer();
    }
}
