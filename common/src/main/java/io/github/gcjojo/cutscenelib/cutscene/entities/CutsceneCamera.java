package io.github.gcjojo.cutscenelib.cutscene.entities;

import com.mojang.serialization.MapCodec;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.cutscenelib.serialization.TrackType;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;
import io.github.gcjojo.liblib.client.ClientCameraManager;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityTypes;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class CutsceneCamera extends CutsceneEntity {
    @Getter
    @Setter
    public Vec3 position;
    @Getter
    @Setter
    public Vector3f rotation;
    @Getter
    @Setter
    public double fov;

    public CutsceneCamera() {
        bind("pos", TrackTypes.POSITION, this::getPosition, this::setPosition);
        bind("rot", TrackTypes.ROTATION, this::getRotation, this::setRotation);
        bind("fov", TrackTypes.FOV, this::getFov, this::setFov);
    }

    public static final MapCodec<CutsceneCamera> CODEC = tracksOnlyCodec(CutsceneCamera::new);

    public static final CutsceneEntityType<CutsceneCamera> TYPE =
            new CutsceneEntityType<>(ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "camera"), CODEC);

    public void updateCamera(){
        Cutscene.AnchorPoint anchor = CutsceneManager.currentCutscene.getAnchor();

        ClientCameraManager.setPosition(anchor.toWorld(position));
        ClientCameraManager.setRotation(anchor.toWorld(rotation));
        ClientCameraManager.setFov(fov);
    }

    @Override
    public void activate() {
        ClientCameraManager.setActive(true);
    }

    @Override
    public void deactivate() {
        ClientCameraManager.setActive(false);
    }

    @Override
    protected void onApplied() {
        updateCamera();
    }

    @Override
    public CutsceneEntityType<?> type() { return TYPE; }
}
