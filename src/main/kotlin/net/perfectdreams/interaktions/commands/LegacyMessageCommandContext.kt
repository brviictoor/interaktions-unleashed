package net.perfectdreams.interaktions.commands

import dev.minn.jda.ktx.messages.InlineMessage
import dev.minn.jda.ktx.messages.MessageCreate
import net.dv8tion.jda.api.entities.Message
import net.dv8tion.jda.api.interactions.DiscordLocale
import net.dv8tion.jda.api.utils.messages.MessageCreateData
import net.perfectdreams.harmony.logging.HarmonyLoggerFactory
import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.interaktions.InteraKTions
import net.perfectdreams.interaktions.InteractionMessage
import net.perfectdreams.interaktions.UnleashedContext
import net.perfectdreams.interaktions.UnleashedHook
import net.perfectdreams.interaktions.UnleashedMentions
import net.perfectdreams.interaktions.commands.options.UserAndMember
import net.perfectdreams.interaktions.events.MessageEvent
import net.perfectdreams.interaktions.utils.TextUtils.convertMarkdownLinksWithLabelsToPlainLinks
import java.util.EnumSet
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction
import dev.minn.jda.ktx.coroutines.await
import net.dv8tion.jda.api.utils.ImageFormat
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlinx.coroutines.future.await
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel
import net.dv8tion.jda.api.entities.channel.ChannelType
import net.dv8tion.jda.api.Permission
import net.dv8tion.jda.api.exceptions.ErrorResponseException
import net.dv8tion.jda.api.exceptions.PermissionException
import net.dv8tion.jda.api.entities.User
import net.perfectdreams.interaktions.commands.options.ImageReferenceOrAttachment

/**
 * A command context that provides compatibility with legacy message commands.
 *
 * Ephemeral message state is ignored when using it with normal non-interactions commands. Don't use it to show sensitive information!
 */
public class LegacyMessageCommandContext(
    interaktions: InteraKTions,
    i18nContext: I18nContext,
    public val event: MessageEvent,
    public val args: List<String>,
    override val rootDeclaration: SlashCommandDeclaration,
    override val commandDeclaration: SlashCommandDeclaration
) : UnleashedContext(
    interaktions,
    i18nContext,
    event.guild?.takeUnless { it.isDetached }?.locale,
    interaktions.getMessageLocale(event.author.idLong, event.guild) ?: DiscordLocale.ENGLISH_US,
    event.jda,
    UnleashedMentions(
        // The mention used as the prefix is not an argument, otherwise commands would pick the bot as their target
        event.message.mentions.users.filter { it.idLong != event.jda.selfUser.idLong || isUserInArguments(args, it.idLong) },
        event.message.mentions.channels,
        event.message.mentions.customEmojis,
        event.message.mentions.roles
    ),
    event.author,
    event.member,
    event.guild,
    event.channel
), CommandContext {
    public companion object {
        private val logger by HarmonyLoggerFactory.logger {}
        private val httpClient = HttpClient.newHttpClient()

        internal fun isUserInArguments(args: List<String>, userId: Long) = args.any { "<@$userId>" in it || "<@!$userId>" in it }
    }

    override suspend fun deferChannelMessage(ephemeral: Boolean): UnleashedHook.LegacyMessageHook {
        // Message commands do not have deferring like slash commands...
        // But instead of doing just a noop, we can get cheeky with it, heh
        event.channel.sendTyping().queue()

        return UnleashedHook.LegacyMessageHook()
    }

    override suspend fun reply(
        ephemeral: Boolean,
        builder: suspend InlineMessage<MessageCreateData>.() -> Unit
    ): InteractionMessage {
        val inlineBuilder = MessageCreate {
            // Don't let ANY mention through, you can still override the mentions in the builder
            allowedMentionTypes = EnumSet.of(
                Message.MentionType.CHANNEL,
                Message.MentionType.EMOJI,
                Message.MentionType.SLASH_COMMAND
            )

            // We need to do this because "builder" is suspendable, because we can't inline this function due to it being in an interface
            builder()

            // We are going to replace any links with labels with just links, since Discord does not support labels with links if it isn't a webhook or an interaction
            content = content?.convertMarkdownLinksWithLabelsToPlainLinks()
        }

        // This isn't a real follow-up interaction message, but we do have the message data, so that's why we are using it
        return InteractionMessage.FollowUpInteractionMessage(
            event.channel.sendMessage(inlineBuilder)
                .referenceIfPossible(event.message)
                .failOnInvalidReply(false)
                .await()
        )
    }

    override suspend fun reply(ephemeral: Boolean, builder: MessageCreateData): InteractionMessage {
        // This isn't a real follow-up interaction message, but we do have the message data, so that's why we are using it
        return InteractionMessage.FollowUpInteractionMessage(
            event.channel.sendMessage(builder)
                .referenceIfPossible(event.message)
                .failOnInvalidReply(false)
                .await()
        )
    }

    /**
     * Based on AbstractCommand's context that tries a bunch of different things to get the first image.
     */
    public suspend fun imageUrlAt(index: Int, search: Int = 25, avatarSize: Int = 256): String? {
        if (args.size > index) {
            // First: a common link
            val link = args[index]

            if (link.startsWith("http://") || link.startsWith("https://")) {
                logger.info { "Found $link in command arguments, returning it." }
                return link
            }

            // Second: a user avatar url
            val user = getUser(index)

            if (user != null) {
                logger.info { "User mentioned someone, getting their avatar and retuning it." }

                return user.getEffectiveAvatar(ImageFormat.PNG).getUrl(avatarSize)
            }

            // Third: it may be an emoji
            for (emote in event.message.mentions.customEmojis) {
                if (link.equals(emote.asMention, true)) {
                    logger.info { "User used an emoji, getting its url and returning it." }
                    return emote.imageUrl
                }
            }

            // Fourth: image inside an embed...
            for (embed in event.message.embeds) {
                if (embed.image != null) {
                    logger.info { "Found an image inside an embed, getting its url and returning it." }

                    return embed.image!!.url!!
                }
            }

            // Fifth: an attachment...
            for (attachment in event.message.attachments) {
                if (attachment.isImage) {
                    logger.info { "Found an image attachment, getting its url and returning it." }

                    return attachment.url
                }
            }

            // If we got here, it could be a standard discord emoji (twemoji)
            try {
                val unicodeEmoji = "%04x".format(args[index].codePointAt(0))
                val toBeDownloaded = "https://abs.twimg.com/emoji/v2/72x72/$unicodeEmoji.png"
                val request = HttpRequest.newBuilder(URI.create(toBeDownloaded)).method("HEAD", HttpRequest.BodyPublishers.noBody()).build()
                if (httpClient.sendAsync(request, HttpResponse.BodyHandlers.discarding()).await().statusCode() == 200) {
                    logger.info { "Found an unicode emote, getting its url and returning it." }
                    return toBeDownloaded
                }
            } catch (_: Exception) {
            }
        }

        // Nothing yet? Maybe the replied message content has something
        if (!event.isFromType(ChannelType.PRIVATE) && guild.selfMember.hasPermission(event.channel as GuildChannel, Permission.MESSAGE_HISTORY)) {
            val referencedMessage = event.message.referencedMessage

            if (referencedMessage != null) {
                for (embed in referencedMessage.embeds) {
                    if (embed.image != null) {
                        logger.info { "Found an image in referenced message embed, returning its url." }

                        return embed.image!!.url!!
                    }
                }
                for (attachment in referencedMessage.attachments) {
                    if (attachment.isImage) {
                        logger.info { "Found an image attachment in referenced message, returning its url." }

                        return attachment.url
                    }
                }
            }
        }

        // Ok, at this point we're just going through the old messages in the chat
        if (search > 0 && !event.isFromType(ChannelType.PRIVATE) && guild.selfMember.hasPermission(event.channel as GuildChannel, Permission.MESSAGE_HISTORY)) {
            try {
                val messages = event.message.channel.history.retrievePast(search).await()

                attach@ for (msg in messages) {
                    for (embed in msg.embeds) {
                        if (embed.image != null) {
                            logger.info { "Found an image inside of past message '${msg.id}' embed, returning its url." }

                            return embed.image!!.url!!
                        }
                    }

                    for (attachment in msg.attachments) {
                        if (attachment.isImage) {
                            logger.info { "Found an image attachment inside of past message '${msg.id}', returning its url." }

                            return attachment.url
                        }
                    }
                }
            } catch (_: PermissionException) {
            }
        }

        return null
    }

    public fun getImage(index: Int): Message.Attachment? = event.message.attachments.getOrNull(index)

    /**
     * Bundles the arg at [argIndex] and the message attachment at [attachmentIndex] into a single [ImageReferenceOrAttachment] for handing back from `convertToInteractionsArguments`.
     */
    public fun getImageReferenceOrAttachment(argIndex: Int, attachmentIndex: Int = argIndex): ImageReferenceOrAttachment = ImageReferenceOrAttachment(args.getOrNull(argIndex), getImage(attachmentIndex))

    /**
     * Gets a [User] reference from the argument at the specified [index]
     */
    public suspend fun getUser(index: Int): User? {
        val arg = args.getOrNull(index) ?: return null

        // Accepts both "<@123>" / "<@!123>" mentions and raw IDs
        val userId = arg.removePrefix("<@").removePrefix("!").removeSuffix(">").toLongOrNull() ?: return null

        mentions.users.firstOrNull { it.idLong == userId }?.let { return it }

        return try {
            jda.retrieveUserById(userId).await()
        } catch (_: ErrorResponseException) {
            null
        }
    }

    /**
     * Gets a [UserAndMember] reference from the argument at the specified [index]
     */
    public suspend fun getUserAndMember(index: Int): UserAndMember? {
        val user = getUser(index) ?: return null

        val member = event.guild?.getMember(user)

        return UserAndMember(
            user,
            member
        )
    }

    // Replying needs the message history permission in guilds, otherwise the message is sent without a reply
    private fun MessageCreateAction.referenceIfPossible(message: Message): MessageCreateAction {
        if (message.isFromGuild && !message.guild.selfMember.hasPermission(message.channel as GuildChannel, Permission.MESSAGE_HISTORY))
            return this
        return setMessageReference(message)
    }
}
