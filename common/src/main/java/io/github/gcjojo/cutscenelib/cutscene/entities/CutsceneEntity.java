package io.github.gcjojo.cutscenelib.cutscene.entities;

import com.mojang.serialization.MapCodec;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.client.CutsceneClientWorld;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.concurrent.atomic.AtomicInteger;

public class CutsceneEntity extends CutsceneElement {
    private static final AtomicInteger CLIENT_ENTITY_ID = new AtomicInteger(-1);

    @Getter
    @Setter
    private String mobTypeStr = "minecraft:pig";

    private ResourceLocation lastMobTypeId = null;

    @Getter
    @Setter
    private Vec3 position = Vec3.ZERO;

    @Getter
    @Setter
    private Vector3f rotation = new Vector3f(0f);

    @Getter
    @Setter
    private float headRotation = 0f;

    @Getter
    @Setter
    private CompoundTag nbt = new CompoundTag();

    @Getter
    @Setter
    private LivingEntity mob = null;

    public static final MapCodec<CutsceneEntity> CODEC = tracksOnlyCodec(CutsceneEntity::new);

    public static final CutsceneEntityType<CutsceneEntity> TYPE =
            new CutsceneEntityType<>(ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "mob"), CODEC, CutsceneEntity::new);

    public CutsceneEntity() {
        bind("pos", TrackTypes.POSITION, this::getPosition, this::setPosition);
        bind("rot", TrackTypes.ROTATION, this::getRotation, this::setRotation);
        bind("head_rot", TrackTypes.HEAD_ROTATION, this::getHeadRotation, this::setHeadRotation);
        bind("mob_id", TrackTypes.MOB_ID, this::getMobTypeStr, this::setMobTypeStr);
        bind("nbt", TrackTypes.NBT, this::getNbt, this::setNbt);

        addTrack("mob_id");
    }

    @Override
    public void activate() {
        onApplied();
    }

    @Override
    public void deactivate() {
        if(mob != null) {
            mob.discard();
            mob = null;
        }
    }

    @Override
    protected void onApplied() {
        summonEntity();

        if(mob == null) return;

        Cutscene.AnchorPoint anchor = CutsceneManager.currentCutscene.getAnchor();

        mob.moveTo(anchor.toWorld(position));
        mob.setXRot(rotation.x);
        mob.setYRot(rotation.y);

        mob.setYHeadRot(headRotation);
        mergeNbt(mob);
    }

    protected void mergeNbt(LivingEntity entity) {
        CompoundTag mergedNbt = new CompoundTag();
        mob.saveWithoutId(mergedNbt);

        mergedNbt.merge(nbt);
        entity.readAdditionalSaveData(mergedNbt);
    }

    protected void summonEntity() {
        ResourceLocation mobTypeId = ResourceLocation.tryParse(mobTypeStr);
        if(mobTypeId == null || (mob != null && mobTypeId.equals(lastMobTypeId))) return;

        Level level = CutsceneClientWorld.getLevel();
        if(level == null) return;

        if(mob != null)
        {
            mob.discard();
            mob = null;
        }

        EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getOptional(mobTypeId).orElse(null);
        if(entityType == null) {
            CutsceneLib.getLogger().warn("Invalid Mob Id Type : {}", mobTypeId);
            return;
        }
        LivingEntity created = (LivingEntity) entityType.create(level);
        if(created == null) return;

        Cutscene.AnchorPoint anchor = CutsceneManager.currentCutscene.getAnchor();

        created.setId(CLIENT_ENTITY_ID.decrementAndGet());
        created.moveTo(anchor.toWorld(position));
        created.setXRot(rotation.x);
        created.setYRot(rotation.y);

        created.setYHeadRot(headRotation);

        CutsceneClientWorld.addEntity(created);
        mob = created;
        lastMobTypeId = mobTypeId;
    }

    @Override
    public CutsceneEntityType<?> type() {
        return TYPE;
    }
}
