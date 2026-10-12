package io.github.gcjojo.cutscenelib.client.editor;

import imgui.ImGui;
import imgui.flag.ImGuiKey;
import io.github.gcjojo.cutscenelib.client.KeyLayoutHelper;
import io.github.gcjojo.cutscenelib.client.editor.panels.*;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneFiles;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.liblib.client.ClientCameraManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;

// Claude Slop
public class CutsceneEditorScreen extends Screen {
    private CutsceneEditor editor;
    private final IdPrompt newPrompt = new IdPrompt("New cutscene");
    private final ViewportPanel viewport = new ViewportPanel();
    private final TimelinePanel timeline = new TimelinePanel();
    private final InspectorPanel inspector = new InspectorPanel();
    private final CutsceneFileDialogue fileDialogue = new CutsceneFileDialogue();

    private boolean opened, hideGuiBefore;
    private long last = System.nanoTime();

    public CutsceneEditorScreen(CutsceneEditor newEditor) {
        super(Component.literal("Cutscene Editor"));
        editor = newEditor;

        if(editor.cutscene.getId() == null)
            newPrompt.open("minecraft:");
    }

    @Override
    protected void init() {
        if(opened) return;
        opened = true;

        ImGuiLayer.ensureInit();
        Minecraft mc = Minecraft.getInstance();
        hideGuiBefore = mc.options.hideGui;
        mc.options.hideGui = true;
        ClientCameraManager.setActive(true);
        viewport.camera().resetFromGameCamera();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.flush();
        viewport.capture();

        long now = System.nanoTime();
        float dt = (now - last) * 1e-9f; // Maybe do multiplication by the inverse instead
        last = now;
        editor.advance(dt);
        editor.applyPreview();

        ImGuiLayer.frame(() -> {
            mainMenu();
            newPrompt.render(
                    id -> CutsceneManager.getCutscenes().containsKey(id),
                    id -> {
                        if(CutsceneManager.currentCutscene != null)
                            CutsceneManager.currentCutscene.deactivate();
                        CutsceneManager.currentCutscene = new Cutscene(id);
                        editor = new CutsceneEditor(id, CutsceneManager.currentCutscene);
                        CutsceneManager.currentCutscene.activate();
                    }
            );
            fileDialogue.render(
                    (cutscene, path) -> {
                        if(CutsceneManager.currentCutscene != null)
                            CutsceneManager.currentCutscene.deactivate();
                        CutsceneManager.currentCutscene = cutscene;
                        editor = new CutsceneEditor(cutscene.getId(), cutscene);
                        editor.file = path;
                        CutsceneManager.currentCutscene.activate();
                    },
                    (newId, path) -> {
                        if(CutsceneManager.currentCutscene != null)
                            CutsceneManager.currentCutscene.deactivate();
                        CutsceneManager.currentCutscene = editor.cutscene.copyAs(newId);
                        editor = new CutsceneEditor(newId, CutsceneManager.currentCutscene);
                        editor.file = path;
                        save();
                        CutsceneManager.currentCutscene.activate();
                    }
            );
            ImGui.dockSpaceOverViewport();
            viewport.render(editor, dt);
            timeline.render(editor);
            inspector.render(editor);
            shortcuts();
        });
    }

    private void mainMenu() {
        if(!ImGui.beginMainMenuBar()) return;
        if(ImGui.beginMenu("Files")) {
            if(ImGui.menuItem("New Cutscene", "Ctrl+N")) newPrompt.open("minecraft:");
            if(ImGui.menuItem("Open", "Ctrl+O")) fileDialogue.open(CutsceneFileDialogue.Mode.OPEN, editor.id);
            if(ImGui.menuItem("Save", "Ctrl+S")) saveOrAsk();
            if(ImGui.menuItem("Save As", "Ctrl+Alt+S")) fileDialogue.open(CutsceneFileDialogue.Mode.SAVE_AS, editor.id);
            if(ImGui.menuItem("Close", "F7")) onClose();
            ImGui.endMenu();
        }
        if(ImGui.beginMenu("Edit")) {
            if(ImGui.menuItem("Undo", "Ctrl+Z")) editor.undo();
            if(ImGui.menuItem("Redo", "Ctrl+Y")) editor.redo();
            ImGui.endMenu();
        }
        ImGui.endMainMenuBar();
    }

    private void shortcuts() {
        if(ImGui.getIO().getWantTextInput()) return;

        boolean control = ImGui.getIO().getKeyCtrl() || ImGui.getIO().getKeySuper();
        boolean shift = ImGui.getIO().getKeyShift();
        boolean alt = ImGui.getIO().getKeyAlt();

        if(control && KeyLayoutHelper.pressed('n')) newPrompt.open("minecraft:");
        if(control && KeyLayoutHelper.pressed('o')) fileDialogue.open(CutsceneFileDialogue.Mode.OPEN, editor.id);
        if(control && KeyLayoutHelper.pressed('s')) saveOrAsk();
        if(control && alt && KeyLayoutHelper.pressed('s')) fileDialogue.open(CutsceneFileDialogue.Mode.SAVE_AS, editor.id);
        if(ImGui.isKeyPressed(ImGuiKey.F7)) onClose();

        if (ImGui.isKeyPressed(ImGuiKey.Space)) editor.togglePlay();
        if (ImGui.isKeyPressed(ImGuiKey.Delete)) editor.deleteSelectedKey();

        if(control && KeyLayoutHelper.pressed('z')) editor.undo();
        if(control && KeyLayoutHelper.pressed('y')) editor.redo();
    }

    private void saveOrAsk() {
        if(editor.file == null) fileDialogue.open(CutsceneFileDialogue.Mode.SAVE_AS, editor.id);
        else save();
    }

    private void save() {
        try {
            Minecraft mc = Minecraft.getInstance();
            editor.save();
            editor.history.markSaved();
            if (mc.player != null)
                mc.player.displayClientMessage(Component.literal("Cutscene saved to file : " + CutsceneFiles.path(fileDialogue.root(), editor.id) + ".json"), false);
        } catch (IOException e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null)
                mc.player.displayClientMessage(Component.literal("Error while saving : " + e.getMessage()), false);
        }
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override
    public void removed() {
        ViewportAspect.reset();
        Minecraft.getInstance().options.hideGui = hideGuiBefore;
        ClientCameraManager.setActive(false);
        viewport.close();
        CutsceneManager.currentCutscene.deactivate();
        CutsceneManager.setEditor(false);
    }
}
