package io.github.gcjojo.cutscenelib.client.editor;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImFontConfig;
import imgui.ImGui;
import imgui.ImGuiStyle;
import imgui.ImGuiWindowClass;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiDir;
import imgui.flag.ImGuiStyleVar;
import imgui.internal.flag.ImGuiDockNodeFlags;
import imgui.type.ImInt;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneElement;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;

// Claude Slop
/** Couleurs, polices, icônes et petits widgets communs à tous les panneaux de l'éditeur. */
public final class Ui {
    // ---- couleurs (format ImGui : ABGR) ----------------------------------------------------

    public static final int BG = rgb(0x131417), PANEL = rgb(0x1C1E22), RAISED = rgb(0x272A30), HOVER = rgb(0x31353C);
    public static final int LINE = rgb(0x0D0E10), GRID = rgb(0x282B31);
    public static final int TEXT = rgb(0xE4E6EA), DIM = rgb(0x989EAA);
    public static final int ACCENT = rgb(0xF0B840), ACCENT_HOVER = rgb(0xF7C860), ON_ACCENT = rgb(0x1B1505);
    public static final int PLAYHEAD = rgb(0xEE5F57), ON_PLAYHEAD = rgb(0x220705), WHITE = rgb(0xFFFFFF);
    public static final int X_AXIS = rgb(0xEE5F57), Y_AXIS = rgb(0x7CC98B), Z_AXIS = rgb(0x6AA9FF);
    public static final int CAMERA = rgb(0x6AA9FF);

    // ---- icônes : à ajouter aussi dans tabler_icons.ttf, qui ne contient que celles-ci --------

    public static final String MOVE = "\uF22F", ROTATE = "\uEB16", CAMERA_ICON = "\uED22", ENTITY_ICON = "\uEFF9",
            PLAYER_ICON = "\uEB4D", TEXT_ICON = "\uEBC5", SOUND_ICON = "\uEB51", OTHER_ICON = "\uEA45",
            SAVE = "\uEB62", DOWN = "\uEA5F", RIGHT = "\uEA61", LEFT = "\uEA60", PLUS = "\uEB0B", TRASH = "\uEB41",
            PLAY = "\uED46", PAUSE = "\uED45", START = "\uED48", LOOP = "\uEB72", FRUSTUM = "\uEEC5", PIN = "\uEAE8";

    private static final short[] LATIN = {0x20, 0x17F, 0x2010, 0x2026, 0};
    private static final short[] ICONS = {(short) 0xEA00, (short) 0xF2FF, 0};

    private static float scale = 1f;
    private static ImFont medium;
    private static ImGuiWindowClass panelClass;

    private Ui() {}

    // ---- thème -----------------------------------------------------------------------------

    /** Échelle de l'interface selon la hauteur de la fenêtre, par pas de 0,25 (1 en 1080p). */
    static float scaleFor(int windowHeight) {
        return Math.clamp(Math.round(windowHeight / 1080f * 4) / 4f, 1f, 3f);
    }

    static float scale() { return scale; }

    /** Taille en pixels, adaptée à l'échelle de l'interface. */
    public static float px(float size) { return Math.round(size * scale); }

    /** Vide et recharge les polices, puis règle le style. À appeler hors d'une frame ImGui. */
    static void load(float newScale) {
        scale = newScale;
        var fonts = ImGui.getIO().getFonts();
        fonts.clear();
        try {
            byte[] icons = read("tabler_icons.ttf");
            addFont(read("ibm_plex_sans_regular.ttf"), icons);
            medium = addFont(read("ibm_plex_sans_medium.ttf"), icons);
        } catch (IOException e) {
            CutsceneLib.getLogger().error("Cannot load the editor fonts", e);
            fonts.clear();
            medium = fonts.addFontDefault();
        }
        fonts.build();
        style();
    }

    private static byte[] read(String file) throws IOException {
        var id = ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "editor/" + file);
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(id)) {
            return in.readAllBytes();
        }
    }

    private static ImFont addFont(byte[] text, byte[] icons) {
        var fonts = ImGui.getIO().getFonts();
        ImFontConfig config = new ImFontConfig();
        // Sans ça, ImGui garde un pointeur vers le tableau Java et essaie de le libérer lui-même : crash
        config.setFontDataOwnedByAtlas(false);
        ImFont font = fonts.addFontFromMemoryTTF(text, px(15), config, LATIN);
        config.setMergeMode(true);
        config.setGlyphOffset(0, px(3));
        fonts.addFontFromMemoryTTF(icons, px(18), config, ICONS);
        config.destroy();
        return font;
    }

    private static void style() {
        ImGuiStyle st = ImGui.getStyle();
        ImGui.styleColorsDark(st);

        st.setWindowPadding(px(12), px(12));
        st.setFramePadding(px(8), px(6));
        st.setItemSpacing(px(6), px(6));
        st.setItemInnerSpacing(px(6), px(4));
        st.setIndentSpacing(px(16));
        st.setScrollbarSize(px(11));
        st.setGrabMinSize(px(10));
        st.setDockingSeparatorSize(px(2));

        st.setWindowRounding(px(6));
        st.setPopupRounding(px(6));
        st.setChildRounding(px(4));
        st.setFrameRounding(px(5));
        st.setGrabRounding(px(4));
        st.setTabRounding(px(4));
        st.setScrollbarRounding(px(6));
        st.setWindowBorderSize(0);
        st.setPopupBorderSize(1);
        st.setFrameBorderSize(0);

        color(st, TEXT, ImGuiCol.Text);
        color(st, DIM, ImGuiCol.TextDisabled);
        color(st, PANEL, ImGuiCol.WindowBg, ImGuiCol.PopupBg, ImGuiCol.MenuBarBg, ImGuiCol.TitleBg, ImGuiCol.TitleBgCollapsed,
                ImGuiCol.Tab, ImGuiCol.TabUnfocused);
        color(st, RAISED, ImGuiCol.FrameBg, ImGuiCol.Button, ImGuiCol.TitleBgActive,
                ImGuiCol.TabActive, ImGuiCol.TabUnfocusedActive);
        color(st, HOVER, ImGuiCol.FrameBgHovered, ImGuiCol.FrameBgActive, ImGuiCol.ButtonHovered, ImGuiCol.ButtonActive,
                ImGuiCol.Header, ImGuiCol.TabHovered, ImGuiCol.ScrollbarGrab);
        color(st, rgb(0x3D424B), ImGuiCol.HeaderHovered, ImGuiCol.HeaderActive, ImGuiCol.Border,
                ImGuiCol.ScrollbarGrabHovered, ImGuiCol.ScrollbarGrabActive);
        color(st, 0, ImGuiCol.ChildBg, ImGuiCol.ScrollbarBg, ImGuiCol.BorderShadow);
        color(st, LINE, ImGuiCol.Separator, ImGuiCol.DockingEmptyBg);
        color(st, ACCENT, ImGuiCol.CheckMark, ImGuiCol.SliderGrab, ImGuiCol.SliderGrabActive, ImGuiCol.NavHighlight,
                ImGuiCol.SeparatorHovered, ImGuiCol.SeparatorActive, ImGuiCol.DragDropTarget);
        color(st, alpha(ACCENT, 0x60), ImGuiCol.TextSelectedBg, ImGuiCol.DockingPreview);
        color(st, alpha(LINE, 0xA0), ImGuiCol.ModalWindowDimBg);
    }

    private static void color(ImGuiStyle st, int color, int... slots) {
        for (int slot : slots) st.setColor(slot, color);
    }

    // ---- disposition -----------------------------------------------------------------------

    /** À appeler juste avant ImGui.begin : panneau ancré sans barre d'onglet. */
    public static void nextPanel() {
        if (panelClass == null) {
            panelClass = new ImGuiWindowClass();
            panelClass.setDockNodeFlagsOverrideSet(ImGuiDockNodeFlags.NoTabBar);
        }
        ImGui.setNextWindowClass(panelClass);
    }

    /** Disposition de départ, seulement si le fichier de config n'en contient aucune. */
    static void defaultLayout(int dockSpace) {
        var node = imgui.internal.ImGui.dockBuilderGetNode(dockSpace);
        if (node == null || !node.isLeafNode() || !node.isEmpty()) return;

        var vp = ImGui.getMainViewport();
        ImInt side = new ImInt(), left = new ImInt(), bottom = new ImInt(), top = new ImInt();
        imgui.internal.ImGui.dockBuilderSplitNode(dockSpace, ImGuiDir.Right,
                Math.clamp(px(345) / vp.getWorkSizeX(), 0.15f, 0.4f), side, left);
        imgui.internal.ImGui.dockBuilderSplitNode(left.get(), ImGuiDir.Down,
                Math.clamp(px(320) / vp.getWorkSizeY(), 0.25f, 0.5f), bottom, top);
        imgui.internal.ImGui.dockBuilderDockWindow("Inspector", side.get());
        imgui.internal.ImGui.dockBuilderDockWindow("Timeline", bottom.get());
        imgui.internal.ImGui.dockBuilderDockWindow("Viewport", top.get());
        imgui.internal.ImGui.dockBuilderFinish(dockSpace);
    }

    // ---- widgets ---------------------------------------------------------------------------

    /** Bouton sans fond, qui prend la couleur d'accent quand il est actif. */
    public static boolean toggle(String label, boolean on) { return toggle(label, on, 0); }

    private static boolean toggle(String label, boolean on, float width) {
        ImGui.pushStyleColor(ImGuiCol.Button, on ? ACCENT : 0);
        ImGui.pushStyleColor(ImGuiCol.ButtonHovered, on ? ACCENT_HOVER : HOVER);
        ImGui.pushStyleColor(ImGuiCol.ButtonActive, on ? ACCENT_HOVER : HOVER);
        ImGui.pushStyleColor(ImGuiCol.Text, on ? ON_ACCENT : TEXT);
        boolean clicked = ImGui.button(label, width, 0);
        ImGui.popStyleColor(4);
        return clicked;
    }

    public static boolean ghost(String label) { return toggle(label, false); }

    /** Bouton principal d'une fenêtre. */
    public static boolean primary(String label) { return toggle(label, true); }

    public static boolean primary(String label, float width) { return toggle(label, true, width); }

    /** Largeur d'un bouton, pour aligner un groupe avant de le dessiner. */
    public static float buttonWidth(String label) {
        return ImGui.calcTextSizeX(label, true) + ImGui.getStyle().getFramePaddingX() * 2;
    }

    public static String iconLabel(String icon, String label) { return icon + " " + label; }

    public static void tooltip(String text) {
        if (ImGui.isItemHovered()) ImGui.setTooltip(text);
    }

    public static void heading(String title, String detail) {
        ImGui.dummy(0, px(6));
        ImGui.pushFont(medium);
        ImGui.text(title);
        ImGui.popFont();
        if (detail == null) return;
        float w = ImGui.calcTextSizeX(detail);
        ImGui.sameLine(ImGui.getWindowContentRegionMaxX() - w);
        ImGui.textDisabled(detail);
    }

    /** Titre cliquable d'une section repliable. */
    public static boolean collapsible(String title, boolean open) {
        ImGui.dummy(0, px(6));
        ImGui.pushFont(medium);
        ImGui.pushStyleVar(ImGuiStyleVar.ButtonTextAlign, 0f, 0.5f);
        ImGui.pushStyleVar(ImGuiStyleVar.FramePadding, 0f, px(6));
        boolean clicked = ghost(iconLabel(open ? DOWN : RIGHT, title));
        ImGui.popStyleVar(2);
        ImGui.popFont();
        return clicked != open;
    }

    /** Champs numériques côte à côte, avec un trait de couleur par axe. */
    public static boolean vector(String id, float[] v, float speed) {
        int[] colors = {X_AXIS, Y_AXIS, Z_AXIS};
        float gap = px(4), w = (ImGui.getContentRegionAvailX() - gap * (v.length - 1)) / v.length;
        boolean changed = false;
        ImGui.pushID(id);
        for (int i = 0; i < v.length; i++) {
            if (i > 0) ImGui.sameLine(0, gap);
            float[] one = {v[i]};
            ImGui.setNextItemWidth(w);
            if (ImGui.dragFloat("##" + i, one, speed, 0, 0, "%.2f")) {
                v[i] = one[0];
                changed = true;
            }
            float x = ImGui.getItemRectMinX(), y = ImGui.getItemRectMinY();
            ImGui.getWindowDrawList().addRectFilled(x, y + px(4), x + px(3), ImGui.getItemRectMaxY() - px(4), colors[i], px(1));
        }
        ImGui.popID();
        return changed;
    }

    /** Champ de 0 à 1, rempli selon sa valeur. */
    public static boolean unit(String id, float[] v) {
        ImGui.setNextItemWidth(-1);
        boolean changed = ImGui.dragFloat(id, v, 0.005f, 0f, 1f, "%.2f");
        float x = ImGui.getItemRectMinX(), w = ImGui.getItemRectSizeX() * Math.clamp(v[0], 0f, 1f);
        if (w >= 1) ImGui.getWindowDrawList().addRectFilled(x, ImGui.getItemRectMinY(), x + w, ImGui.getItemRectMaxY(), alpha(WHITE, 0x1C), px(5));
        return changed;
    }

    /** Losange qui montre si la piste a une keyframe à la frame actuelle. */
    public static boolean keyButton(String id, boolean on) {
        float h = ImGui.getFrameHeight(), x = ImGui.getCursorScreenPosX(), y = ImGui.getCursorScreenPosY();
        boolean clicked = ImGui.invisibleButton(id, px(20), h);
        float cx = x + px(10), cy = y + h / 2, r = px(6);
        ImDrawList dl = ImGui.getWindowDrawList();
        if (on) diamond(dl, cx, cy, r, ACCENT);
        else dl.addQuad(cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy, ImGui.isItemHovered() ? ACCENT : DIM, px(1.5f));
        return clicked;
    }

    public static void diamond(ImDrawList dl, float cx, float cy, float r, int col) {
        dl.addQuadFilled(cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy, col);
    }

    // ---- types d'éléments ------------------------------------------------------------------

    public static int typeColor(CutsceneEntityType<?> type) {
        return switch (type.id().getPath()) {
            case "camera" -> CAMERA;
            case "mob", "entity" -> rgb(0x7CC98B);
            case "player" -> rgb(0x54C6BF);
            case "text" -> rgb(0xB9A0F6);
            case "sound" -> rgb(0xF2906F);
            default -> DIM;
        };
    }

    public static String typeIcon(CutsceneEntityType<?> type) {
        return switch (type.id().getPath()) {
            case "camera" -> CAMERA_ICON;
            case "mob", "entity" -> ENTITY_ICON;
            case "player" -> PLAYER_ICON;
            case "text" -> TEXT_ICON;
            case "sound" -> SOUND_ICON;
            default -> OTHER_ICON;
        };
    }

    public static String nameOf(CutsceneElement e) {
        return e.getName().isBlank() ? e.type().id().getPath() : e.getName();
    }

    // ---- couleurs --------------------------------------------------------------------------

    public static int rgb(int hex) {
        return 0xFF000000 | (hex & 0xFF) << 16 | (hex & 0xFF00) | (hex >> 16 & 0xFF);
    }

    public static int alpha(int color, int alpha) { return color & 0xFFFFFF | alpha << 24; }
}
