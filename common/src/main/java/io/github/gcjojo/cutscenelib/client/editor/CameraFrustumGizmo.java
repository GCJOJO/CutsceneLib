package io.github.gcjojo.cutscenelib.client.editor;

import imgui.ImDrawList;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneCamera;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneElement;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

// Claude Slop
public class CameraFrustumGizmo {
    private static final float NEAR = 0.3f;    // distance du plan proche dessiné
    private static final float LENGTH = 3f;    // longueur d'affichage du frustum, pas le vrai plan lointain
    private static final int SELECTED = Ui.CAMERA, NORMAL = Ui.alpha(Ui.CAMERA, 0x99), GHOST = Ui.alpha(Ui.CAMERA, 0x40);

    private CameraFrustumGizmo() {}

    public static void drawAll(CutsceneEditor ed, ImDrawList dl, Matrix4f vp, Vec3 cam,
                               float x, float y, float w, float h, float aspect) {
        if (!ed.shouldShowFrustums()) return;
        CutsceneElement selected = ed.entity();

        for (CutsceneElement e : ed.cutscene.elements()) {
            if (!(e instanceof CutsceneCamera)) continue;
            boolean sel = e == selected;

            if (sel) { // frustums fantômes, plus courts, à chaque keyframe de position
                CutsceneTrack<?> pos = e.tracks.get("pos");
                if (pos != null)
                    for (float f : pos.keyframes().keySet())
                        if (f != ed.frame) draw(ed, e, f, dl, vp, cam, x, y, w, h, aspect, GHOST, 1f, 0.5f);
            }
            draw(ed, e, ed.frame, dl, vp, cam, x, y, w, h, aspect, sel ? SELECTED : NORMAL, sel ? 2f : 1.5f, 1f);
        }
    }

    private static void draw(CutsceneEditor ed, CutsceneElement e, float frame, ImDrawList dl, Matrix4f vp, Vec3 cam,
                             float x, float y, float w, float h, float aspect,
                             int col, float thickness, float lengthScale) {
        Vec3 pos = ed.toWorldPos(e, frame);
        if (pos == null) return;

        Quaternionf q = ed.toWorldQuat(e, frame);
        float tanHalf = (float) Math.tan(Math.toRadians(ed.fov(e, frame)) / 2); // fov vertical, comme Minecraft
        float len = LENGTH * lengthScale;

        Vector3f origin = new Vector3f((float) (pos.x - cam.x), (float) (pos.y - cam.y), (float) (pos.z - cam.z));
        Vector4f apex = clip(vp, origin);
        Vector4f[] near = ring(q, origin, vp, NEAR, tanHalf, aspect);
        Vector4f[] far = ring(q, origin, vp, len, tanHalf, aspect);

        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            line(dl, apex, far[i], x, y, w, h, col, thickness);
            line(dl, near[i], near[j], x, y, w, h, col, thickness);
            line(dl, far[i], far[j], x, y, w, h, col, thickness);
        }

        // Triangle au-dessus du plan lointain : indique le haut de la caméra (donc le roll)
        float hh = tanHalf * len, hw = hh * aspect;
        Vector4f left = clip(vp, q.transform(new Vector3f(-hw * 0.2f, hh, -len)).add(origin));
        Vector4f right = clip(vp, q.transform(new Vector3f(hw * 0.2f, hh, -len)).add(origin));
        Vector4f top = clip(vp, q.transform(new Vector3f(0, hh * 1.3f, -len)).add(origin));
        line(dl, left, top, x, y, w, h, col, thickness);
        line(dl, top, right, x, y, w, h, col, thickness);
        line(dl, left, right, x, y, w, h, col, thickness);
    }

    /** Les 4 coins d'un plan perpendiculaire à l'axe de visée (-Z local), en coordonnées clip. */
    private static Vector4f[] ring(Quaternionf q, Vector3f origin, Matrix4f vp, float d, float tanHalf, float aspect) {
        float hh = tanHalf * d, hw = hh * aspect;
        float[][] c = {{-hw, hh}, {hw, hh}, {hw, -hh}, {-hw, -hh}};
        Vector4f[] out = new Vector4f[4];
        for (int i = 0; i < 4; i++)
            out[i] = clip(vp, q.transform(new Vector3f(c[i][0], c[i][1], -d)).add(origin));
        return out;
    }

    private static Vector4f clip(Matrix4f vp, Vector3f p) {
        return vp.transform(new Vector4f(p, 1f));
    }

    /** Segment en coordonnées clip, rogné contre le plan proche pour ne pas projeter derrière la caméra. */
    private static void line(ImDrawList dl, Vector4f a, Vector4f b, float x, float y, float w, float h,
                             int col, float thickness) {
        float da = a.z + a.w, db = b.z + b.w; // >= 0 : devant le plan proche
        if (da < 0 && db < 0) return;

        Vector4f p = a, q = b;
        if (da < 0) p = a.lerp(b, da / (da - db), new Vector4f());
        else if (db < 0) q = b.lerp(a, db / (db - da), new Vector4f());

        dl.addLine(x + (p.x / p.w * 0.5f + 0.5f) * w, y + (1 - (p.y / p.w * 0.5f + 0.5f)) * h,
                x + (q.x / q.w * 0.5f + 0.5f) * w, y + (1 - (q.y / q.w * 0.5f + 0.5f)) * h,
                col, thickness);
    }

}
