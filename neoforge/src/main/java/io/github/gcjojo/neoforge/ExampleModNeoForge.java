package io.github.gcjojo.neoforge;

import net.neoforged.fml.common.Mod;

import io.github.gcjojo.ExampleMod;

@Mod(ExampleMod.MOD_ID)
public final class ExampleModNeoForge {
    public ExampleModNeoForge() {
        // Run our common setup.
        ExampleMod.init();
    }
}
