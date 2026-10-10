package io.github.gcjojo.cutscenelib.command;

import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import org.incendo.cloud.annotations.Command;

public class CutsceneCommand {
    @Command("cutscene play")
    public void playCutscene(CommandSourceStack sourceStack) {
        if(!sourceStack.isPlayer())
            return;

        ServerPlayer player = sourceStack.getPlayer();
        CutsceneManager.sendCutsceneToPlayer(player);
    }
}
