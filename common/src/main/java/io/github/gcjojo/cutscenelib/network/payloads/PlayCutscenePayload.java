package io.github.gcjojo.cutscenelib.network.payloads;

import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.liblib.network.LibLibNetwork;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public record PlayCutscenePayload(ResourceLocation cutsceneId, Vec3 anchorPos, Vector3f anchorRot) implements CustomPacketPayload {
    public static final Type<PlayCutscenePayload> TYPE = new Type<>(ResourceLocation.tryBuild(CutsceneLib.MOD_ID, "start_cutscene"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayCutscenePayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, PlayCutscenePayload::cutsceneId,
            LibLibNetwork.VEC3_STREAM_CODEC, PlayCutscenePayload::anchorPos,
            ByteBufCodecs.VECTOR3F, PlayCutscenePayload::anchorRot,
            PlayCutscenePayload::new
        );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
