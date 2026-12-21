package io.github.gcjojo.cutscenelib.cutscene.entities;

import com.mojang.serialization.MapCodec;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.client.CutsceneTextDisplay;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import io.github.gcjojo.cutscenelib.serialization.TrackType;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;
import lombok.Data;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec2;

import java.util.Map;

@Data
public class CutsceneText extends CutsceneElement {
    private String text = "Text";
    private Vec2 screenPosition = new Vec2(0.5f, 0.8f);
    private float scale = 1f;
    private float opacity = 1f;
    private float reveal = 1f;

    private CutsceneTextDisplay display = null;
    public static final MapCodec<CutsceneText> CODEC = tracksOnlyCodec(CutsceneText::new);

    public static final CutsceneEntityType<CutsceneText> TYPE =
            new CutsceneEntityType<>(ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "text"), CODEC, CutsceneText::new);

    public CutsceneText() {
        bind("text", TrackTypes.TEXT, this::getText, this::setText);
        bind("screen_pos", TrackTypes.SCREEN_POSITION, this::getScreenPosition, this::setScreenPosition);
        bind("scale", TrackTypes.NUMBER, this::getScale, this::setScale);
        bind("opacity", TrackTypes.NUMBER, this::getOpacity, this::setOpacity);
        bind("reveal",  TrackTypes.NUMBER, this::getReveal, this::setReveal);

        addTrack("text");
    }

    @Override
    public void activate() { }

    @Override
    public void deactivate() { }

    @Override
    protected void onApplied() {
        if(display == null) display = new CutsceneTextDisplay();
        display.draw(text, screenPosition, scale, opacity, reveal);
    }

    @Override
    public CutsceneEntityType<?> type() {
        return TYPE;
    }
}
