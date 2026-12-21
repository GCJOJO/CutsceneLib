package io.github.gcjojo.cutscenelib.cutscene;

import com.google.gson.*;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneElement;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import io.github.gcjojo.liblib.math.CameraMath;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class Cutscene {
    private static Gson GSON = new GsonBuilder().create();

    // Claude Slop
    public record AnchorPoint(Vec3 anchorPos, Vector3f rotation) {
        public static final AnchorPoint ORIGIN = new AnchorPoint(Vec3.ZERO, new Vector3f());

        public Quaternionf quat() {
            return CameraMath.toQuat(rotation).mul(new Quaternionf().rotationY((float) -Math.PI));
        }

        public Vec3 toWorld(Vec3 local) {
            Vector3f v = quat().transform((float) local.x, (float) local.y, (float) local.z, new Vector3f());
            return new Vec3(anchorPos.x + v.x, anchorPos.y + v.y, anchorPos.z + v.z);
        }

        public Vector3f toWorldRot(Vector3f local) {
            return CameraMath.toRot(quat().mul(CameraMath.toQuat(local)));
        }

        public Vec3 toLocal(Vec3 world) {
            Vector3f v = quat().conjugate().transform(
                    (float) (world.x - anchorPos.x),
                    (float) (world.y - anchorPos.y),
                    (float) (world.z - anchorPos.z),
                    new Vector3f());
            return new Vec3(v.x, v.y, v.z);
        }

        public Vector3f toLocalRot(Quaternionf world) {
            return CameraMath.toRot(quat().conjugate().mul(world));
        }
    }

    @Getter
    @Setter
    private AnchorPoint anchor = AnchorPoint.ORIGIN;
    @Getter
    private final ResourceLocation id;

    private final List<CutsceneElement> elements = new ArrayList<>();
    private float currentFrame = 0;

    public List<CutsceneElement> elements() { return elements; }

    public Cutscene(ResourceLocation newId) {
        id = newId;
    }

    // Claude Slop
    public static Codec<Cutscene> codec(ResourceLocation id) {
        return CutsceneElement.CODEC.listOf()
                .fieldOf("elements")
                .xmap(list -> { var c = new Cutscene(id); c.elements.addAll(list); return c; }, Cutscene::elements)
                .codec();
    }

    public static Cutscene fromJson(JsonElement json, ResourceLocation id) {
        return codec(id).parse(JsonOps.INSTANCE, json).getOrThrow(JsonParseException::new);
    }

    public static Cutscene fromJson(String text, ResourceLocation id) {
        return fromJson(JsonParser.parseString(text), id);
    }

    public JsonElement toJson() {
        return codec(getId()).encodeStart(JsonOps.INSTANCE, this).getPartialOrThrow(JsonParseException::new);
    }

    public String toJsonText() {
        return GSON.toJson(toJson());
    }

    public Cutscene copy() {
        JsonElement json = codec(getId()).encodeStart(JsonOps.INSTANCE, this).getOrThrow(IllegalStateException::new);
        return codec(getId()).parse(JsonOps.INSTANCE, json).getOrThrow(IllegalStateException::new);
    }

    public Cutscene copyAs(ResourceLocation newId) {
        JsonElement json = codec(id).encodeStart(JsonOps.INSTANCE, this).getOrThrow(IllegalStateException::new);
        return codec(newId).parse(JsonOps.INSTANCE, json).getOrThrow(IllegalStateException::new);
    }

    // Fin Claude Slop

    public void updateCutscene(float deltaTime) {
        float previousFrame = currentFrame;
        currentFrame += deltaTime * (CutsceneTime.FPS * 0.05f); // 1 / 20

        elements.forEach(element -> {
            element.apply(currentFrame);
            element.onPlayback(previousFrame, currentFrame);
        });
    }

    public float length() {
        float max = 0;
        for(CutsceneElement e : elements()){
            for(CutsceneTrack<?> track : e.tracks().values()){
                if(!track.keyframes().isEmpty()) max = Math.max(max, track.keyframes().lastKey());
            }
        }
        return max;
    }

    public boolean hasFinished() {
        return currentFrame >= length();
    }

    public void addElement(CutsceneElement newEntity) {
        elements.add(newEntity);
    }

    public void activate() {
        elements.forEach(CutsceneElement::activate);
    }
    public void deactivate() { elements.forEach(CutsceneElement::deactivate); }
}
