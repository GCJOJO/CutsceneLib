package io.github.gcjojo.cutscenelib.network.payloads;

import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.liblib.network.LibLibNetwork;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record CutsceneFinishedPayload(ResourceLocation cutsceneId) implements CustomPacketPayload {
    public static final Type<CutsceneFinishedPayload> TYPE = new Type<>(CutsceneLib.id("cutscene_finished"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CutsceneFinishedPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, CutsceneFinishedPayload::cutsceneId,
            CutsceneFinishedPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
