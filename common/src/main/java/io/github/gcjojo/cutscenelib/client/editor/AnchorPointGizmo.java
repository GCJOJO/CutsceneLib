package io.github.gcjojo.cutscenelib.client.editor;

import imgui.ImDrawList;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

// Gemini Slop
public class AnchorPointGizmo {
    private static final int COLOR = 0x9940B8F0;
    private static final float HALF_SIZE = 0.5f;

    private AnchorPointGizmo() {}

    public static void draw(CutsceneEditor editor, Cutscene.AnchorPoint anchorPoint, ImDrawList drawList, Matrix4f viewport, Vec3 cam, float x, float y, float w, float h) {
        Vec3 pos = anchorPoint.anchorPos();
        Quaternionf q = anchorPoint.quat();

        if(pos == null || q == null) return;

        Vector3f origin = new Vector3f(
                (float) (pos.x - cam.x),
                (float) (pos.y - cam.y),
                (float) (pos.z - cam.z));

        Vector3f[] localCorners = new Vector3f[] {
                new Vector3f(-HALF_SIZE, -HALF_SIZE, -HALF_SIZE), // 0: Bas-Gauche-Arrière
                new Vector3f( HALF_SIZE, -HALF_SIZE, -HALF_SIZE), // 1: Bas-Droite-Arrière
                new Vector3f( HALF_SIZE,  HALF_SIZE, -HALF_SIZE), // 2: Haut-Droite-Arrière
                new Vector3f(-HALF_SIZE,  HALF_SIZE, -HALF_SIZE), // 3: Haut-Gauche-Arrière
                new Vector3f(-HALF_SIZE, -HALF_SIZE,  HALF_SIZE), // 4: Bas-Gauche-Avant
                new Vector3f( HALF_SIZE, -HALF_SIZE,  HALF_SIZE), // 5: Bas-Droite-Avant
                new Vector3f( HALF_SIZE,  HALF_SIZE,  HALF_SIZE), // 6: Haut-Droite-Avant
                new Vector3f(-HALF_SIZE,  HALF_SIZE,  HALF_SIZE)  // 7: Haut-Gauche-Avant
        };

        Vector4f[] corners = new Vector4f[8];
        for(int i = 0; i < 8 ; i++) {
            Vector3f worldPt = q.transform(localCorners[i], new Vector3f()).add(origin);
            corners[i] = clip(viewport, worldPt);
        }

        // Back face
        line(drawList, corners[0], corners[1], x, y, w, h, COLOR, 1.5f);
        line(drawList, corners[1], corners[2], x, y, w, h, COLOR, 1.5f);
        line(drawList, corners[2], corners[3], x, y, w, h, COLOR, 1.5f);
        line(drawList, corners[3], corners[0], x, y, w, h, COLOR, 1.5f);

        // Front Face
        line(drawList, corners[4], corners[5], x, y, w, h, COLOR, 1.5f);
        line(drawList, corners[5], corners[6], x, y, w, h, COLOR, 1.5f);
        line(drawList, corners[6], corners[7], x, y, w, h, COLOR, 1.5f);
        line(drawList, corners[7], corners[4], x, y, w, h, COLOR, 1.5f);

        // Side / Bottom / Up Faces
        line(drawList, corners[0], corners[4], x, y, w, h, COLOR, 1.5f);
        line(drawList, corners[1], corners[5], x, y, w, h, COLOR, 1.5f);
        line(drawList, corners[2], corners[6], x, y, w, h, COLOR, 1.5f);
        line(drawList, corners[3], corners[7], x, y, w, h, COLOR, 1.5f);
    }

    private static Vector4f clip(Matrix4f vp, Vector3f p) {
        return vp.transform(new Vector4f(p, 1f));
    }

    private static void line(ImDrawList dl, Vector4f a, Vector4f b, float x, float y, float w, float h,
                             int col, float thickness) {
        float da = a.z + a.w, db = b.z + b.w; // >= 0 : devant le plan proche
        if (da < 0 && db < 0) return;

        Vector4f p = a, q = b;
        if (da < 0) p = a.lerp(b, da / (da - db), new Vector4f());
        else if (db < 0) q = b.lerp(a, db / (db - da), new Vector4f());

        dl.addLine(
                x + (p.x / p.w * 0.5f + 0.5f) * w,
                y + (1.0f - (p.y / p.w * 0.5f + 0.5f)) * h,
                x + (q.x / q.w * 0.5f + 0.5f) * w,
                y + (1.0f - (q.y / q.w * 0.5f + 0.5f)) * h,
                col, thickness
        );
    }
}
