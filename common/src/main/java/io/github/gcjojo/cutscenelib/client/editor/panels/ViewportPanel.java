package io.github.gcjojo.cutscenelib.client.editor.panels;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.extension.imguizmo.ImGuizmo;
import imgui.extension.imguizmo.flag.Mode;
import imgui.extension.imguizmo.flag.Operation;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiStyleVar;
import imgui.flag.ImGuiWindowFlags;
import io.github.gcjojo.cutscenelib.client.editor.*;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneElement;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;
import io.github.gcjojo.liblib.client.ClientCameraManager;
import io.github.gcjojo.liblib.math.CameraMath;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import static io.github.gcjojo.cutscenelib.client.editor.Ui.px;

// Claude Slop
public class ViewportPanel {
    private static final String[] RATIO_NAMES = { "Free", "16:9", "21:9", "4:3", "1:1" };
    private static final float[] RATIOS = { 0f, 16f / 9, 21f / 9, 4f / 3, 1f };
    private int ratioIdx = 0;

    private static final int WHITE = 0xFFFFFFFF;

    private final EditorCamera camera = new EditorCamera();
    private TextureTarget target;

    public EditorCamera camera() { return camera; }

    public void capture() {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if(target == null || target.width != main.width || target.height != main.height)
        {
            if(target != null) target.destroyBuffers();
            target = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
        }

        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, target.frameBufferId);
        GL30.glBlitFramebuffer(0, 0, main.width, main.height, 0, 0, target.width, target.height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        forceOpaqueAlpha();
        main.bindWrite(false);
    }

    private void forceOpaqueAlpha() {
        target.bindWrite(false);
        RenderSystem.disableScissor();
        RenderSystem.colorMask(false, false, false, true);
        RenderSystem.clearColor(0f, 0f, 0f, 1f);
        RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.colorMask(true, true, true, true);
    }

    public void close() {
        if(target != null) target.destroyBuffers();
        target = null;
    }

    public void render(CutsceneEditor ed, float dt) {
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, 0f, 0f);
        ImGui.pushStyleColor(ImGuiCol.WindowBg, Ui.LINE);
        Ui.nextPanel();
        ImGui.begin("Viewport", ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse);
        ImGui.popStyleColor();
        ImGui.popStyleVar();
        ImVec2 panel = ImGui.getCursorScreenPos();

        ImVec2 avail = ImGui.getContentRegionAvail();
        if (target == null || avail.x < 8 || avail.y < 8) { ImGui.end(); return; }

        float w = avail.x, h = avail.y;
        float ratio = RATIOS[ratioIdx];
        if(ratio > 0) {
            h = w / ratio;
            if(h > avail.y) { h = avail.y; w = h * ratio; }
            ImGui.setCursorPos(ImGui.getCursorPosX() + (avail.x - w) * 0.5f, ImGui.getCursorPosY() + (avail.y - h) * 0.5f);
        }
        float aspect = w / h;
        ViewportAspect.set(aspect);

        ImVec2 p = ImGui.getCursorScreenPos();
        ImGui.image(target.getColorTextureId(), w, h, 0, 1, 1, 0); // texture OpenGL : axe V inversé
        boolean hovered = ImGui.isItemHovered();

        if (!ed.previewCamera) camera.update(hovered, dt);
        overlay(ed, p.x, p.y, w, h, aspect);
        toolbar(ed, panel.x, panel.y, avail.x, avail.y);
        ImGui.end();
    }

    /** Outils posés sur l'image, à dessiner en dernier. Sans place, les boutons ne gardent que leur icône. */
    private void toolbar(CutsceneEditor ed, float x, float y, float w, float h) {
        String ratio = Ui.iconLabel(RATIO_NAMES[ratioIdx], Ui.DOWN);
        String[] tools = {Ui.iconLabel(Ui.MOVE, "Move"), Ui.iconLabel(Ui.ROTATE, "Rotate"), "Local", "Global",
                Ui.iconLabel(Ui.CAMERA_ICON, "Camera view"), Ui.iconLabel(Ui.FRUSTUM, "Frustums")};
        if (groupWidth(tools) + Ui.buttonWidth(ratio) + px(50) > w)
            tools = new String[]{Ui.MOVE, Ui.ROTATE, "L", "G", Ui.CAMERA_ICON, Ui.FRUSTUM};

        float top = y + px(10);
        float next = group(x + px(10), top, tools[0], tools[1]) + px(8);
        if (Ui.toggle(tools[0], ed.gizmoOperation == Operation.TRANSLATE)) ed.gizmoOperation = Operation.TRANSLATE;
        Ui.tooltip("Move the selected element");
        ImGui.sameLine(0, px(2));
        if (Ui.toggle(tools[1], ed.gizmoOperation == Operation.ROTATE)) ed.gizmoOperation = Operation.ROTATE;
        Ui.tooltip("Rotate the selected element");

        group(next, top, tools[2], tools[3]);
        if (Ui.toggle(tools[2], ed.gizmoCoordinateMode == Mode.LOCAL)) ed.gizmoCoordinateMode = Mode.LOCAL;
        Ui.tooltip("Use the axes of the element");
        ImGui.sameLine(0, px(2));
        if (Ui.toggle(tools[3], ed.gizmoCoordinateMode == Mode.WORLD)) ed.gizmoCoordinateMode = Mode.WORLD;
        Ui.tooltip("Use the axes of the world");

        group(x + w - px(10) - groupWidth(tools[4], tools[5], ratio), top, tools[4], tools[5], ratio);
        if (Ui.toggle(tools[4], ed.previewCamera)) ed.previewCamera = !ed.previewCamera;
        Ui.tooltip("Look through the cutscene camera");
        ImGui.sameLine(0, px(2));
        if (Ui.toggle(tools[5], ed.showFrustums)) ed.showFrustums = !ed.showFrustums;
        Ui.tooltip("Show what each camera sees");
        ImGui.sameLine(0, px(2));
        if (Ui.ghost(ratio)) ImGui.openPopup("ratio");
        Ui.tooltip("Aspect ratio");
        ImGui.pushStyleVar(ImGuiStyleVar.WindowPadding, px(8), px(8));
        if (ImGui.beginPopup("ratio")) {
            for (int i = 0; i < RATIOS.length; i++)
                if (ImGui.menuItem(RATIO_NAMES[i], "", i == ratioIdx)) ratioIdx = i;
            ImGui.endPopup();
        }
        ImGui.popStyleVar();

        if (ed.previewCamera || h < px(120)) return;
        String hint = "Right click + WASD to fly";
        float hintW = ImGui.calcTextSizeX(hint) + px(16), hintH = ImGui.getFontSize() + px(10), hintY = y + h - hintH - px(10);
        ImDrawList dl = ImGui.getWindowDrawList();
        dl.addRectFilled(x + px(10), hintY, x + px(10) + hintW, hintY + hintH, Ui.alpha(Ui.PANEL, 0xD8), px(5));
        dl.addText(x + px(18), hintY + px(5), Ui.TEXT, hint);
    }

    private static float groupWidth(String... labels) {
        float width = px(6) + px(2) * (labels.length - 1);
        for (String label : labels) width += Ui.buttonWidth(label);
        return width;
    }

    /** Dessine le fond d'un groupe de boutons, place le curseur dedans et renvoie son bord droit. */
    private static float group(float x, float y, String... labels) {
        float width = groupWidth(labels);
        ImGui.getWindowDrawList().addRectFilled(x, y, x + width, y + ImGui.getFrameHeight() + px(6), Ui.alpha(Ui.PANEL, 0xEC), px(7));
        ImGui.setCursorScreenPos(x + px(3), y + px(3));
        return x + width;
    }

    private void overlay(CutsceneEditor ed, float x, float y, float w, float h, float aspect) {
        Vec3 cam = ClientCameraManager.getPosition();
        Vector3f rot = ClientCameraManager.getRotation();

        // Espace « relatif à la caméra », comme le rendu de Minecraft : la vue n'a que la rotation.
        Matrix4f view = new Matrix4f().rotation(CameraMath.toQuat(rot).conjugate());
        float fov = Minecraft.getInstance().options.fov().get();
        Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(fov), aspect, 0.05f, 512f);
        Matrix4f viewProj = new Matrix4f(proj).mul(view);

        ImDrawList dl = ImGui.getWindowDrawList();
        dl.pushClipRect(x, y, x + w, y + h, true);

        CutsceneElement e = ed.entity();
        if (e != null) drawPath(ed, e, dl, viewProj, cam, x, y, w, h);

        Window win = Minecraft.getInstance().getWindow();
        float outputAspect = RATIOS[ratioIdx] > 0 ? RATIOS[ratioIdx] : (float) win.getWidth() / win.getHeight();
        CameraFrustumGizmo.drawAll(ed, dl, viewProj, cam, x, y, w, h, outputAspect);

        AnchorPointGizmo.draw(ed, ed.cutscene.getAnchor(), dl, viewProj, cam, x, y, w, h);

        dl.popClipRect();

        if (e == null || ed.playing || ed.previewCamera) return;
        Vec3 wp = ed.toWorldPos(e, ed.frame);
        if (wp == null) return;
        if (ed.gizmoOperation == Operation.ROTATE && !e.tracks.containsKey("rot")) return;

        Matrix4f model = new Matrix4f()
                .translation((float) (wp.x - cam.x), (float) (wp.y - cam.y), (float) (wp.z - cam.z))
                .rotate(ed.toWorldQuat(e, ed.frame));
        float[] viewArr = new float[16], projArr = new float[16], modelArr = new float[16];
        view.get(viewArr); proj.get(projArr); model.get(modelArr); // colonne-major, comme ImGuizmo

        ImGuizmo.setOrthographic(false);
        ImGuizmo.setDrawList();
        ImGuizmo.setRect(x, y, w, h);
        ImGuizmo.manipulate(viewArr, projArr, ed.gizmoOperation, ed.gizmoCoordinateMode, modelArr);

        if (ImGuizmo.isUsing()) {
            Matrix4f m = new Matrix4f().set(modelArr);
            Vector3f t = m.getTranslation(new Vector3f());
            Quaternionf q = m.getNormalizedRotation(new Quaternionf());
            ed.onGizmo(e, new Vec3(cam.x + t.x, cam.y + t.y, cam.z + t.z), q);
        }
    }

    private void drawPath(CutsceneEditor ed, CutsceneElement e, ImDrawList dl, Matrix4f vp, Vec3 cam,
                          float x, float y, float w, float h) {
        CutsceneTrack<?> pos = e.tracks.get("pos");
        if (pos == null || pos.type() != TrackTypes.POSITION) return;

        int color = Ui.typeColor(e.type());
        float[] prev = null;
        for (float f = 0; f <= ed.length(); f += 2) {
            Vec3 wp = ed.toWorldPos(e, f);
            float[] s = wp == null ? null : project(wp, vp, cam, x, y, w, h);
            if (prev != null && s != null) dl.addLine(prev[0], prev[1], s[0], s[1], color, px(2));
            prev = s;
        }
        for (float f : pos.keyframes().keySet()) {
            Vec3 wp = ed.toWorldPos(e, f);
            float[] s = wp == null ? null : project(wp, vp, cam, x, y, w, h);
            if (s == null) continue;
            Ui.diamond(dl, s[0], s[1], px(6), f == ed.selectedKey ? WHITE : color);
        }
    }

    /** Monde → pixels écran, ou null si le point est derrière la caméra. */
    private static float[] project(Vec3 world, Matrix4f vp, Vec3 cam, float x, float y, float w, float h) {
        Vector4f v = new Vector4f((float) (world.x - cam.x), (float) (world.y - cam.y), (float) (world.z - cam.z), 1);
        vp.transform(v);
        if (v.w <= 0.001f) return null;
        float nx = v.x / v.w, ny = v.y / v.w;
        return new float[]{x + (nx * 0.5f + 0.5f) * w, y + (1 - (ny * 0.5f + 0.5f)) * h};
    }

}
