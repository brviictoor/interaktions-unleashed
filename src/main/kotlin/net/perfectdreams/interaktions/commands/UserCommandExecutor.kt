package net.perfectdreams.interaktions.commands

import net.dv8tion.jda.api.entities.User

abstract class UserCommandExecutor {
    abstract suspend fun execute(context: ApplicationCommandContext, user: User)
}
