package io.github.gcjojo.cutscenelib.client.editor.panels;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiPopupFlags;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import io.github.gcjojo.cutscenelib.client.editor.CutsceneEditor;
import io.github.gcjojo.cutscenelib.client.editor.RecentCutscenes;
import io.github.gcjojo.cutscenelib.client.editor.Ui;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneFiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

import static io.github.gcjojo.cutscenelib.client.editor.Ui.px;

// Claude Slop
/** Accueil de l'éditeur : reste affiché tant qu'aucune cinématique n'est choisie. */
public class WelcomeScreen {
    private static final String TITLE = "Welcome";

    /** date = null si le fichier n'existe plus. */
    private record Recent(RecentCutscenes.Entry entry, String date) {}

    private List<Recent> recents = List.of();
    private String error;
    private boolean visible = true;

    public boolean isVisible() { return visible; }

    /** À appeler dès qu'une cinématique est choisie. */
    public void hide() { visible = false; }

    /** À appeler à chaque frame, après les autres fenêtres de dialogue : l'accueil revient si on les annule. */
    public void render(CutsceneEditor ed, Runnable onNew, Runnable onOpen, Runnable onResume, Runnable onClose, BiConsumer<Cutscene, Path> onRecent) {
        if (!visible) return;
        boolean opening = !ImGui.isPopupOpen("", ImGuiPopupFlags.AnyPopup);
        if (opening) {
            refresh();
            error = null;
            ImGui.openPopup(TITLE);
        }

        var vp = ImGui.getMainViewport();
        ImGui.setNextWindowPos(vp.getPosX() + vp.getSizeX() / 2, vp.getPosY() + vp.getSizeY() / 2, ImGuiCond.Always, 0.5f, 0.5f);
        ImGui.setNextWindowSize(Math.min(px(680), vp.getSizeX()), Math.min(px(410), vp.getSizeY()));
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, px(20), px(16));
        boolean open = ImGui.beginPopupModal(TITLE, ImGuiWindowFlags.NoTitleBar | ImGuiWindowFlags.NoResize
                | ImGuiWindowFlags.NoMove | ImGuiWindowFlags.NoSavedSettings);
        ImGui.popStyleVar();
        if (!open) return;

        boolean canResume = ed.id != null;
        Ui.heading("Cutscene Editor", null);
        ImGui.dummy(0, px(4));

        float top = ImGui.getCursorPosY(), left = ImGui.getCursorPosX(), menuW = px(180);
        if (Ui.primary("New cutscene", menuW)) onNew.run();
        if (ImGui.button("Open cutscene...", menuW, 0)) onOpen.run();
        if (canResume) {
            ImGui.dummy(0, px(6));
            ImGui.textDisabled(ed.isDirty() ? "In progress, not saved" : "In progress");
            if (ImGui.button("Resume", menuW, 0)) onResume.run();
            Ui.tooltip(ed.id.toString());
        }
        ImGui.setCursorPosY(ImGui.getWindowHeight() - ImGui.getFrameHeight() - px(16));
        if (Ui.ghost("Close editor")) onClose.run();

        ImGui.setCursorPos(left + menuW + px(20), top);
        ImGui.beginGroup();
        ImGui.textDisabled("Recent files");
        // L'erreur garde sa ligne en bas de la liste
        ImGui.beginChild("##recents", 0, error != null ? -ImGui.getTextLineHeightWithSpacing() * 2 : 0);
        for (Recent recent : recents) row(recent, onRecent);
        if (recents.isEmpty()) ImGui.textDisabled("The cutscenes you open or save will appear here.");
        ImGui.endChild();
        if (error != null) {
            ImGui.pushStyleColor(ImGuiCol.Text, Ui.PLAYHEAD);
            ImGui.textWrapped(error);
            ImGui.popStyleColor();
        }
        ImGui.endGroup();

        // opening : la touche Échap qui vient d'annuler une autre fenêtre ne doit pas fermer celle-ci
        if (canResume && !opening && ImGui.isKeyPressed(ImGuiKey.Escape)) onResume.run();
        if (!visible) ImGui.closeCurrentPopup();
        ImGui.endPopup();
    }

    private void row(Recent recent, BiConsumer<Cutscene, Path> onRecent) {
        RecentCutscenes.Entry entry = recent.entry();
        String path = entry.file().toString();
        boolean missing = recent.date() == null;
        float h = ImGui.getFontSize() * 2 + px(14), w = ImGui.getContentRegionAvailX();
        float x = ImGui.getCursorScreenPosX(), y = ImGui.getCursorScreenPosY();

        ImGui.pushID(path);
        boolean clicked = ImGui.invisibleButton("##row", w, h);
        ImDrawList dl = ImGui.getWindowDrawList();
        if (ImGui.isItemHovered()) {
            dl.addRectFilled(x, y, x + w, y + h, missing ? Ui.RAISED : Ui.HOVER, px(5));
            ImGui.setTooltip(path);
        }
        if (ImGui.beginPopupContextItem("##ctx")) {
            if (ImGui.menuItem("Remove from this list")) {
                RecentCutscenes.remove(entry.file());
                refresh();
            }
            ImGui.endPopup();
        }
        ImGui.popID();

        String date = missing ? "File not found" : recent.date();
        float pad = px(10), dateW = ImGui.calcTextSizeX(date), lineY = y + px(5);
        dl.addText(x + pad, lineY, missing ? Ui.DIM : Ui.TEXT, fit(entry.id().toString(), w - dateW - pad * 3));
        dl.addText(x + w - pad - dateW, lineY, missing ? Ui.PLAYHEAD : Ui.DIM, date);
        dl.addText(x + pad, lineY + ImGui.getFontSize() + px(4), Ui.DIM, fit(path, w - pad * 2));

        if (!clicked || missing) return;
        try {
            onRecent.accept(CutsceneFiles.readFile(entry.file(), entry.id()), entry.file());
        } catch (Exception e) {
            error = "Cannot open " + entry.id() + " : " + e.getMessage();
        }
    }

    private void refresh() {
        recents = RecentCutscenes.list().stream().map(e -> new Recent(e, date(e.file()))).toList();
    }

    /** Date de modification du fichier, ou null s'il n'existe plus. */
    private static String date(Path file) {
        LocalDateTime time;
        try {
            time = LocalDateTime.ofInstant(Files.getLastModifiedTime(file).toInstant(), ZoneId.systemDefault());
        } catch (IOException e) {
            return null;
        }
        String hour = time.format(DateTimeFormatter.ofPattern("HH:mm"));
        LocalDate day = time.toLocalDate(), today = LocalDate.now();
        if (day.equals(today)) return "Today " + hour;
        if (day.equals(today.minusDays(1))) return "Yesterday " + hour;
        return time.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH));
    }

    /** Coupe le début du texte s'il est trop long : la fin d'un chemin est la plus utile. */
    private static String fit(String text, float width) {
        if (ImGui.calcTextSizeX(text) <= width) return text;
        int start = 1;
        while (start < text.length() && ImGui.calcTextSizeX("..." + text.substring(start)) > width) start++;
        return "..." + text.substring(start);
    }
}
