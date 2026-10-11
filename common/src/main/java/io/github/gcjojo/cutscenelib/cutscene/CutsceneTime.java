package io.github.gcjojo.cutscenelib.cutscene;

public class CutsceneTime {
    public static final float FPS = 20f;

    public static float framesFor(float seconds) {
        return Math.min(seconds, 0.1f) * FPS;
    }
}
