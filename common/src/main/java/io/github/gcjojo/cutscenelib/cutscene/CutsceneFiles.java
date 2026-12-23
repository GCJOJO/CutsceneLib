package io.github.gcjojo.cutscenelib.cutscene;

import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Claude Slop
public class CutsceneFiles {
    private static final String DIR = "cutscenes";

    private CutsceneFiles() { }

    public static Path defaultRoot() {
        return Platform.getConfigFolder().resolve("cutscenelib").resolve("data");
    }

    public static Path path(Path root, ResourceLocation id) {
        return root.resolve(id.getNamespace()).resolve(DIR).resolve(id.getPath() + ".json");
    }

    public static List<ResourceLocation> list(Path root) throws IOException {
        List<ResourceLocation> out = new ArrayList<>();
        if (!Files.isDirectory(root)) return out;

        List<Path> namespaces;
        try (var s = Files.list(root)) { namespaces = s.filter(Files::isDirectory).toList(); }

        for (Path ns : namespaces) {
            Path dir = ns.resolve(DIR);
            if (!Files.isDirectory(dir)) continue;
            try (var files = Files.walk(dir)) {
                for (Path p : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                    String rel = dir.relativize(p).toString().replace('\\', '/');
                    rel = rel.substring(0, rel.length() - ".json".length());
                    ResourceLocation id = ResourceLocation.tryBuild(ns.getFileName().toString(), rel);
                    if (id != null) out.add(id); // ignore les noms de fichiers invalides pour un ResourceLocation
                }
            }
        }
        out.sort(Comparator.comparing(ResourceLocation::toString));
        return out;
    }

    public static Cutscene read(Path root, ResourceLocation id) throws IOException {
        return readFile(path(root, id), id);
    }

    public static Cutscene readFile(Path file, ResourceLocation id) throws IOException {
        try(var reader = Files.newBufferedReader(file)) {
            return Cutscene.fromJson(JsonParser.parseReader(reader), id);
        }
    }

    public static void write(Path root, ResourceLocation id, Cutscene cutscene) throws IOException {
        Path path = path(root, id);
        write(path, cutscene);
    }

    public static void write(Path path, Cutscene cutscene) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, cutscene.toJsonText());
    }
}
