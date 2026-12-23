package io.github.gcjojo.cutscenelib.client.editor.panels;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import io.github.gcjojo.cutscenelib.client.editor.CutsceneEditor;
import io.github.gcjojo.cutscenelib.client.editor.Ui;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneTime;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneElement;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityTypes;
import io.github.gcjojo.cutscenelib.serialization.TrackType;
import net.minecraft.nbt.CompoundTag;

import java.util.*;

import static io.github.gcjojo.cutscenelib.client.editor.Ui.px;

// Claude Slop
public class TimelinePanel {
    private float zoom = 8f; // pixels par frame, avant mise à l'échelle (Ctrl + molette)
    private boolean draggingKey, scrubbing;
    private float ctxFrame;
    private final Set<CutsceneElement> collapsed = Collections.newSetFromMap(new WeakHashMap<>());

    private record Row(CutsceneElement entity, int entityIdx, String track) {}

    public void render(CutsceneEditor ed) {
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0f, 0f);
        Ui.nextPanel();
        ImGui.begin("Timeline", ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse);
        ImGui.popStyleVar();
        toolbar(ed);

        ImGui.setCursorPos(0, ImGui.getFrameHeight() + px(14));
        ImGui.beginChild("##tl", 0, 0, false, ImGuiWindowFlags.HorizontalScrollbar);
        draw(ed);
        ImGui.endChild();
        ImGui.end();
    }

    // ---- barre d'outils --------------------------------------------------------------------

    private void toolbar(CutsceneEditor ed) {
        ImGui.setCursorPos(px(8), px(7));

        if (ImGui.button(Ui.iconLabel(Ui.PLUS, "Element"))) ImGui.openPopup("add_entity");
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, px(8), px(8));
        if (ImGui.beginPopup("add_entity")) {
            List<CutsceneEntityType<?>> types = new ArrayList<>(CutsceneEntityTypes.all());
            types.sort(Comparator.comparing(t -> t.id().toString()));
            for (CutsceneEntityType<?> t : types) {
                ImGui.textColored(Ui.typeColor(t), Ui.typeIcon(t));
                ImGui.sameLine();
                if (ImGui.menuItem(t.id().getPath() + "##" + t.id())) ed.addEntity(t);
            }
            ImGui.endPopup();
        }
        ImGui.sameLine();

        if (Ui.ghost(Ui.iconLabel(Ui.PLUS, "Track"))) ImGui.openPopup("add_track");
        if (ImGui.beginPopup("add_track")) {
            addTrackMenu(ed);
            ImGui.endPopup();
        }
        ImGui.popStyleVar();
        ImGui.sameLine();

        // Lecture, au centre tant qu'il y a la place
        float gap = ImGui.getStyle().getItemSpacingX();
        float group = Ui.buttonWidth(Ui.START) + Ui.buttonWidth(Ui.LEFT) + px(44) + Ui.buttonWidth(Ui.RIGHT) + Ui.buttonWidth(Ui.LOOP) + gap * 4;
        ImGui.setCursorPosX(Math.max(ImGui.getCursorPosX(), (ImGui.getWindowWidth() - group) / 2));

        if (Ui.ghost(Ui.START)) { ed.playing = false; ed.setFrame(0); }
        Ui.tooltip("Go to start");
        ImGui.sameLine();
        if (Ui.ghost(Ui.LEFT)) ed.jumpToKey(-1);
        Ui.tooltip("Previous keyframe");
        ImGui.sameLine();
        if (ImGui.button((ed.playing ? Ui.PAUSE : Ui.PLAY) + "###play", px(44), 0)) ed.togglePlay();
        Ui.tooltip(ed.playing ? "Pause (Space)" : "Play (Space)");
        ImGui.sameLine();
        if (Ui.ghost(Ui.RIGHT)) ed.jumpToKey(1);
        Ui.tooltip("Next keyframe");
        ImGui.sameLine();
        if (Ui.toggle(Ui.LOOP, ed.loop)) ed.loop = !ed.loop;
        Ui.tooltip("Loop");

        String time = String.format(Locale.ROOT, "%.2f s / %.2f s", ed.frame / CutsceneTime.FPS, ed.length() / CutsceneTime.FPS);
        float x = ImGui.getWindowWidth() - ImGui.calcTextSizeX(time) - px(12);
        ImGui.sameLine();
        if (x > ImGui.getCursorPosX()) {
            ImGui.setCursorPosX(x);
            ImGui.alignTextToFramePadding();
            ImGui.textDisabled(time);
        }
    }

    private void addTrackMenu(CutsceneEditor ed) {
        CutsceneElement e = ed.entity();
        if (e == null) {
            ImGui.textDisabled("Select an element first");
            return;
        }
        boolean any = false;
        for (Map.Entry<String, TrackType<?>> en : e.availableTracks().entrySet()) {
            if (e.tracks.containsKey(en.getKey())) continue;
            any = true;
            if (ImGui.menuItem(en.getKey(), en.getValue().id().getPath())) {
                ed.addTrack(e, en.getKey());
                ed.select(ed.selectedEntity, en.getKey(), 0f);
                collapsed.remove(e);
            }
        }
        if (!any) ImGui.textDisabled("This element already has every track");
    }

    // ---- zone principale -------------------------------------------------------------------

    private void draw(CutsceneEditor ed) {
        final float rowH = px(25), labelW = px(215), rulerH = px(25), inset = px(16);

        List<Row> rows = new ArrayList<>();
        var ents = ed.cutscene.elements();
        for (int i = 0; i < ents.size(); i++) {
            CutsceneElement e = ents.get(i);
            rows.add(new Row(e, i, null));
            if (!collapsed.contains(e)) for (String t : ed.trackNames(e)) rows.add(new Row(e, i, t));
        }

        if (ImGui.isWindowHovered() && ImGui.getIO().getKeyCtrl() && ImGui.getIO().getMouseWheel() != 0)
            zoom = Math.clamp(zoom * (1 + ImGui.getIO().getMouseWheel() * 0.1f), 1.5f, 40f);
        float ppf = px(zoom * 100) / 100;

        ImVec2 win = ImGui.getWindowPos(), size = ImGui.getWindowSize();
        ImVec2 org = ImGui.getCursorScreenPos();                   // origine du contenu, scroll compris
        float x0 = org.x + labelW + inset, y0 = org.y + rulerH;    // x0 = frame 0, y0 = première ligne
        float lanes = win.x + labelW, right = win.x + size.x, bottom = win.y + size.y;
        float len = ed.length(), textY = (rowH - ImGui.getFontSize()) / 2;
        ImGui.dummy(labelW + inset + (len + 40) * ppf, rulerH + rows.size() * rowH + px(12));

        ImDrawList dl = ImGui.getWindowDrawList();
        ImVec2 m = ImGui.getMousePos();
        boolean hover = ImGui.isWindowHovered();
        boolean overLanes = hover && m.x > lanes && m.y > win.y + rulerH;

        // Fonds de lignes, quadrillage et zone après la fin
        dl.addRectFilled(win.x, win.y, right, bottom, Ui.BG);
        for (int r = 0; r < rows.size(); r++) {
            float y = y0 + r * rowH;
            boolean sel = isSelected(ed, rows.get(r));
            if (sel || rows.get(r).track == null) dl.addRectFilled(lanes, y, right, y + rowH, Ui.alpha(Ui.WHITE, sel ? 0x12 : 0x08));
        }
        float step = gridStep(ppf);
        for (float f = 0; f <= len + 40; f += step) dl.addLine(x0 + f * ppf, win.y, x0 + f * ppf, bottom, Ui.GRID);
        if (x0 + len * ppf < right) dl.addRectFilled(Math.max(lanes, x0 + len * ppf), win.y, right, bottom, Ui.alpha(0, 0x50));

        // Contenu des pistes, keyframes et détection du survol
        int hitRow = -1;
        float hitFrame = Float.NaN;
        for (int r = 0; r < rows.size(); r++) {
            Row row = rows.get(r);
            float y = y0 + r * rowH, cy = y + rowH / 2;
            int color = Ui.typeColor(row.entity.type());
            if (row.track == null) {
                summary(dl, row.entity, x0, cy, ppf, color);
                continue;
            }
            CutsceneTrack<?> track = row.entity.tracks.get(row.track);
            content(dl, track, x0, y, rowH, ppf, len, color);
            for (float f : track.keyframes().keySet()) {
                float cx = x0 + f * ppf;
                boolean sel = ed.isSelected(row.entityIdx, row.track, f);
                if (sel) Ui.diamond(dl, cx, cy, px(8.5f), Ui.ACCENT);
                Ui.diamond(dl, cx, cy, px(6), sel ? Ui.WHITE : Ui.ACCENT);
                if (overLanes && Math.abs(m.x - cx) < px(7) && Math.abs(m.y - cy) < px(8)) {
                    hitRow = r;
                    hitFrame = f;
                }
            }
        }

        // Interactions
        int mr = (int) Math.floor((m.y - y0) / rowH);
        boolean rowValid = mr >= 0 && mr < rows.size() && m.y > win.y + rulerH;
        float mf = Math.max(0, Math.round((m.x - x0) / ppf));

        if (ImGui.isMouseClicked(0) && hover) {
            if (m.y < win.y + rulerH && m.x > lanes) scrubbing = true;
            else if (m.x < lanes && rowValid) {
                Row row = rows.get(mr);
                if (row.track == null && m.x < win.x + px(26)) {
                    if (!collapsed.remove(row.entity)) collapsed.add(row.entity);
                } else select(ed, row, Float.NaN);
            }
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
        float headX = x0 + ed.frame * ppf;
        dl.addLine(headX, win.y, headX, bottom, Ui.PLAYHEAD, px(2));

        // Éléments collants : règle (haut) et colonne des noms (gauche)
        dl.addRectFilled(lanes, win.y, right, win.y + rulerH, Ui.PANEL);
        dl.pushClipRect(lanes, win.y, right, bottom, true);
        for (float f = 0; f <= len + 40; f += step) centered(dl, x0 + f * ppf, win.y + textY, Ui.DIM, String.valueOf((int) f));
        String head = String.valueOf(Math.round(ed.frame));
        float headW = ImGui.calcTextSizeX(head) / 2 + px(6);
        dl.addRectFilled(headX - headW, win.y + px(2), headX + headW, win.y + rulerH - px(2), Ui.PLAYHEAD, px(4));
        centered(dl, headX, win.y + textY, Ui.ON_PLAYHEAD, head);
        dl.popClipRect();

        dl.addRectFilled(win.x, win.y, lanes, bottom, Ui.PANEL);
        dl.pushClipRect(win.x, win.y + rulerH, lanes, bottom, true);
        for (int r = 0; r < rows.size(); r++) {
            float y = y0 + r * rowH;
            label(ed, dl, rows.get(r), win.x, y, labelW, rowH, textY, hover && m.x < lanes && rowValid && r == mr);
        }
        dl.popClipRect();
        dl.addText(win.x + px(10), win.y + textY, Ui.DIM, "Elements");
        if (rows.isEmpty()) dl.addText(lanes + inset, y0 + textY, Ui.DIM, "Add an element to start");

        popups(ed);
    }

    private void label(CutsceneEditor ed, ImDrawList dl, Row row, float x, float y, float w, float h, float textY, boolean over) {
        boolean sel = isSelected(ed, row);
        if (sel || over) dl.addRectFilled(x, y, x + w, y + h, sel ? Ui.HOVER : Ui.RAISED);

        int color = Ui.typeColor(row.entity.type());
        if (row.entityIdx == ed.selectedEntity) dl.addRectFilled(x, y, x + px(3), y + h, color);

        if (row.track != null) {
            dl.addText(x + px(52), y + textY, sel ? Ui.TEXT : Ui.DIM, row.track);
            return;
        }
        dl.addText(x + px(8), y + textY, Ui.DIM, collapsed.contains(row.entity) ? Ui.RIGHT : Ui.DOWN);
        dl.addText(x + px(28), y + textY, color, Ui.typeIcon(row.entity.type()));
        dl.addText(x + px(52), y + textY, Ui.TEXT, Ui.nameOf(row.entity));
    }

    /** Barre de la première à la dernière keyframe de l'élément. */
    private static void summary(ImDrawList dl, CutsceneElement e, float x0, float cy, float ppf, int color) {
        float first = Float.MAX_VALUE, last = -1;
        for (CutsceneTrack<?> t : e.tracks.values()) {
            if (t.keyframes().isEmpty()) continue;
            first = Math.min(first, t.keyframes().firstKey());
            last = Math.max(last, t.keyframes().lastKey());
        }
        if (last < 0) return;
        float x1 = x0 + first * ppf, x2 = Math.max(x0 + last * ppf, x1 + px(6));
        dl.addRectFilled(x1, cy - px(3), x2, cy + px(3), Ui.alpha(color, 0xC0), px(3));
    }

    /** Blocs pour les valeurs fixes (texte, son...), trait entre les keyframes pour les valeurs animées. */
    private static void content(ImDrawList dl, CutsceneTrack<?> track, float x0, float y, float h, float ppf, float len, int color) {
        Float previous = null;
        for (float f : track.keyframes().keySet()) {
            Object data = track.keyframes().get(f).data();
            if (isHeld(data)) {
                Float next = track.keyframes().higherKey(f);
                String text = blockText(data);
                float x1 = x0 + f * ppf, x2 = x0 + (next != null ? next : Math.max(len, f)) * ppf - px(1);
                if (text != null && x2 > x1) {
                    dl.addRectFilled(x1, y + px(3), x2, y + h - px(3), Ui.alpha(color, 0x38), px(4));
                    dl.pushClipRect(x1, y, x2 - px(4), y + h, true);
                    dl.addText(x1 + px(12), y + (h - ImGui.getFontSize()) / 2, color, text);
                    dl.popClipRect();
                }
            } else if (previous != null) {
                float cy = y + h / 2;
                dl.addLine(x0 + previous * ppf, cy, x0 + f * ppf, cy, Ui.alpha(Ui.ACCENT, 0x90), px(2));
            }
            previous = f;
        }
    }

    /** Valeur gardée jusqu'à la keyframe suivante, sans animation. */
    static boolean isHeld(Object data) {
        return data instanceof String || data instanceof Boolean || data instanceof CompoundTag;
    }

    /** Texte d'un bloc, sans les balises BBCode. null = pas de bloc. */
    private static String blockText(Object data) {
        if (data instanceof Boolean b) return b ? "on" : null;
        if (data instanceof CompoundTag tag) return tag.isEmpty() ? null : tag.toString();
        String text = String.valueOf(data);
        if (text.isBlank()) return null;
        return text.replaceAll("\\[/?[a-zA-Z][^\\[\\]]*]", "").replace('\n', ' ').replace("minecraft:", "");
    }

    private void popups(CutsceneEditor ed) {
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, px(8), px(8));
        if (ImGui.beginPopup("kf_ctx")) {
            CutsceneTrack<?> t = ed.track();
            float key = ed.selectedKey;
            var kf = t != null && !Float.isNaN(key) ? t.keyframes().get(key) : null;
            if (kf != null && !isHeld(kf.data())) {
                if (ImGui.beginMenu("Easing")) {
                    EasingMenu.render(kf.easing(), easing -> ed.setEasing(t, key, easing));
                    ImGui.endMenu();
                }
                ImGui.separator();
            }
            if (ImGui.menuItem("Delete keyframe", "Del")) ed.deleteSelectedKey();
            ImGui.endPopup();
        }
        if (ImGui.beginPopup("lane_ctx")) {
            CutsceneTrack<?> t = ed.track();
            if (t != null && ImGui.menuItem("Add keyframe at frame " + (int) ctxFrame)) ed.addKeyAt(t, ctxFrame);
            ImGui.separator();
            if (ImGui.menuItem("Delete track")) ed.deleteSelectedTrack();
            ImGui.endPopup();
        }
        ImGui.popStyleVar();
    }

    // ---- utilitaires -----------------------------------------------------------------------

    private static float gridStep(float ppf) {
        for (int step : new int[]{5, 10, 20, 50, 100, 200})
            if (step * ppf >= px(45)) return step;
        return 500;
    }

    private static boolean isSelected(CutsceneEditor ed, Row row) {
        return row.entityIdx == ed.selectedEntity && Objects.equals(row.track, ed.selectedTrack);
    }

    private static void select(CutsceneEditor ed, Row row, float frame) {
        ed.select(row.entityIdx, row.track, frame);
    }

    private static void centered(ImDrawList dl, float x, float y, int color, String text) {
        dl.addText(x - ImGui.calcTextSizeX(text) / 2, y, color, text);
    }
}
