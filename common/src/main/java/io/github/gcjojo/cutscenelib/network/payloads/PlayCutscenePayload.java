package io.github.gcjojo.cutscenelib.network.payloads;

import io.github.gcjojo.cutscenelib.CutsceneLib;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PlayCutscenePayload(ResourceLocation cutsceneId) implements CustomPacketPayload {
    public static final Type<PlayCutscenePayload> TYPE = new Type<>(ResourceLocation.tryBuild(CutsceneLib.MOD_ID, "start_cutscene"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayCutscenePayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, PlayCutscenePayload::cutsceneId,
            PlayCutscenePayload::new
        );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
