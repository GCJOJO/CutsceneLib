package io.github.gcjojo.cutscenelib.client;

import imgui.ImGui;
import imgui.flag.ImGuiKey;
import org.lwjgl.glfw.GLFW;

// Claude Slop
public class KeyLayoutHelper {
    private KeyLayoutHelper() {}

    public static int key(char letter) {
        String wanted = String.valueOf(Character.toLowerCase(letter));
        for(int k = GLFW.GLFW_KEY_A; k <= GLFW.GLFW_KEY_Z; k++) {
            String name = GLFW.glfwGetKeyName(k, 0);

            if(name != null && name.equalsIgnoreCase(wanted))
                return ImGuiKey.A + (k - GLFW.GLFW_KEY_A);
        }

        return ImGuiKey.A + (Character.toLowerCase(letter) - 'a');
    }

    public static boolean pressed(char letter) {
        return ImGui.isKeyPressed(key(letter));
    }
}
