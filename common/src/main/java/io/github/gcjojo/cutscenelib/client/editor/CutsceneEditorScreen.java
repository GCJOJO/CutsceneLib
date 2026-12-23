package io.github.gcjojo.cutscenelib.client.editor;

import imgui.ImGui;
import imgui.flag.ImGuiKey;
import io.github.gcjojo.cutscenelib.client.KeyLayoutHelper;
import io.github.gcjojo.cutscenelib.client.editor.panels.*;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.liblib.client.ClientCameraManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Path;

// Claude Slop
public class CutsceneEditorScreen extends Screen {
    private static CutsceneEditor lastEditor;

    private CutsceneEditor editor;
    private final WelcomeScreen welcome = new WelcomeScreen();
    private final IdPrompt newPrompt = new IdPrompt("New cutscene");
    private final ViewportPanel viewport = new ViewportPanel();
    private final TimelinePanel timeline = new TimelinePanel();
    private final InspectorPanel inspector = new InspectorPanel();
    private final CutsceneFileDialogue fileDialogue = new CutsceneFileDialogue();

    private boolean opened, hideGuiBefore;
    private long last = System.nanoTime();

    public CutsceneEditorScreen(CutsceneEditor newEditor) {
        super(Component.literal("Cutscene Editor"));
        // Même cinématique qu'à la fermeture : on garde son fichier, son historique et son état « non enregistré »
        editor = lastEditor != null && lastEditor.cutscene == newEditor.cutscene ? lastEditor : newEditor;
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
                    id -> switchTo(new Cutscene(id), null)
            );
            fileDialogue.render(
                    this::openFile,
                    (newId, path) -> {
                        switchTo(editor.cutscene.copyAs(newId), path);
                        save();
                    }
            );
            welcome.render(editor, () -> newPrompt.open("minecraft:"),
                    () -> fileDialogue.open(CutsceneFileDialogue.Mode.OPEN, editor.id),
                    this::resume, this::onClose, this::openFile);
            Ui.defaultLayout(ImGui.dockSpaceOverViewport());
            viewport.render(editor, dt);
            timeline.render(editor);
            inspector.render(editor);
            shortcuts();
        });
    }

    private void switchTo(Cutscene cutscene, Path file) {
        if(CutsceneManager.currentCutscene != null)
            CutsceneManager.currentCutscene.deactivate();
        CutsceneManager.currentCutscene = cutscene;
        editor = new CutsceneEditor(cutscene.getId(), cutscene);
        editor.file = file;
        cutscene.activate();
        welcome.hide();
    }

    private void openFile(Cutscene cutscene, Path file) {
        switchTo(cutscene, file);
        RecentCutscenes.add(cutscene.getId(), file);
    }

    /** Reprend la cinématique en cours, désactivée à la fermeture de l'éditeur. */
    private void resume() {
        editor.cutscene.deactivate();
        editor.cutscene.activate();
        welcome.hide();
    }

    private void mainMenu() {
        if(!ImGui.beginMainMenuBar()) return;
        if(ImGui.beginMenu("File")) {
            if(ImGui.menuItem("New cutscene", "Ctrl+N")) newPrompt.open("minecraft:");
            if(ImGui.menuItem("Open", "Ctrl+O")) fileDialogue.open(CutsceneFileDialogue.Mode.OPEN, editor.id);
            if(ImGui.menuItem("Save", "Ctrl+S")) saveOrAsk();
            if(ImGui.menuItem("Save as", "Ctrl+Alt+S")) fileDialogue.open(CutsceneFileDialogue.Mode.SAVE_AS, editor.id);
            if(ImGui.menuItem("Close", "F7")) onClose();
            ImGui.endMenu();
        }
        if(ImGui.beginMenu("Edit")) {
            if(ImGui.menuItem("Undo", "Ctrl+Z")) editor.undo();
            if(ImGui.menuItem("Redo", "Ctrl+Y")) editor.redo();
            ImGui.endMenu();
        }

        String title = editor.id == null ? "Untitled" : editor.id.toString();
        String save = Ui.iconLabel(Ui.SAVE, "Save");
        float width = ImGui.getWindowWidth(), textWidth = ImGui.calcTextSizeX(title);
        float saveX = width - Ui.buttonWidth(save) - Ui.px(8), titleX = (width - textWidth) / 2;
        if(titleX > ImGui.getCursorPosX() && titleX + textWidth + Ui.px(20) < saveX) {
            float x = ImGui.getWindowPosX() + titleX, y = ImGui.getWindowPosY(), h = ImGui.getWindowHeight();
            ImGui.getWindowDrawList().addText(x, y + (h - ImGui.getFontSize()) / 2, Ui.TEXT, title);
            if(editor.isDirty()) ImGui.getWindowDrawList().addCircleFilled(x + textWidth + Ui.px(11), y + h / 2 + 1, Ui.px(4), Ui.ACCENT);
        }
        ImGui.setCursorPosX(Math.max(ImGui.getCursorPosX(), saveX));
        if(Ui.ghost(save)) saveOrAsk();
        ImGui.endMainMenuBar();
    }

    private void shortcuts() {
        if(ImGui.getIO().getWantTextInput()) return;

        boolean control = ImGui.getIO().getKeyCtrl() || ImGui.getIO().getKeySuper();
        boolean shift = ImGui.getIO().getKeyShift();
        boolean alt = ImGui.getIO().getKeyAlt();

        if(ImGui.isKeyPressed(ImGuiKey.F7)) onClose();
        if(control && KeyLayoutHelper.pressed('n')) newPrompt.open("minecraft:");
        if(control && KeyLayoutHelper.pressed('o')) fileDialogue.open(CutsceneFileDialogue.Mode.OPEN, editor.id);
        if(welcome.isVisible()) return;

        if(control && KeyLayoutHelper.pressed('s')) saveOrAsk();
        if(control && alt && KeyLayoutHelper.pressed('s')) fileDialogue.open(CutsceneFileDialogue.Mode.SAVE_AS, editor.id);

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
            RecentCutscenes.add(editor.id, editor.file);
            if (mc.player != null)
                mc.player.displayClientMessage(Component.literal("Cutscene saved to file : " + editor.file), false);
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
        lastEditor = editor;
        ViewportAspect.reset();
        Minecraft.getInstance().options.hideGui = hideGuiBefore;
        ClientCameraManager.setActive(false);
        viewport.close();
        CutsceneManager.currentCutscene.deactivate();
        CutsceneManager.setEditor(false);
    }
}
