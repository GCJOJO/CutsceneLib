package io.github.gcjojo.cutscenelib.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.ResourceLoadStateTracker;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class CutsceneSoundPlayer {
    private Instance current = null;

    public void play(String soundId, float volume, float pitch, @Nullable Vec3 position) {
        stop();
        ResourceLocation id = soundId.isBlank() ? null : ResourceLocation.tryParse(soundId);

        current = new Instance(SoundEvent.createVariableRangeEvent(id), position == null);
        current.set(volume, pitch, position);
        Minecraft.getInstance().getSoundManager().play(current);
    }

    public void update(float volume, float pitch, @Nullable Vec3 position) {
        if(current != null) current.set(volume, pitch, position);
    }

    public void stop() {
        if(current == null) return;
        Minecraft.getInstance().getSoundManager().stop(current);
        current = null;
    }


    private static class Instance extends AbstractTickableSoundInstance {
        Instance(SoundEvent sound, boolean global) {
            super(sound, SoundSource.MASTER, SoundInstance.createUnseededRandom());
            relative = global;
            attenuation = global ? Attenuation.NONE : Attenuation.LINEAR;
        }

        void set(float newVolume, float newPitch, @Nullable Vec3 position) {
            volume = Math.max(0f, newVolume);
            pitch = newPitch;
            if(position == null) return;
            x = position.x();
            y = position.y();
            z = position.z();
        }

        @Override
        public boolean canStartSilent() { return true; }

        @Override
        public void tick() { }
    }
}
