package net.perfectdreams.interaktions.commands

import net.dv8tion.jda.api.entities.Message

public abstract class MessageCommandExecutor {
    public abstract suspend fun execute(context: ApplicationCommandContext, message: Message)
}