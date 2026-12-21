package io.github.gcjojo.cutscenelib.client;

import com.mojang.blaze3d.platform.Window;
import io.github.gcjojo.cutscenelib.client.editor.ViewportAspect;
import io.github.gcjojo.liblib.client.TextRenderer;
import io.github.gcjojo.liblib.client.gui.elements.GuiRichText;
import io.github.gcjojo.liblib.client.gui.elements.GuiText;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec2;

public class CutsceneTextDisplay {
    private GuiRichText element = null;
    private String currentText = null;

    public void draw(String text, Vec2 screenPosition, float scale, float opacity, float reveal) {
        if(text.isBlank()) return;

        if(!text.equals(currentText)) {
            element = new GuiRichText(null, Component.translatable(text));
            element.setHorizontalAlignment(GuiText.TextHorizontalAlignment.Center);
            element.setVerticalAlignment(GuiText.TextVerticalAlignment.Center);
            currentText = text;
        }

        int length = element.getStyledCharacters().size();
        int visible = Math.clamp(Math.round(reveal * length), 0, length);
        if(visible == 0) return;
        element.setDrawnCharacters(visible == length ? -1 : visible - 1);

        Window window = Minecraft.getInstance().getWindow();
        float viewport = ViewportAspect.get();
        float stretch = viewport > 0 ? viewport * window.getHeight() / window.getWidth() : 1f;
        element.setPosition(new Vec2(screenPosition.x * window.getGuiScaledWidth(), screenPosition.y * window.getGuiScaledHeight()));
        element.setScale(new Vec2(scale / stretch, scale));
        element.setAlpha(Math.round(opacity * 255));

        TextRenderer.drawThisFrame(element);
    }
}
