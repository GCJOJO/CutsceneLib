package io.github.gcjojo.cutscenelib.cutscene.entities;

import com.mojang.serialization.MapCodec;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;
import io.github.gcjojo.liblib.client.ClientCameraManager;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class CutsceneCamera extends CutsceneElement {
    @Getter
    @Setter
    public Vec3 position = Vec3.ZERO;
    @Getter
    @Setter
    public Vector3f rotation = new Vector3f(0f);
    @Getter
    @Setter
    public double fov = 70f;
    @Getter
    @Setter
    public boolean active = true;

    public CutsceneCamera() {
        bind("pos", TrackTypes.POSITION, this::getPosition, this::setPosition);
        bind("rot", TrackTypes.ROTATION, this::getRotation, this::setRotation);
        bind("fov", TrackTypes.FOV, this::getFov, this::setFov);
        bind("active", TrackTypes.ACTIVE, this::isActive, this::setActive);
    }

    public static final MapCodec<CutsceneCamera> CODEC = tracksOnlyCodec(CutsceneCamera::new);

    public static final CutsceneEntityType<CutsceneCamera> TYPE =
            new CutsceneEntityType<>(ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "camera"), CODEC, CutsceneCamera::new);

    public void updateCamera(){
        Cutscene.AnchorPoint anchor = CutsceneManager.currentCutscene.getAnchor();
        if(!isActive()) return;

        ClientCameraManager.setPosition(anchor.toWorld(position));
        ClientCameraManager.setRotation(anchor.toWorldRot(rotation));
        ClientCameraManager.setFov(fov);
    }

    @Override
    public void activate() {
        ClientCameraManager.setActive(true);
        ClientCameraManager.setFovActive(true);
    }

    @Override
    public void deactivate() {
        if(!CutsceneManager.isEditor()) {
            ClientCameraManager.setActive(false);
            ClientCameraManager.setFovActive(false);
        }
    }

    @Override
    protected void onApplied() {
        updateCamera();
    }

    @Override
    public CutsceneEntityType<?> type() { return TYPE; }
}
