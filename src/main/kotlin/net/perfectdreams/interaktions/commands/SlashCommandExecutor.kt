package net.perfectdreams.interaktions.commands

import net.perfectdreams.interaktions.commands.options.ApplicationCommandOptions
import net.perfectdreams.interaktions.UnleashedContext

public abstract class SlashCommandExecutor {
    public open val options: ApplicationCommandOptions = ApplicationCommandOptions.NO_OPTIONS

    public abstract suspend fun execute(context: UnleashedContext, args: SlashCommandArguments)
}
