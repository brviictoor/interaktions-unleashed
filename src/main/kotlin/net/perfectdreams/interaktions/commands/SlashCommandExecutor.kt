package net.perfectdreams.interaktions.commands

import net.perfectdreams.interaktions.commands.options.ApplicationCommandOptions
import net.perfectdreams.interaktions.UnleashedContext

abstract class SlashCommandExecutor {
    open val options: ApplicationCommandOptions = ApplicationCommandOptions.NO_OPTIONS

    abstract suspend fun execute(context: UnleashedContext, args: SlashCommandArguments)
}
