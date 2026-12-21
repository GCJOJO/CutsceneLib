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

// Claude Slop
public class ViewportPanel {
    private static final String[] RATIO_NAMES = { "Free", "16:9", "21:9", "4:3", "1:1" };
    private static final float[] RATIOS = { 0f, 16f / 9, 21f / 9, 4f / 3, 1f };
    private int ratioIdx = 0;

    private static final int PATH = 0xFF40B8F0, KEY = 0xFF40B8F0, WHITE = 0xFFFFFFFF;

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
        ImGui.begin("Viewport");
        toolbar(ed);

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
        ImGui.end();
    }

    private void toolbar(CutsceneEditor ed) {
        if (ImGui.radioButton("Move", ed.gizmoOperation == Operation.TRANSLATE)) ed.gizmoOperation = Operation.TRANSLATE;
        ImGui.sameLine();
        if (ImGui.radioButton("Rotate", ed.gizmoOperation == Operation.ROTATE)) ed.gizmoOperation = Operation.ROTATE;
        ImGui.sameLine();
        if (ImGui.radioButton("Local", ed.gizmoCoordinateMode == Mode.LOCAL)) ed.gizmoCoordinateMode = Mode.LOCAL;
        ImGui.sameLine();
        if (ImGui.radioButton("Global", ed.gizmoCoordinateMode == Mode.WORLD)) ed.gizmoCoordinateMode = Mode.WORLD;
        ImGui.sameLine();
        if (ImGui.checkbox("Camera View", ed.previewCamera)) ed.previewCamera = !ed.previewCamera;
        ImGui.sameLine();
        if (ImGui.checkbox("Frustums", ed.showFrustums)) ed.showFrustums = !ed.showFrustums;
        ImGui.sameLine();
        ImGui.setNextItemWidth(80);
        if (ImGui.beginCombo("##ratio", RATIO_NAMES[ratioIdx])) {
            for (int i = 0; i < RATIOS.length; i++)
                if (ImGui.selectable(RATIO_NAMES[i], i == ratioIdx)) ratioIdx = i;
            ImGui.endCombo();
        }
        ImGui.sameLine();
        ImGui.textDisabled("Right Click + WASD to fly");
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

        float[] prev = null;
        for (float f = 0; f <= ed.length(); f += 2) {
            Vec3 wp = ed.toWorldPos(e, f);
            float[] s = wp == null ? null : project(wp, vp, cam, x, y, w, h);
            if (prev != null && s != null) dl.addLine(prev[0], prev[1], s[0], s[1], PATH, 1.5f);
            prev = s;
        }
        for (float f : pos.keyframes().keySet()) {
            Vec3 wp = ed.toWorldPos(e, f);
            float[] s = wp == null ? null : project(wp, vp, cam, x, y, w, h);
            if (s == null) continue;
            int col = f == ed.selectedKey ? WHITE : KEY;
            dl.addQuadFilled(s[0], s[1] - 5, s[0] + 5, s[1], s[0], s[1] + 5, s[0] - 5, s[1], col);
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
