package io.github.gcjojo.cutscenelib.client;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class CutsceneClientWorld {
    private CutsceneClientWorld() {}

    @Nullable
    public static Level getLevel() {
        return Minecraft.getInstance().level;
    }

    @Nullable
    public static GameProfile getLocalPlayerProfile() {
        return Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getGameProfile() : null;
    }

    public static void addEntity(Entity entity) {
        if(Minecraft.getInstance().level != null)
            Minecraft.getInstance().level.addEntity(entity);
    }
}
