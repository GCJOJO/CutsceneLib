package io.github.gcjojo.neoforge;

import io.github.gcjojo.cutscenelib.CutsceneLibClient;
import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import io.github.gcjojo.liblib.LibLib;
import io.github.gcjojo.liblib.neoforge.LibLibNeoForge;
import net.minecraft.commands.CommandSourceStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

import io.github.gcjojo.cutscenelib.CutsceneLib;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.incendo.cloud.SenderMapper;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.neoforge.NeoForgeServerCommandManager;

@Mod(CutsceneLib.MOD_ID)
public final class CutsceneLibNeoForge {
    public CutsceneLibNeoForge() {
        // Run our common setup.
        CutsceneLib.init();

        NeoForgeServerCommandManager<CommandSourceStack> commandManager =
                new NeoForgeServerCommandManager<>(ExecutionCoordinator.simpleCoordinator(), SenderMapper.identity());

        CutsceneLib.registerCommands(commandManager);
    }

    @Mod(value = CutsceneLib.MOD_ID, dist = Dist.CLIENT)
    public static class CutsceneLibClientNeoForge {
        public CutsceneLibClientNeoForge() {
            CutsceneLibClient.initClient();
            NeoForge.EVENT_BUS.register(new ClientEventHandler());
        }

        public static class ClientEventHandler {
            @SubscribeEvent
            public void onRenderFrame(RenderFrameEvent.Pre event) {
                CutsceneManager.update(event.getPartialTick().getGameTimeDeltaTicks());
            }
        }
    }
}
