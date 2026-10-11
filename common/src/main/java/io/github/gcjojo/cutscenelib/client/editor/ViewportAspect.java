package io.github.gcjojo.cutscenelib.client.editor;

public class ViewportAspect {
    private static volatile float aspect = 0f;

    private ViewportAspect() {}

    public static float get() { return aspect; }
    public static void set(float value) { aspect = value; }
    public static void reset() { aspect = 0f; }
}
