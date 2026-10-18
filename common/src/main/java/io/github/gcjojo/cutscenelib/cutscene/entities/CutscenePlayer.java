package io.github.gcjojo.cutscenelib.cutscene.entities;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.MapCodec;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;
import io.github.gcjojo.liblib.entity.LibLibEntities;
import io.github.gcjojo.liblib.entity.Mannequin;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class CutscenePlayer extends CutsceneEntity {
    @Getter
    @Setter
    protected Vec3 position = Vec3.ZERO;
    @Getter
    @Setter
    protected Vector3f rotation = new Vector3f(0);

    @Getter
    private Mannequin mannequin;

    public static final MapCodec<CutscenePlayer> CODEC = tracksOnlyCodec(CutscenePlayer::new);

    public static final CutsceneEntityType<CutscenePlayer> TYPE =
            new CutsceneEntityType<>(ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "player"), CODEC, CutscenePlayer::new);

    public CutscenePlayer() {
        bind("pos", TrackTypes.POSITION, this::getPosition, this::setPosition);
        bind("rotation", TrackTypes.ROTATION, this::getRotation, this::setRotation);
    }

    @Override
    public void activate() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        ClientLevel level = Minecraft.getInstance().level;
        if(localPlayer == null || level == null) return;

        GameProfile profile = localPlayer.getGameProfile();


        mannequin = new Mannequin(LibLibEntities.MANNEQUIN.get(), level);
        mannequin.setProfile(profile);

        level.addEntity(mannequin);
    }

    @Override
    public void deactivate() {
        if(mannequin == null) return;

        mannequin.discard();

        mannequin = null;
    }

    @Override
    protected void onApplied() {
        if(mannequin == null) return;

        Cutscene.AnchorPoint anchorPoint = CutsceneManager.currentCutscene.getAnchor();

        mannequin.setPos(anchorPoint.toWorld(position));
        var worldRot = anchorPoint.toWorldRot(rotation);
        mannequin.setXRot(worldRot.x);
        mannequin.setYRot(worldRot.y);

    }

    @Override
    public CutsceneEntityType<?> type() { return TYPE; }
}
