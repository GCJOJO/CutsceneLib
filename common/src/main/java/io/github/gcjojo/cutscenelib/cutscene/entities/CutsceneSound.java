package io.github.gcjojo.cutscenelib.cutscene.entities;

import com.mojang.serialization.MapCodec;
import io.github.gcjojo.cutscenelib.CutsceneLib;
import io.github.gcjojo.cutscenelib.client.CutsceneSoundPlayer;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.cutscenelib.cutscene.tracks.CutsceneTrack;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityType;
import io.github.gcjojo.cutscenelib.serialization.TrackType;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;
import lombok.Data;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

@Data
public class CutsceneSound extends CutsceneElement {
    private String soundId = "";
    private float volume = 1f;
    private float pitch = 1f;
    private Vec3 position = Vec3.ZERO;

    private CutsceneSoundPlayer soundPlayer = null;

    public static final MapCodec<CutsceneSound> CODEC = tracksOnlyCodec(CutsceneSound::new);

    public static final CutsceneEntityType<CutsceneSound> TYPE =
            new CutsceneEntityType<>(ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "sound"), CODEC, CutsceneSound::new);

    public CutsceneSound() {
        bind("sound", TrackTypes.SOUND_ID, this::getSoundId, this::setSoundId);
        bind("volume", TrackTypes.NUMBER, this::getVolume, this::setVolume);
        bind("pitch", TrackTypes.NUMBER, this::getPitch, this::setPitch);
        bind("pos", TrackTypes.POSITION, this::getPosition, this::setPosition);

        addTrack("sound");
    }

    @Override
    public void activate() { }

    @Override
    public void deactivate() {
        stopPlayback();
    }

    @Override
    protected void onApplied() {
        if(soundPlayer != null)
            soundPlayer.update(volume, pitch, worldPosition());
    }

    @Override
    public void onPlayback(float from, float to) {
        CutsceneTrack<?> track = tracks.get("sound");
        if(track == null) return;

        Float key = track.keyframes().lowerKey(to);
        if(key == null || key < from) return;

        if(soundPlayer == null) soundPlayer = new CutsceneSoundPlayer();
        soundPlayer.play((String) track.keyframes().get(key).data(), volume, pitch, worldPosition());
    }

    @Override
    public void stopPlayback() {
        if(soundPlayer != null) soundPlayer.stop();
    }

    private Vec3 worldPosition() {
        return tracks.containsKey("pos") ? CutsceneManager.currentCutscene.getAnchor().toWorld(position) : null;
    }

    @Override
    public CutsceneEntityType<?> type() {
        return TYPE;
    }
}
