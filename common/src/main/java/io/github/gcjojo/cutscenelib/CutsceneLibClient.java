package io.github.gcjojo.cutscenelib;

import dev.architectury.event.events.client.ClientLifecycleEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.registry.ReloadListenerRegistry;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import io.github.gcjojo.cutscenelib.client.editor.CutsceneEditor;
import io.github.gcjojo.cutscenelib.client.editor.CutsceneEditorScreen;
import io.github.gcjojo.cutscenelib.client.editor.ImGuiLayer;
import io.github.gcjojo.cutscenelib.cutscene.Cutscene;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneLoader;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.cutscenelib.network.CutsceneNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import org.lwjgl.glfw.GLFW;

public class CutsceneLibClient {
    public static final KeyMapping OPEN_EDITOR = new KeyMapping(
            String.format("key.%s.open_editor", CutsceneLib.MOD_ID),
            GLFW.GLFW_KEY_F7,
            String.format("key.categories.%s", CutsceneLib.MOD_ID)
    );

    public static void initClient() {
        CutsceneNetwork.registerClientListeners();

        KeyMappingRegistry.register(OPEN_EDITOR);

        ClientTickEvent.CLIENT_POST.register(minecraft -> {
            while(OPEN_EDITOR.consumeClick()) {
                if(minecraft.screen instanceof CutsceneEditorScreen) {
                    minecraft.screen.onClose();
                    return;
                }

                if(CutsceneManager.currentCutscene == null)
                    CutsceneManager.currentCutscene = new Cutscene(null);

                Cutscene working = CutsceneManager.currentCutscene;
                CutsceneManager.setEditor(true);
                minecraft.setScreen(new CutsceneEditorScreen(new CutsceneEditor(working.getId(), working)));
            }
        });

        ClientLifecycleEvent.CLIENT_STOPPING.register((client) -> {
            ImGuiLayer.shutdown();
        });

        if(Minecraft.getInstance() != null) {
            ReloadListenerRegistry.register(
                    PackType.CLIENT_RESOURCES,
                    new CutsceneLoader(),
                    ResourceLocation.fromNamespaceAndPath(CutsceneLib.MOD_ID, "cutscenes"));
        }

    }
}
