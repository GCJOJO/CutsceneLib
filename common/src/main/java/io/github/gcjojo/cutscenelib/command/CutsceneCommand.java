package io.github.gcjojo.cutscenelib.command;

import io.github.gcjojo.cutscenelib.cutscene.CutsceneManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.incendo.cloud.annotation.specifier.Greedy;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.suggestion.Suggestions;
import org.incendo.cloud.component.CommandComponent;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.context.CommandInput;

import java.util.List;

public class CutsceneCommand {
    @Suggestions("cutscenes")
    public List<String> suggestCutscenes(CommandContext<CommandSourceStack> context, CommandInput input) {
        CommandSourceStack source = context.sender();
        if(!source.isPlayer()) return List.of();

        List<ResourceLocation> ids = CutsceneManager.getAvailableCutscenesForPlayer(source.getPlayer().getUUID());
        return ids.stream().map(ResourceLocation::toString).toList();
    }

    @Command("cutscene play <cutsceneId>")
    public void playCutscene(CommandSourceStack sourceStack, @Argument(value = "cutsceneId", suggestions = "cutscenes") ResourceLocation cutsceneId) {
        if(!sourceStack.isPlayer())
            return;

        ServerPlayer player = sourceStack.getPlayer();
        CutsceneManager.sendCutsceneToPlayer(player, cutsceneId);
    }
}
