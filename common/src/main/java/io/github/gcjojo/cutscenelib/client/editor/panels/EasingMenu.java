package io.github.gcjojo.cutscenelib.client.editor.panels;

import imgui.ImGui;
import io.github.gcjojo.liblib.tween.Easing;
import io.github.gcjojo.liblib.tween.Easings;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

// Claude Slop
public class EasingMenu {
    private EasingMenu() {}

    /** À appeler dans un popup ou un menu déjà ouvert. */
    public static void render(Easing current, Consumer<Easing> pick) {
        Map<String, List<String>> groups = new LinkedHashMap<>();

        for (String name : Easings.names()) {
            int i = name.indexOf('_');
            if (i < 0 || name.indexOf(':') >= 0) {            // « linear », ou easing d'un mod (« monmod:truc »)
                Easing e = Easings.get(name);
                if (ImGui.menuItem(pretty(name), "", e == current)) pick.accept(e);
            } else {
                groups.computeIfAbsent(name.substring(0, i), k -> new ArrayList<>()).add(name);
            }
        }
        ImGui.separator();

        for (var group : groups.entrySet()) {
            if (!ImGui.beginMenu(pretty(group.getKey()))) continue;
            for (String name : group.getValue()) {
                Easing e = Easings.get(name);
                String label = pretty(name.substring(name.indexOf('_') + 1));
                if (ImGui.menuItem(label, "", e == current)) pick.accept(e);
            }
            ImGui.endMenu();
        }
    }

    /** « in_out » → « In Out ». */
    private static String pretty(String s) {
        StringBuilder sb = new StringBuilder();
        for (String part : s.split("_")) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }
}
