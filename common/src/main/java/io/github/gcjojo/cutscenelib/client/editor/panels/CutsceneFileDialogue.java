package io.github.gcjojo.cutscenelib.client.editor.panels;

import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiSelectableFlags;
import imgui.type.ImString;
import io.github.gcjojo.cutscenelib.client.editor.Ui;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneFiles;
import net.minecraft.resources.ResourceLocation;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BiConsumer;

import static io.github.gcjojo.cutscenelib.client.editor.Ui.px;

// Claude Slop
public class CutsceneFileDialogue {
    public enum Mode { OPEN, SAVE_AS }

    private Mode mode = Mode.OPEN;
    private Path root = CutsceneFiles.defaultRoot();
    private final ImString rootInput = new ImString(512);
    private final ImString filter = new ImString(64);
    private final ImString idInput = new ImString(128);

    private List<ResourceLocation> entries = List.of();
    private ResourceLocation selected;
    private String error;
    private boolean openRequested;

    public Path root() { return root; }

    /** Peut être appelé depuis un menu : ça ne fait que lever un drapeau. */
    public void open(Mode mode, @Nullable ResourceLocation current) {
        this.mode = mode;
        selected = null;
        error = null;
        filter.set("");
        idInput.set(current != null ? current.toString() : "my_mod_id:");
        rootInput.set(root.toString());
        refresh();
        openRequested = true;
    }

    private void refresh() {
        try {
            root = Path.of(rootInput.get().trim());
            entries = CutsceneFiles.list(root);
            error = null;
        } catch (IOException | RuntimeException e) { // RuntimeException : InvalidPathException
            entries = List.of();
            error = "Cannot read directory content : " + e.getMessage();
        }
    }

    /** À appeler à chaque frame, au niveau racine (pas dans un menu). */
    public void render(BiConsumer<Cutscene, Path> onOpen, BiConsumer<ResourceLocation, Path> onSaveAs) {
        String title = mode == Mode.OPEN ? "Open Cutscene" : "Save As";
        if (openRequested) {
            ImGui.openPopup(title);
            openRequested = false;
        }

        var vp = ImGui.getMainViewport();
        ImGui.setNextWindowPos(vp.getPosX() + vp.getSizeX() / 2, vp.getPosY() + vp.getSizeY() / 2,
                ImGuiCond.Appearing, 0.5f, 0.5f);
        ImGui.setNextWindowSize(px(600), px(480), ImGuiCond.Appearing);
        if (!ImGui.beginPopupModal(title)) return;

        ImGui.setNextItemWidth(px(400));
        ImGui.inputText("Directory##root", rootInput);
        ImGui.sameLine();
        if (ImGui.button("Refresh")) refresh();

        ImGui.setNextItemWidth(px(400));
        ImGui.inputText("Filter##filter", filter);

        boolean activate = false;
        float line = ImGui.getFrameHeightWithSpacing();
        float footer = line * (mode == Mode.SAVE_AS ? 3 : 2) + (error != null ? line : 0);
        // NB : la signature de beginChild varie selon la version d'imgui-java (ChildFlags à partir de 1.90).
        if (ImGui.beginChild("##entries", 0, -footer, true)) {
            String f = filter.get().toLowerCase();
            for (ResourceLocation id : entries) {
                String label = id.toString();
                if (!f.isEmpty() && !label.toLowerCase().contains(f)) continue;
                if (ImGui.selectable(label, id.equals(selected), ImGuiSelectableFlags.AllowDoubleClick)) {
                    selected = id;
                    idInput.set(label); // en « Enregistrer sous », cliquer un fichier préremplit l'id
                    if (mode == Mode.OPEN && ImGui.isMouseDoubleClicked(0)) activate = true;
                }
            }
            if (entries.isEmpty()) ImGui.textDisabled("No cutscene inside this folder.");
        }
        ImGui.endChild();

        if (error != null) ImGui.textColored(1f, 0.45f, 0.45f, 1f, error);

        if (mode == Mode.SAVE_AS) {
            ImGui.setNextItemWidth(px(400));
            ImGui.inputText("Id##id", idInput);
            ResourceLocation id = parse(idInput.get());
            boolean exists = id != null && entries.contains(id);

            if (id == null) ImGui.textColored(1f, 0.45f, 0.45f, 1f, "Format : my_mod_id:my_cutscene_id");
            else if (exists) ImGui.textColored(1f, 0.75f, 0.3f, 1f, "Already Exists : the file will be overwritten");
            else ImGui.text(" ");

            ImGui.beginDisabled(id == null);
            if (Ui.primary(exists ? "Overwrite" : "Save")) {
                onSaveAs.accept(id, CutsceneFiles.path(root, id));
                ImGui.closeCurrentPopup();
            }
            ImGui.endDisabled();
        } else {
            ImGui.text(selected == null ? "No file selected" : selected.toString());
            ImGui.beginDisabled(selected == null);
            if (Ui.primary("Open")) activate = true;
            ImGui.endDisabled();
        }

        ImGui.sameLine();
        if (ImGui.button("Cancel") || ImGui.isKeyPressed(ImGuiKey.Escape)) ImGui.closeCurrentPopup();

        if (activate && selected != null) {
            try {
                Path file = CutsceneFiles.path(root, selected);
                onOpen.accept(CutsceneFiles.read(root, selected), file);
                ImGui.closeCurrentPopup();
            } catch (Exception e) {
                error = "Error during read : " + e.getMessage(); // le message DFU contient le chemin du champ fautif
            }
        }
        ImGui.endPopup();
    }

    /** Exige un namespace explicite : « intro » seul donnerait minecraft:intro. */
    private static ResourceLocation parse(String text) {
        String t = text.trim();
        return t.contains(":") ? ResourceLocation.tryParse(t) : null;
    }

}
