package net.perfectdreams.interaktions.commands

import net.dv8tion.jda.api.entities.Message

abstract class MessageCommandExecutor {
    abstract suspend fun execute(context: ApplicationCommandContext, message: Message)
}