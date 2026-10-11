package io.github.gcjojo.cutscenelib.client.editor;

import imgui.ImGui;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiMouseButton;
import io.github.gcjojo.liblib.client.ClientCameraManager;
import io.github.gcjojo.liblib.utils.MathUtils;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

// Claude Slop
public final class EditorCamera {
    private Vec3 pos = Vec3.ZERO;
    private float pitch, yaw;

    private static final float NORMAL_MOVE_SPEED = 10f;
    private static final float RAPID_MOVE_SPEED = 30f;
    private static final float MOUSE_SPEED = 0.15f;

    public void resetFromGameCamera() {
        Camera cam = Minecraft.getInstance().gameRenderer.getMainCamera();
        pos = cam.getPosition();
        pitch = cam.getXRot();
        yaw = cam.getYRot();
    }

    public void update(boolean hovered, float dt) {
        var io = ImGui.getIO();
        if(!io.getWantTextInput())
        {
            if(hovered && ImGui.isMouseDown(ImGuiMouseButton.Right)) {
                yaw += io.getMouseDeltaX() * MOUSE_SPEED;
                pitch= MathUtils.clamp(pitch + io.getMouseDeltaY() * MOUSE_SPEED, -90f, 90f);
            }

            if(!ImGui.getIO().getKeyCtrl())
            {
                double speed = (io.getKeyShift() ? RAPID_MOVE_SPEED : NORMAL_MOVE_SPEED) * dt;
                Vec3 fwd = Vec3.directionFromRotation(pitch, yaw);
                Vec3 right = fwd.cross(new Vec3(0, 1, 0)).normalize();
                Vec3 move = Vec3.ZERO;
                if(ImGui.isKeyDown(ImGuiKey.W)) move = move.add(fwd);
                if(ImGui.isKeyDown(ImGuiKey.S)) move = move.subtract(fwd);
                if(ImGui.isKeyDown(ImGuiKey.A)) move = move.subtract(right);
                if(ImGui.isKeyDown(ImGuiKey.D)) move = move.add(right);
                if(ImGui.isKeyDown(ImGuiKey.E)) move = move.add(new Vec3(0,  1, 0));
                if(ImGui.isKeyDown(ImGuiKey.Q)) move = move.add(new Vec3(0, -1, 0));
                pos = pos.add(move.scale(speed));
            }
        }

        ClientCameraManager.setPosition(pos);
        ClientCameraManager.setRotation(new Vector3f(pitch, yaw, 0f));
    }
}
