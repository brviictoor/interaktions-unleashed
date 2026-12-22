package net.perfectdreams.interaktions.commands

import net.dv8tion.jda.api.entities.User

public abstract class UserCommandExecutor {
    public abstract suspend fun execute(context: ApplicationCommandContext, user: User)
}
