package io.github.gcjojo.neoforge;

import net.neoforged.fml.common.Mod;

import io.github.gcjojo.CutsceneLib;

@Mod(CutsceneLib.MOD_ID)
public final class CutsceneLibNeoForge {
    public CutsceneLibNeoForge() {
        // Run our common setup.
        CutsceneLib.init();
    }
}
