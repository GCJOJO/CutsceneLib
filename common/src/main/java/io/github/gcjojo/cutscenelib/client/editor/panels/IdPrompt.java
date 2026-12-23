package io.github.gcjojo.cutscenelib.client.editor.panels;

import imgui.ImGui;
import imgui.flag.ImGuiCond;
import imgui.flag.ImGuiInputTextFlags;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import io.github.gcjojo.cutscenelib.client.editor.Ui;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Consumer;
import java.util.function.Predicate;

// Claude Slop
public class IdPrompt {
    private final String title;
    private final ImString input = new ImString(128);
    private boolean openRequested, focuesRequested;

    public IdPrompt(String newTitle) { title = newTitle; }

    public void open(String initialText) {
        input.set(initialText);
        openRequested = true;
    }

    public void render(Predicate<ResourceLocation> isTaken, Consumer<ResourceLocation> onConfirm) {
        if(openRequested) {
            ImGui.openPopup(title);
            openRequested = false;
            focuesRequested = true;
        }

        var viewport = ImGui.getMainViewport();
        ImGui.setNextWindowPos(viewport.getPosX() + viewport.getSizeX() * 0.5f, viewport.getPosY() + viewport.getSizeY() * 0.5f,
                ImGuiCond.Appearing, 0.5f, 0.5f);

        if(!ImGui.beginPopupModal(title, ImGuiWindowFlags.AlwaysAutoResize)) return;

        ImGui.text("Cutscene ID (my_mod_id:my_cutscene_id)");
        if(focuesRequested) {
            ImGui.setKeyboardFocusHere();
            focuesRequested = false;
        }

        ImGui.setNextItemWidth(Ui.px(340));
        boolean enter = ImGui.inputText("##id", input, ImGuiInputTextFlags.EnterReturnsTrue);

        String text = input.get().trim();
        ResourceLocation id = text.contains(":") ? ResourceLocation.tryParse(text) : ResourceLocation.tryBuild("minecraft", text);
        String error = id == null ? "Incorrect Format : my_mod_id:my_cutscene_id (lowercase letters, numbers, symbols : _ - . /)"
            : isTaken.test(id) ? "This id already exists"
            : null;

        if(error != null) ImGui.textColored(1f, 0.45f, 0.45f, 1f, error);

        boolean valid = error == null;
        if((Ui.primary("Create") || enter) && valid) {
            onConfirm.accept(id);
            ImGui.closeCurrentPopup();
        }
        ImGui.sameLine();

        if(ImGui.button("Cancel") ||ImGui.isKeyPressed(ImGuiKey.Escape)) ImGui.closeCurrentPopup();

        ImGui.endPopup();
    }
}
