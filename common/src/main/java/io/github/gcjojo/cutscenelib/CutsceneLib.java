package io.github.gcjojo.cutscenelib;

import com.mojang.logging.LogUtils;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.client.ClientLifecycleEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.registry.ReloadListenerRegistry;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import io.github.gcjojo.cutscenelib.api.CutsceneLibAPIImpl;
import io.github.gcjojo.cutscenelib.client.editor.CutsceneEditor;
import io.github.gcjojo.cutscenelib.client.editor.CutsceneEditorScreen;
import io.github.gcjojo.cutscenelib.client.editor.ImGuiLayer;
import io.github.gcjojo.cutscenelib.command.CutsceneCommand;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneLoader;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneCamera;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutsceneMob;
import io.github.gcjojo.cutscenelib.cutscene.entities.CutscenePlayer;
import io.github.gcjojo.cutscenelib.network.CutsceneNetwork;
import io.github.gcjojo.cutscenelib.network.payloads.PlayCutscenePayload;
import io.github.gcjojo.cutscenelib.serialization.CutsceneEntityTypes;
import io.github.gcjojo.cutscenelib.serialization.TrackType;
import io.github.gcjojo.cutscenelib.serialization.TrackTypes;
import io.github.gcjojo.liblib.LibLib;
import net.minecraft.client.KeyMapping;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.annotations.AnnotationParser;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

public final class CutsceneLib {
    public static final String MOD_ID = "cutscenelib";

    private static final Logger LOGGER = LogUtils.getLogger();

    public static Logger getLogger() {
        return LOGGER;
    }

    public static void init() {
        CutsceneNetwork.registerPackets();

        CutsceneEntityTypes.register(CutsceneCamera.TYPE);
        CutsceneEntityTypes.register(CutsceneMob.TYPE);
        CutsceneEntityTypes.register(CutscenePlayer.TYPE);
        TrackTypes.register(TrackTypes.POSITION);
        TrackTypes.register(TrackTypes.ROTATION);
        TrackTypes.register(TrackTypes.HEAD_ROTATION);
        TrackTypes.register(TrackTypes.FOV);
        TrackTypes.register(TrackTypes.VISIBLE);
        TrackTypes.register(TrackTypes.ACTIVE);
        TrackTypes.register(TrackTypes.MOB_ID);
        TrackTypes.register(TrackTypes.NBT);

        LibLib.setCutsceneLibAPI(new CutsceneLibAPIImpl());
    }

    public static void registerCommands(CommandManager<CommandSourceStack> commandManager) {
        AnnotationParser<CommandSourceStack> annotationParser = new AnnotationParser<>(commandManager, CommandSourceStack.class);
        annotationParser.parse(new CutsceneCommand());
    }
}
