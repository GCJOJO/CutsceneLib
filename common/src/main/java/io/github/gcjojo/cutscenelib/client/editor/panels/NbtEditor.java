package io.github.gcjojo.cutscenelib.client.editor.panels;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiInputTextFlags;
import imgui.type.ImString;
import net.minecraft.nbt.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import static io.github.gcjojo.cutscenelib.client.editor.Ui.px;

// Clade Slop
public final class NbtEditor {
    private static final String[] TYPE_NAMES = {"Byte", "Short", "Int", "Long", "Float", "Double", "String", "Compound", "List"};
    private static final int[] TYPE_IDS = {Tag.TAG_BYTE, Tag.TAG_SHORT, Tag.TAG_INT, Tag.TAG_LONG,
            Tag.TAG_FLOAT, Tag.TAG_DOUBLE, Tag.TAG_STRING, Tag.TAG_COMPOUND, Tag.TAG_LIST};

    private final Map<Integer, ImString> buffers = new HashMap<>(); // texte en cours de saisie, par widget
    private final ImString newKey = new ImString(64);
    private final ImString snbt = new ImString(1 << 16);
    private boolean snbtEdited;
    private String snbtError;
    private CompoundTag lastSource;
    private String lastText = "";

    /** @return la nouvelle valeur si elle a changé, sinon null */
    public CompoundTag edit(String label, CompoundTag source) {
        if (buffers.size() > 2048) buffers.clear();

        CompoundTag result = null;
        ImGui.pushID(label);
        if (ImGui.beginTabBar("##nbt_tabs")) {
            if (ImGui.beginTabItem("Tree")) {
                CompoundTag working = source.copy(); // copie profonde : les enfants peuvent être modifiés sur place
                if (drawCompound(working)) result = working;
                ImGui.endTabItem();
            }
            if (ImGui.beginTabItem("SNBT")) {
                CompoundTag parsed = snbtTab(source);
                if (parsed != null) result = parsed;
                ImGui.endTabItem();
            }
            ImGui.endTabBar();
        }
        ImGui.popID();
        return result;
    }

    // ---- arbre -----------------------------------------------------------------------------

    private boolean drawCompound(CompoundTag tag) {
        boolean changed = false;
        String toRemove = null;

        for (String key : new ArrayList<>(tag.getAllKeys())) {
            Tag child = tag.get(key);
            ImGui.pushID(key);

            if (child instanceof CompoundTag c) {
                boolean open = ImGui.treeNode(key + "  {" + c.size() + "}");
                ImGui.sameLine();
                if (ImGui.smallButton("x")) toRemove = key;
                if (open) {
                    changed |= drawCompound(c);
                    ImGui.treePop();
                }
            } else if (child instanceof ListTag l) {
                boolean open = ImGui.treeNode(key + "  [" + l.size() + "]");
                ImGui.sameLine();
                if (ImGui.smallButton("x")) toRemove = key;
                if (open) {
                    changed |= drawList(l);
                    ImGui.treePop();
                }
            } else if (child instanceof CollectionTag<?> array) { // byte[] / int[] / long[]
                ImGui.alignTextToFramePadding();
                ImGui.textDisabled(key + " : array of " + array.size() + " elements");
                ImGui.sameLine();
                if (ImGui.smallButton("x")) toRemove = key;
            } else {
                ImGui.alignTextToFramePadding();
                ImGui.text(key);
                ImGui.sameLine(px(130));
                ImGui.setNextItemWidth(-px(32));
                Tag replacement = editLeaf(child);
                if (replacement != null) {
                    tag.put(key, replacement);
                    changed = true;
                }
                ImGui.sameLine();
                if (ImGui.smallButton("x")) toRemove = key;
            }
            ImGui.popID();
        }

        if (toRemove != null) {
            tag.remove(toRemove);
            changed = true;
        }
        return changed | addEntry(tag);
    }

    private boolean drawList(ListTag list) {
        boolean changed = false;
        int toRemove = -1;

        for (int i = 0; i < list.size(); i++) {
            Tag el = list.get(i);
            ImGui.pushID(i);

            if (el instanceof CompoundTag c) {
                boolean open = ImGui.treeNode("[" + i + "]  {" + c.size() + "}");
                ImGui.sameLine();
                if (ImGui.smallButton("x")) toRemove = i;
                if (open) {
                    changed |= drawCompound(c);
                    ImGui.treePop();
                }
            } else if (el instanceof ListTag l) {
                boolean open = ImGui.treeNode("[" + i + "]  [" + l.size() + "]");
                ImGui.sameLine();
                if (ImGui.smallButton("x")) toRemove = i;
                if (open) {
                    changed |= drawList(l);
                    ImGui.treePop();
                }
            } else if (el instanceof CollectionTag<?> array) {
                ImGui.textDisabled("[" + i + "] array of" + array.size() + " elements");
            } else {
                ImGui.alignTextToFramePadding();
                ImGui.text("[" + i + "]");
                ImGui.sameLine(px(130));
                ImGui.setNextItemWidth(-px(32));
                Tag replacement = editLeaf(el);
                if (replacement != null) {
                    list.set(i, replacement); // même type : accepté par ListTag
                    changed = true;
                }
                ImGui.sameLine();
                if (ImGui.smallButton("x")) toRemove = i;
            }
            ImGui.popID();
        }

        if (toRemove >= 0) {
            list.remove(toRemove);
            changed = true;
        }

        // Ajout : une liste Minecraft ne contient qu'un seul type, qu'on ne choisit donc que si elle est vide.
        if (list.isEmpty()) {
            if (ImGui.smallButton("+ element")) ImGui.openPopup("add_element");
            if (ImGui.beginPopup("add_element")) {
                for (int i = 0; i < TYPE_NAMES.length; i++)
                    if (ImGui.menuItem(TYPE_NAMES[i])) {
                        list.add(defaultOf(TYPE_IDS[i]));
                        changed = true;
                    }
                ImGui.endPopup();
            }
        } else if (ImGui.smallButton("+ element")) {
            list.add(defaultOf(list.getElementType()));
            changed = true;
        }
        return changed;
    }

    private boolean addEntry(CompoundTag tag) {
        boolean changed = false;
        if (ImGui.smallButton("+ field")) ImGui.openPopup("add_entry");
        if (ImGui.beginPopup("add_entry")) {
            ImGui.setNextItemWidth(px(160));
            ImGui.inputText("key", newKey);
            String key = newKey.get().trim();
            boolean valid = !key.isEmpty() && !tag.contains(key);
            if (!key.isEmpty() && !valid) ImGui.textColored(1f, 0.45f, 0.45f, 1f, "Key already exists");

            ImGui.beginDisabled(!valid);
            for (int i = 0; i < TYPE_NAMES.length; i++)
                if (ImGui.menuItem(TYPE_NAMES[i])) {
                    tag.put(key, defaultOf(TYPE_IDS[i]));
                    newKey.set("");
                    changed = true;
                }
            ImGui.endDisabled();
            ImGui.endPopup();
        }
        return changed;
    }

    // ---- valeurs simples -------------------------------------------------------------------

    /** Widget d'une valeur simple. Renvoie le nouveau tag, ou null si rien n'a changé. */
    private Tag editLeaf(Tag t) {
        if (t instanceof ByteTag b) {
            int[] v = {b.getAsInt()}; // les booléens de Minecraft sont des octets 0 / 1
            return ImGui.dragInt("##v", v, 0.2f, -128, 127) ? ByteTag.valueOf((byte) v[0]) : null;
        }
        if (t instanceof ShortTag s) {
            int[] v = {s.getAsInt()};
            return ImGui.dragInt("##v", v, 0.5f, Short.MIN_VALUE, Short.MAX_VALUE) ? ShortTag.valueOf((short) v[0]) : null;
        }
        if (t instanceof IntTag i) {
            int[] v = {i.getAsInt()};
            return ImGui.dragInt("##v", v) ? IntTag.valueOf(v[0]) : null;
        }
        if (t instanceof FloatTag f) {
            float[] v = {f.getAsFloat()};
            return ImGui.dragFloat("##v", v, 0.05f) ? FloatTag.valueOf(v[0]) : null;
        }
        // long et double passent par du texte : un widget flottant ferait perdre de la précision
        if (t instanceof LongTag l)
            return text(Long.toString(l.getAsLong()), ImGuiInputTextFlags.CharsDecimal, s -> LongTag.valueOf(Long.parseLong(s)));
        if (t instanceof DoubleTag d)
            return text(Double.toString(d.getAsDouble()), ImGuiInputTextFlags.CharsScientific, s -> DoubleTag.valueOf(Double.parseDouble(s)));
        if (t instanceof StringTag s)
            return text(s.getAsString(), 0, StringTag::valueOf);
        ImGui.textDisabled("Uneditable Type");
        return null;
    }

    /**
     * Champ texte validé quand on quitte le champ (Entrée ou clic ailleurs).
     * Le texte en cours de saisie vit dans un tampon persistant : recréer la chaîne à chaque frame ferait perdre la frappe.
     */
    private Tag text(String current, int flags, Function<String, Tag> parser) {
        int id = ImGui.getID("##v");
        ImString buf = buffers.computeIfAbsent(id, k -> new ImString(1024));
        ImGui.inputText("##v", buf, flags);

        Tag result = null;
        if (ImGui.isItemDeactivatedAfterEdit()) {
            try {
                result = parser.apply(buf.get().trim());
            } catch (RuntimeException e) {
                // nombre invalide : on ignore, le champ reprend l'ancienne valeur
            }
        }
        if (!ImGui.isItemActive()) buf.set(current);
        return result;
    }

    private static Tag defaultOf(int typeId) {
        return switch (typeId) {
            case Tag.TAG_BYTE -> ByteTag.valueOf((byte) 0);
            case Tag.TAG_SHORT -> ShortTag.valueOf((short) 0);
            case Tag.TAG_INT -> IntTag.valueOf(0);
            case Tag.TAG_LONG -> LongTag.valueOf(0L);
            case Tag.TAG_FLOAT -> FloatTag.valueOf(0f);
            case Tag.TAG_DOUBLE -> DoubleTag.valueOf(0d);
            case Tag.TAG_STRING -> StringTag.valueOf("");
            case Tag.TAG_LIST -> new ListTag();
            default -> new CompoundTag();
        };
    }

    // ---- SNBT ------------------------------------------------------------------------------

    private CompoundTag snbtTab(CompoundTag source) {
        if (source != lastSource) { // la piste renvoie la même instance tant qu'elle n'est pas modifiée
            lastSource = source;
            lastText = source.toString();
        }

        ImVec2 avail = ImGui.getContentRegionAvail();
        if (ImGui.inputTextMultiline("##snbt", snbt, avail.x, px(140))) snbtEdited = true;
        if (!snbtEdited) snbt.set(lastText); // tant que l'utilisateur n'a rien tapé, on suit la valeur réelle

        CompoundTag result = null;
        if (ImGui.button("Save")) {
            try {
                result = TagParser.parseTag(snbt.get());
                snbtError = null;
                snbtEdited = false;
            } catch (CommandSyntaxException e) {
                snbtError = e.getMessage();
            }
        }
        ImGui.sameLine();
        if (ImGui.button("Cancel")) {
            snbtEdited = false;
            snbtError = null;
        }
        if (snbtError != null) ImGui.textColored(1f, 0.45f, 0.45f, 1f, snbtError);
        return result;
    }
}
