package io.github.gcjojo.cutscenelib.client.editor.panels;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiWindowFlags;
import io.github.gcjojo.cutscenelib.client.editor.CutsceneEditor;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneEntity;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityTypes;
import io.github.gcjojo.cutscenelib.serialization.TrackType;

import java.util.*;

public class TimelinePanel {
    private static final float ROW_H = 22f, LABEL_W = 190f, RULER_H = 22f;

    private static final int BG_ENTITY = rgb(36, 41, 51), BG_SEL = rgb(30, 51, 80), BG_BAR = rgb(35, 42, 54);
    private static final int GRID = rgb(48, 56, 68), TEXT = rgb(216, 221, 230), DIM = rgb(126, 136, 150);
    private static final int KEY = rgb(240, 184, 64), KEY_ENT = rgb(139, 148, 163), KEY_SEL = rgb(255, 255, 255);
    private static final int HEAD = rgb(224, 82, 77);

    private float ppf = 6f; // pixels par frame (Ctrl + molette pour zoomer)
    private boolean draggingKey, scrubbing;
    private float ctxFrame;

    private record Row(CutsceneEntity entity, int entityIdx, String track) {}

    public void render(CutsceneEditor ed) {
        ImGui.begin("Timeline");
        toolbar(ed);
        // NB : selon ta version d'imgui-java (1.90+), la signature de beginChild peut prendre des ChildFlags.
        ImGui.beginChild("##tl", 0, 0, false, ImGuiWindowFlags.HorizontalScrollbar);
        draw(ed);
        ImGui.endChild();
        ImGui.end();
    }

    // ---- barre d'outils --------------------------------------------------------------------

    private void toolbar(CutsceneEditor ed) {
        if (ImGui.button(ed.playing ? "Pause" : "Lecture")) ed.togglePlay();
        ImGui.sameLine();
        if (ImGui.button("<<")) { ed.playing = false; ed.setFrame(0); }
        ImGui.sameLine();
        int[] fr = {Math.round(ed.frame)};
        ImGui.setNextItemWidth(70);
        if (ImGui.dragInt("##frame", fr, 0.2f, 0, (int) ed.length())) ed.setFrame(fr[0]);
        ImGui.sameLine();
        if (ImGui.checkbox("Boucle", ed.loop)) ed.loop = !ed.loop;
        ImGui.sameLine();

        if (ImGui.button("+ Entité")) ImGui.openPopup("add_entity");
        if (ImGui.beginPopup("add_entity")) {
            for (CutsceneEntityType<?> t : CutsceneEntityTypes.all())
                if (ImGui.menuItem(t.id().toString())) ed.addEntity(t);
            ImGui.endPopup();
        }
        ImGui.sameLine();

        if (ImGui.button("+ Piste")) ImGui.openPopup("add_track");
        if (ImGui.beginPopup("add_track")) {
            CutsceneEntity e = ed.entity();
            if (e == null) ImGui.textDisabled("Sélectionne une entité");
            else {
                boolean any = false;
                for (Map.Entry<String, TrackType<?>> en : e.availableTracks().entrySet()) {
                    if (e.tracks.containsKey(en.getKey())) continue;
                    any = true;
                    if (ImGui.menuItem(en.getKey() + "   " + en.getValue().id())) {
                        e.addTrack(en.getKey());
                        ed.select(ed.selectedEntity, en.getKey(), 0f);
                    }
                }
                if (!any) ImGui.textDisabled("Toutes les pistes existent");
            }
            ImGui.endPopup();
        }
    }

    // ---- zone principale -------------------------------------------------------------------

    private void draw(CutsceneEditor ed) {
        List<Row> rows = new ArrayList<>();
        var ents = ed.cutscene.entities();
        for (int i = 0; i < ents.size(); i++) {
            rows.add(new Row(ents.get(i), i, null));
            for (String t : ents.get(i).tracks.keySet()) rows.add(new Row(ents.get(i), i, t));
        }

        ImVec2 win = ImGui.getWindowPos(), size = ImGui.getWindowSize();
        ImVec2 org = ImGui.getCursorScreenPos();           // origine du contenu, scroll compris
        float x0 = org.x + LABEL_W, y0 = org.y + RULER_H;  // x0 = frame 0, y0 = première ligne
        float len = ed.length();
        ImGui.dummy(LABEL_W + (len + 40) * ppf, RULER_H + rows.size() * ROW_H + 20);

        ImDrawList dl = ImGui.getWindowDrawList();
        ImVec2 m = ImGui.getMousePos();
        boolean hover = ImGui.isWindowHovered();
        boolean overLanes = hover && m.x > win.x + LABEL_W && m.y > win.y + RULER_H;

        if (hover && ImGui.getIO().getKeyCtrl() && ImGui.getIO().getMouseWheel() != 0)
            ppf = Math.max(1.5f, Math.min(40f, ppf * (1 + ImGui.getIO().getMouseWheel() * 0.1f)));

        // Fonds de lignes + quadrillage tous les 10 frames
        for (int r = 0; r < rows.size(); r++) {
            Row row = rows.get(r);
            float y = y0 + r * ROW_H;
            boolean sel = row.entityIdx == ed.selectedEntity && (Objects.equals(row.track, ed.selectedTrack));
            dl.addRectFilled(win.x, y, win.x + size.x, y + ROW_H, sel ? BG_SEL : row.track == null ? BG_ENTITY : 0);
        }
        for (float f = 0; f <= len + 40; f += 10)
            dl.addLine(x0 + f * ppf, win.y, x0 + f * ppf, win.y + size.y, GRID);

        // Keyframes + détection du survol
        int hitRow = -1;
        float hitFrame = Float.NaN;
        for (int r = 0; r < rows.size(); r++) {
            Row row = rows.get(r);
            float cy = y0 + r * ROW_H + ROW_H / 2;
            Iterable<Float> frames = row.track != null
                    ? row.entity.tracks.get(row.track).keyframes().keySet()
                    : allFrames(row.entity);
            for (float f : frames) {
                float cx = x0 + f * ppf;
                boolean sel = row.track != null && ed.isSelected(row.entityIdx, row.track, f);
                diamond(dl, cx, cy, 5, sel ? KEY_SEL : row.track != null ? KEY : KEY_ENT);
                if (overLanes && row.track != null && Math.abs(m.x - cx) < 6 && Math.abs(m.y - cy) < 7) {
                    hitRow = r;
                    hitFrame = f;
                }
            }
        }

        // Interactions
        int mr = (int) Math.floor((m.y - y0) / ROW_H);
        boolean rowValid = mr >= 0 && mr < rows.size();
        float mf = Math.max(0, Math.round((m.x - x0) / ppf));

        if (ImGui.isMouseClicked(0) && hover) {
            if (m.y < win.y + RULER_H && m.x > win.x + LABEL_W) scrubbing = true;
            else if (m.x < win.x + LABEL_W && rowValid) select(ed, rows.get(mr), Float.NaN);
            else if (overLanes && hitRow >= 0) { select(ed, rows.get(hitRow), hitFrame); draggingKey = true; }
            else if (overLanes && rowValid) select(ed, rows.get(mr), Float.NaN);
        }
        if (ImGui.isMouseDoubleClicked(0) && overLanes && hitRow < 0 && rowValid && rows.get(mr).track != null)
            ed.addKeyAt(rows.get(mr).entity.tracks.get(rows.get(mr).track), mf);

        if (ImGui.isMouseClicked(1) && overLanes) {
            if (hitRow >= 0) { select(ed, rows.get(hitRow), hitFrame); ImGui.openPopup("kf_ctx"); }
            else if (rowValid && rows.get(mr).track != null) {
                select(ed, rows.get(mr), Float.NaN);
                ctxFrame = mf;
                ImGui.openPopup("lane_ctx");
            }
        }
        if (draggingKey) {
            if (ImGui.isMouseDown(0)) ed.moveSelectedKey(mf); else draggingKey = false;
        }
        if (scrubbing) {
            if (ImGui.isMouseDown(0)) { ed.playing = false; ed.setFrame(mf); } else scrubbing = false;
        }

        // Tête de lecture (sous les éléments collants)
        float px = x0 + ed.frame * ppf;
        dl.addLine(px, win.y, px, win.y + size.y, HEAD, 1.5f);

        // Éléments collants : règle (haut) et colonne des noms (gauche)
        dl.addRectFilled(win.x + LABEL_W, win.y, win.x + size.x, win.y + RULER_H, BG_BAR);
        for (float f = 0; f <= len + 40; f += 10) {
            float x = x0 + f * ppf;
            if (x >= win.x + LABEL_W && x < win.x + size.x) dl.addText(x + 3, win.y + 4, DIM, String.valueOf((int) f));
        }
        dl.addRectFilled(win.x, win.y, win.x + LABEL_W, win.y + size.y, BG_BAR);
        for (int r = 0; r < rows.size(); r++) {
            Row row = rows.get(r);
            float y = y0 + r * ROW_H;
            if (y + ROW_H < win.y + RULER_H || y > win.y + size.y) continue;
            if (row.track == null) dl.addText(win.x + 8, y + 4, TEXT, row.entity.type().id().getPath() + " #" + row.entityIdx);
            else dl.addText(win.x + 26, y + 4, DIM, row.track);
        }
        dl.addRectFilled(win.x, win.y, win.x + LABEL_W, win.y + RULER_H, BG_BAR);
        dl.addText(win.x + 8, win.y + 4, DIM, "Entités / pistes");
        dl.addTriangleFilled(px - 6, win.y, px + 6, win.y, px, win.y + 9, HEAD);

        popups(ed);
    }

    private void popups(CutsceneEditor ed) {
        if (ImGui.beginPopup("kf_ctx")) {
            CutsceneTrack<?> t = ed.track();
            float key = ed.selectedKey;
            if (t != null && !Float.isNaN(key) && ImGui.beginMenu("Easing")) {
                var kf = t.keyframes().get(key);
                if (kf != null) EasingMenu.render(kf.easing(), easing -> ed.setEasing(t, key, easing));
                ImGui.endMenu();
            }
            ImGui.separator();
            if (ImGui.menuItem("Supprimer la keyframe")) ed.deleteSelectedKey();
            ImGui.endPopup();
        }
        if (ImGui.beginPopup("lane_ctx")) {
            CutsceneTrack<?> t = ed.track();
            if (t != null && ImGui.menuItem("Ajouter une keyframe (frame " + (int) ctxFrame + ")")) ed.addKeyAt(t, ctxFrame);
            ImGui.separator();
            if (ImGui.menuItem("Supprimer la piste")) ed.deleteSelectedTrack();
            ImGui.endPopup();
        }
    }

    // ---- utilitaires -----------------------------------------------------------------------

    private static void select(CutsceneEditor ed, Row row, float frame) {
        ed.select(row.entityIdx, row.track, frame);
    }

    private static Iterable<Float> allFrames(CutsceneEntity e) {
        TreeSet<Float> all = new TreeSet<>();
        for (CutsceneTrack<?> t : e.tracks.values()) all.addAll(t.keyframes().keySet());
        return all;
    }

    private static void diamond(ImDrawList dl, float cx, float cy, float r, int col) {
        dl.addQuadFilled(cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy, col);
    }

    private static int rgb(int r, int g, int b) {
        return 0xFF000000 | (b << 16) | (g << 8) | r; // format ImGui : ABGR
    }

}
