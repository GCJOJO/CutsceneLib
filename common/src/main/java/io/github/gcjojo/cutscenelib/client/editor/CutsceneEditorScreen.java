package io.github.gcjojo.cutscenelib.client.editor;

import imgui.ImGui;
import imgui.flag.ImGuiKey;
import io.github.gcjojo.cutscenelib.client.editor.panels.InspectorPanel;
import io.github.gcjojo.cutscenelib.client.editor.panels.TimelinePanel;
import io.github.gcjojo.cutscenelib.client.editor.panels.ViewportPanel;
import io.github.gcjojo.liblib.client.ClientCameraManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;

// Claude Slop
public class CutsceneEditorScreen extends Screen {
    private final CutsceneEditor editor;
    private final ViewportPanel viewport = new ViewportPanel();
    private final TimelinePanel timeline = new TimelinePanel();
    private final InspectorPanel inspector = new InspectorPanel();

    private boolean opened, hideGuiBefore;
    private long last = System.nanoTime();

    public CutsceneEditorScreen(CutsceneEditor newEditor) {
        super(Component.literal("Cutscene Editor"));
        editor = newEditor;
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
        float dt = (now - last) / 1e9f; // Maybe do multiplication by the inverse instead
        last = now;
        editor.advance(dt);
        editor.applyPreview();

        ImGuiLayer.frame(() -> {
            mainMenu();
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
            if(ImGui.menuItem("Save", "Ctrl+S")) save();
            if(ImGui.menuItem("Close")) onClose();
            ImGui.endMenu();
        }
        ImGui.endMainMenuBar();
    }

    private void shortcuts() {
        if(ImGui.getIO().getWantTextInput()) return;
        if(ImGui.getIO().getKeyCtrl() && ImGui.isKeyPressed(ImGuiKey.S)) save();
        if (ImGui.isKeyPressed(ImGuiKey.Space)) editor.togglePlay();
        if (ImGui.isKeyPressed(ImGuiKey.Delete)) editor.deleteSelectedKey();
    }

    private void save() {
        try {
            Minecraft mc = Minecraft.getInstance();
            var path = editor.save();
            if (mc.player != null)
                mc.player.displayClientMessage(Component.literal("Cutscene saved to file : " + path), false);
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
        Minecraft.getInstance().options.hideGui = hideGuiBefore;
        ClientCameraManager.setActive(false);
        viewport.close();
    }
}
