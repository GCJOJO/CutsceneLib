package io.github.gcjojo.cutscenelib.client.editor;

import com.mojang.blaze3d.vertex.BufferUploader;
import dev.architectury.platform.Platform;
import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.extension.imguizmo.ImGuizmo;
import imgui.flag.ImGuiConfigFlags;
import imgui.gl3.ImGuiImplGl3;
import imgui.glfw.ImGuiImplGlfw;
import net.minecraft.client.Minecraft;

// Claude Slop
public final class ImGuiLayer {
    private static final ImGuiImplGlfw GLFW = new ImGuiImplGlfw();
    private static final ImGuiImplGl3 GL3 = new ImGuiImplGl3();
    private static boolean initialized;

    private ImGuiLayer() {}

    /** Paresseux : appelé à l'ouverture de l'éditeur, donc après que Minecraft ait posé ses callbacks GLFW. */
    public static void ensureInit() {
        if (initialized) return;
        ImGui.createContext();
        ImGuiIO io = ImGui.getIO();
        io.setIniFilename(Platform.getConfigFolder().resolve("cutscenelib_editor_v2.ini").toString());
        io.addConfigFlags(ImGuiConfigFlags.NavEnableKeyboard | ImGuiConfigFlags.DockingEnable);
        Ui.load(wantedScale());
        // true = ImGui s'installe sur les callbacks existants et les chaîne : Minecraft les reçoit toujours.
        GLFW.init(Minecraft.getInstance().getWindow().getWindow(), true);
        GL3.init("#version 150");
        initialized = true;
    }

    private static float wantedScale() {
        return Ui.scaleFor(Minecraft.getInstance().getWindow().getScreenHeight());
    }

    public static void frame(Runnable ui) {
        if (Ui.scale() != wantedScale()) { // la fenêtre a changé de taille : polices à la nouvelle échelle
            Ui.load(wantedScale());
            GL3.destroyFontsTexture();
            GL3.createFontsTexture();
        }
        GL3.newFrame();
        GLFW.newFrame();
        ImGui.newFrame();
        ImGuizmo.beginFrame();
        ui.run();
        ImGui.render();
        GL3.renderDrawData(ImGui.getDrawData());
        BufferUploader.reset(); // invalide le cache de VAO/VBO de Mojang
    }

    /** À appeler à l'arrêt du client (ex. ClientLifecycleEvent.CLIENT_STOPPING). */
    public static void shutdown() {
        if (!initialized) return;
        GL3.shutdown();
        GLFW.shutdown();
        ImGui.destroyContext();
        initialized = false;
    }
}

