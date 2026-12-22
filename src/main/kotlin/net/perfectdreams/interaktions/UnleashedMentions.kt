package net.perfectdreams.interaktions

import net.dv8tion.jda.api.entities.User
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel
import net.dv8tion.jda.api.entities.emoji.CustomEmoji
import net.dv8tion.jda.api.entities.Role

/**
 * Mentions related to a context
 */
public class UnleashedMentions(
    users: List<User>,
    channels: List<GuildChannel>,
    customEmojis: List<CustomEmoji>,
    roles: List<Role>
) {
    public val users: List<User>
        get() = mutableUsers
    public val channels: List<GuildChannel>
        get() = mutableChannels
    public val customEmojis: List<CustomEmoji>
        get() = mutableCustomEmojis
    public val roles: List<Role>
        get() = mutableRoles

    private val mutableUsers = users.toMutableList()
    private val mutableChannels = channels.toMutableList()
    private val mutableCustomEmojis = customEmojis.toMutableList()
    private val mutableRoles = roles.toMutableList()

    /**
     * Injects a new user into the [users]' mentions list
     *
     * Used in [net.perfectdreams.interaktions.commands.LegacyMessageCommandExecutor.convertToInteractionsArguments] methods, to inject mentions into the mentions list if needed
     */
    public fun injectUser(user: User) {
        mutableUsers.add(user)
    }
}
