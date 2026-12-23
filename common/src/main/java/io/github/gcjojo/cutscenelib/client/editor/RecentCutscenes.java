package io.github.gcjojo.cutscenelib.client.editor;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// Claude Slop
/** Derniers fichiers ouverts ou enregistrés dans l'éditeur, du plus récent au plus ancien. */
public final class RecentCutscenes {
    private static final int MAX = 8;

    public record Entry(ResourceLocation id, Path file) {}

    private RecentCutscenes() {}

    private static Path storage() {
        return Platform.getConfigFolder().resolve("cutscenelib").resolve("recent_cutscenes.json");
    }

    public static List<Entry> list() {
        List<Entry> out = new ArrayList<>();
        if (!Files.exists(storage())) return out;
        try {
            for (JsonElement e : JsonParser.parseString(Files.readString(storage())).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                out.add(new Entry(ResourceLocation.parse(o.get("id").getAsString()), Path.of(o.get("file").getAsString())));
            }
        } catch (IOException | RuntimeException e) { // RuntimeException : JSON, id ou chemin invalide
            CutsceneLib.getLogger().warn("Cannot read the recent cutscenes", e);
        }
        return out;
    }

    /** Met ce fichier en tête de liste. */
    public static void add(ResourceLocation id, Path file) {
        Path path = file.toAbsolutePath().normalize();
        List<Entry> entries = list();
        entries.removeIf(e -> e.file().equals(path));
        entries.addFirst(new Entry(id, path));
        write(entries.subList(0, Math.min(entries.size(), MAX)));
    }

    public static void remove(Path file) {
        List<Entry> entries = list();
        if (entries.removeIf(e -> e.file().equals(file))) write(entries);
    }

    private static void write(List<Entry> entries) {
        JsonArray json = new JsonArray();
        for (Entry e : entries) {
            JsonObject o = new JsonObject();
            o.addProperty("id", e.id().toString());
            o.addProperty("file", e.file().toString());
            json.add(o);
        }
        try {
            Files.createDirectories(storage().getParent());
            Files.writeString(storage(), json.toString());
        } catch (IOException e) {
            CutsceneLib.getLogger().warn("Cannot save the recent cutscenes", e);
        }
    }
}
