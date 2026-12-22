package net.perfectdreams.interaktions

import dev.minn.jda.ktx.messages.InlineMessage
import net.dv8tion.jda.api.JDA
import net.dv8tion.jda.api.entities.Guild
import net.dv8tion.jda.api.entities.Member
import net.dv8tion.jda.api.entities.User
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel
import net.dv8tion.jda.api.interactions.DiscordLocale
import net.dv8tion.jda.api.interactions.Interaction
import net.dv8tion.jda.api.utils.messages.MessageCreateData
import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.interaktions.exceptions.CommandException

public abstract class UnleashedContext(
    public val interaktions: InteraKTions,
    public val i18nContext: I18nContext,
    public val discordGuildLocale: DiscordLocale?,
    public val discordUserLocale: DiscordLocale,
    public val jda: JDA,
    public val mentions: UnleashedMentions,
    public val user: User,
    public val memberOrNull: Member?,
    public val guildOrNull: Guild?,
    public val channelOrNull: MessageChannel?,
    public val discordInteractionOrNull: Interaction? = null
) {
    public var alwaysEphemeral: Boolean = false

    public val guildId: Long?
        get() = guildOrNull?.idLong

    public val guild: Guild
        get() = guildOrNull ?: error("This interaction was not sent in a guild!")

    public val member: Member
        get() = memberOrNull ?: error("This interaction was not sent in a guild!")

    public val channel: MessageChannel
        get() = channelOrNull ?: error("This interaction was not sent in a message channel!")

    public val discordInteraction: Interaction
        get() = discordInteractionOrNull ?: error("This is not executed by an interaction!")

    public var wasInitiallyDeferredEphemerally: Boolean? = null

    public abstract suspend fun deferChannelMessage(ephemeral: Boolean): UnleashedHook

    public suspend fun reply(ephemeral: Boolean, content: String): InteractionMessage = reply(ephemeral) {
        this.content = content
    }

    public abstract suspend fun reply(ephemeral: Boolean, builder: suspend InlineMessage<MessageCreateData>.() -> Unit = {}): InteractionMessage

    public abstract suspend fun reply(ephemeral: Boolean, builder: MessageCreateData): InteractionMessage

    public suspend fun chunkedReply(ephemeral: Boolean, builder: suspend ChunkedMessageBuilder.() -> Unit = {}) {
        // Chunked replies are replies that are chunked into multiple messages, depending on the length of the content
        val createdMessage = ChunkedMessageBuilder().apply {
            builder()
        }

        val currentContent = StringBuilder()
        val messages = mutableListOf<InlineMessage<MessageCreateData>.() -> Unit>()

        for (line in createdMessage.content.lines()) {
            if (currentContent.length + line.length + 1 > 2000) {
                // Because this is a callback and that is invoked later, we need to do this at this way
                val currentContentAsString = currentContent.toString()
                messages.add {
                    this.content = currentContentAsString
                }
                currentContent.clear()
            }
            currentContent.append(line)
            currentContent.append("\n")
        }

        if (currentContent.isNotEmpty()) {
            val currentContentAsString = currentContent.toString()
            messages.add {
                this.content = currentContentAsString
            }
        }

        // TODO: Append anything else (components, files, etc) to the last message
        for (message in messages) {
            reply(ephemeral, message)
        }
    }

    /**
     * Throws a [CommandException] with a specific message [block], halting command execution
     *
     * @param reply the message that will be sent
     * @see fail
     * @see CommandException
     */
    public fun fail(ephemeral: Boolean, builder: InlineMessage<*>.() -> Unit = {}): Nothing = throw CommandException(ephemeral) {
        builder()
    }
}
