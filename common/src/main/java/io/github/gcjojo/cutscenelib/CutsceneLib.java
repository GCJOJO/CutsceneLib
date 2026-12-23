package io.github.gcjojo.cutscenelib;

import com.mojang.logging.LogUtils;
import io.github.gcjojo.cutscenelib.api.CutsceneLibAPIImpl;
import io.github.gcjojo.cutscenelib.command.CutsceneCommand;
import io.github.gcjojo.cutscenelib.cutscene.entities.*;
import io.github.gcjojo.cutscenelib.network.CutsceneNetwork;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityTypes;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;
import io.github.gcjojo.liblib.LibLib;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.annotations.AnnotationParser;
import org.slf4j.Logger;

public final class CutsceneLib {
    public static final String MOD_ID = "cutscenelib";

    private static final Logger LOGGER = LogUtils.getLogger();

    public static Logger getLogger() {
        return LOGGER;
    }

    // Stolen from NeoForge
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        CutsceneNetwork.registerPackets();

        CutsceneEntityTypes.register(CutsceneCamera.TYPE);
        CutsceneEntityTypes.register(CutsceneEntity.TYPE);
        CutsceneEntityTypes.register(CutscenePlayer.TYPE);
        CutsceneEntityTypes.register(CutsceneText.TYPE);
        CutsceneEntityTypes.register(CutsceneSound.TYPE);
        TrackTypes.register(TrackTypes.NUMBER);
        TrackTypes.register(TrackTypes.TEXT);
        TrackTypes.register(TrackTypes.POSITION);
        TrackTypes.register(TrackTypes.ROTATION);
        TrackTypes.register(TrackTypes.HEAD_ROTATION);
        TrackTypes.register(TrackTypes.FOV);
        TrackTypes.register(TrackTypes.SCREEN_POSITION);
        TrackTypes.register(TrackTypes.VISIBLE);
        TrackTypes.register(TrackTypes.ACTIVE);
        TrackTypes.register(TrackTypes.MOB_ID);
        TrackTypes.register(TrackTypes.NBT);
        TrackTypes.register(TrackTypes.SOUND_ID);

        LibLib.setCutsceneLibAPI(new CutsceneLibAPIImpl());
    }

    public static void registerCommands(CommandManager<CommandSourceStack> commandManager) {
        AnnotationParser<CommandSourceStack> annotationParser = new AnnotationParser<>(commandManager, CommandSourceStack.class);
        annotationParser.parse(new CutsceneCommand());
    }
}
