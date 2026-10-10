package io.github.gcjojo.cutscenelib.network.payloads;

import io.github.gcjojo.cutscenelib.CutsceneLib;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record StartCutscenePayload() implements CustomPacketPayload {
    public static final Type<StartCutscenePayload> TYPE = new Type<>(ResourceLocation.tryBuild(CutsceneLib.MOD_ID, "start_cutscene"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StartCutscenePayload> STREAM_CODEC = StreamCodec.unit(new StartCutscenePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
