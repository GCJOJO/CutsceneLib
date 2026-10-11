package io.github.gcjojo.cutscenelib.network.payloads;

import io.github.gcjojo.cutscenelib.CutsceneLib;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record PlayerCutsceneIdsPayload(List<ResourceLocation> cutsceneIds) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PlayerCutsceneIdsPayload> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.tryBuild(CutsceneLib.MOD_ID, "cutscene_ids"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerCutsceneIdsPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), PlayerCutsceneIdsPayload::cutsceneIds,
            PlayerCutsceneIdsPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
