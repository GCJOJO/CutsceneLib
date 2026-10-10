package io.github.gcjojo.fabric;

import io.github.gcjojo.liblib.LibLib;
import net.fabricmc.api.ModInitializer;

import io.github.gcjojo.cutscenelib.CutsceneLib;
import net.minecraft.commands.CommandSourceStack;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.fabric.FabricServerCommandManager;

public final class CutsceneLibFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        // This code runs as soon as Minecraft is in a mod-load-ready state.
        // However, some things (like resources) may still be uninitialized.
        // Proceed with mild caution.

        // Run our common setup.
        CutsceneLib.init();

        FabricServerCommandManager<CommandSourceStack> commandManager =
                FabricServerCommandManager.createNative(ExecutionCoordinator.simpleCoordinator());

        CutsceneLib.registerCommands(commandManager);
    }
}
