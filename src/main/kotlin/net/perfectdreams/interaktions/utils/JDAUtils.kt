package net.perfectdreams.interaktions.utils

import dev.minn.jda.ktx.coroutines.await
import dev.minn.jda.ktx.messages.MessageCreateBuilder
import net.dv8tion.jda.api.Permission
import net.dv8tion.jda.api.entities.Guild
import net.dv8tion.jda.api.entities.Member
import net.dv8tion.jda.api.entities.Message
import net.dv8tion.jda.api.entities.MessageEmbed
import net.dv8tion.jda.api.entities.MessageHistory
import net.dv8tion.jda.api.entities.Role
import net.dv8tion.jda.api.entities.User
import net.dv8tion.jda.api.entities.channel.ChannelType
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion
import net.dv8tion.jda.api.entities.emoji.Emoji
import net.dv8tion.jda.api.entities.emoji.EmojiUnion
import net.dv8tion.jda.api.exceptions.ErrorResponseException
import net.dv8tion.jda.api.requests.ErrorResponse
import net.dv8tion.jda.api.requests.RestAction
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder
import net.dv8tion.jda.api.utils.messages.MessageCreateData
import net.dv8tion.jda.api.utils.messages.MessageEditData
import net.perfectdreams.interaktions.utils.TextUtils.stripCodeMarks
import net.perfectdreams.interaktions.utils.TextUtils.stripLinks
import net.perfectdreams.interaktions.utils.TextUtils.stripNewLines
import net.dv8tion.jda.api.entities.channel.Channel
import net.dv8tion.jda.api.entities.channel.attribute.ICategorizableChannel
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel
import java.util.Optional

suspend fun MessageChannel.sendMessageAsync(text: String) = this.sendMessage(text).await()
suspend fun MessageChannel.sendMessageAsync(message: MessageCreateData) = this.sendMessage(message).await()
suspend fun MessageChannel.sendMessageAsync(embed: MessageEmbed) = this.sendMessageEmbeds(embed).await()

suspend fun Message.edit(message: String, embed: MessageEmbed, clearReactions: Boolean = true): Message {
    return this.edit(MessageCreateBuilder().setEmbeds(embed).setContent(if (message.isEmpty()) " " else message).build(), clearReactions)
}

suspend fun Message.edit(content: MessageCreateData, clearReactions: Boolean = true): Message {
    if (this.isFromType(ChannelType.PRIVATE) || !this.guild.selfMember.hasPermission(this.textChannel, Permission.MESSAGE_MANAGE)) {
        // Nós não podemos limpar as reações das mensagens caso a gente esteja em uma DM ou se a Lori não tem permissão para gerenciar mensagens
        // Nestes casos, iremos apenas deletar a mensagem e reenviar
        this.delete().queue()
        return this.channel.sendMessage(content).await()
    }

    // Se não, vamos apagar as reações e editar a mensagem atual!
    if (clearReactions)
        this.clearReactions().await()
    return this.editMessage(MessageEditData.fromCreateData(content)).await()
}

suspend fun MessageHistory.retrievePastChunked(quantity: Int): List<Message> {
    val messages = mutableListOf<Message>()

    for (x in 0 until quantity step 100) {
        val newMessages = this.retrievePast(100).await()
        if (newMessages.isEmpty())
            break

        messages += newMessages
    }
    return messages
}

suspend fun MessageHistory.retrieveAllMessages(): List<Message> {
    val messages = mutableListOf<Message>()

    while (true) {
        val newMessages = this.retrievePast(100).await()
        if (newMessages.isEmpty())
            break

        messages += newMessages
    }

    return messages
}

suspend fun Guild.retrieveMemberOrNullById(id: String) = retrieveMemberOrNullById(id.toLong())

/**
 * Retrieves a member, if the member isn't in the guild then null is returned
 *
 * @param the member's id
 * @return the member or null
 */
suspend fun Guild.retrieveMemberOrNullById(id: Long): Member? {
    return try {
        this.retrieveMemberById(id).await()
    } catch (e: ErrorResponseException) {
        if (e.errorResponse == ErrorResponse.UNKNOWN_MEMBER || e.errorResponse == ErrorResponse.UNKNOWN_USER)
            return null
        throw e
    }
}

/**
 * Retrieves a member, if the member isn't in the guild then null is returned
 *
 * @param the member's id
 * @return the member or null
 */
suspend fun Guild.retrieveMemberOrNull(user: User): Member? {
    return try {
        this.retrieveMember(user).await()
    } catch (e: ErrorResponseException) {
        if (e.errorResponse == ErrorResponse.UNKNOWN_MEMBER || e.errorResponse == ErrorResponse.UNKNOWN_USER)
            return null
        throw e
    }
}

/**
 * Edits the message, but only if the content was changed
 *
 * This reduces the number of API requests needed
 */
suspend fun Message.editMessageIfContentWasChanged(message: String): Message {
    if (this.contentRaw == message)
        return this

    return this.editMessage(message).await()
}

/**
 * Adds the [emotes] to the [message] if needed, this avoids a lot of unnecessary API requests
 */
suspend fun Message.doReactions(vararg emotes: String): Message {
    var message = this

    var clearAll = false

    // Vamos pegar todas as reações que não deveriam estar aqui

    val emoteOnlyIds = emotes.map { str -> str.split(":").getOrNull(1) }.filterNotNull()

    val invalidReactions = this.reactions.filterNot {
        if (it.emoji.type == Emoji.Type.CUSTOM)
            emoteOnlyIds.contains(it.emoji.asCustom().id)
        else
            emotes.contains(it.emoji.name)
    }

    if (invalidReactions.isNotEmpty())
        clearAll = true

    // Se o número de reações for diferente das reações na mensagem, então algo está errado ;w;
    if (this.reactions.size != emotes.size)
        clearAll = true

    if (clearAll) { // Pelo visto tem alguns emojis que não deveriam estar aqui, vamos limpar!
        this.clearReactions().await() // Vamos limpar todas as reações
        message = this.refresh().await() // E pegar o novo obj da mensagem

        emotes.forEach {
            // E agora vamos readicionar os emotes!
            message.addReaction(it).await()
        }
    }
    return message
}

/**
 * Hacky workaround for JDA v4 (and JDA v5 lol) support
 */
fun EmojiUnion.isEmote(id: String): Boolean {
    return if (this.type == Emoji.Type.CUSTOM)
        this.asCustom().id == id || this.asCustom().name == id
    else
        this.name == id
}

/**
 * Hacky workaround for JDA v5 support
 */
val MessageChannelUnion.textChannel
    get() = this.asTextChannel()

/**
 * Hacky workaround for JDA v5 support
 */
val Message.textChannel
    get() = this.channel.textChannel

/**
 * Hacky workaround for JDA v5 support
 */
fun MessageCreateBuilder.denyMentions(vararg mentions: Message.MentionType): MessageCreateBuilder {
    this.setAllowedMentions(
        Message.MentionType.values().toMutableSet().apply {
            this.removeAll(mentions)
        }
    )
    return this
}

/**
 * Hacky workaround for JDA v5 support
 */
fun Message.addReaction(reaction: String): RestAction<Void> {
    val emoji = if (reaction.contains(":"))
        Emoji.fromFormatted(reaction)
    else Emoji.fromUnicode(reaction)

    return this.addReaction(emoji)
}

fun Message.refresh(): RestAction<Message> {
    return this.channel.retrieveMessageById(this.idLong)
}

/**
 * Checks if a role is a valid giveable role (not managed, not a public role, etc).
 *
 * @return       if the role can be given to the specified member
 */
fun Role.canBeGiven() = !this.isPublicRole &&
    !this.isManaged &&
    guild.selfMember.canInteract(this)

/**
 * Filters a role list with [canBeGiven].
 *
 * @param member the member that the role will be given to
 * @return       all roles that can be given to the member
 */
fun Collection<Role>.filterOnlyGiveableRoles() = this.filter { it.canBeGiven() }

/**
 * Filters a role list with [canBeGiven].
 *
 * @param member the member that the role will be given to
 * @return       all roles that can be given to the member
 */
fun Sequence<Role>.filterOnlyGiveableRoles() = this.filter { it.canBeGiven() }

/**
 * Tries to send [targetMessagesPerSecond] messages every second.
 *
 * Discord has a 50 messages every 10s global rate limit (10 messages per second) and, sometimes,
 * we need to queue messages to be sent.
 *
 * This will try to queue all messages to fit in the [targetMessagesPerSecond] messages per second, avoiding
 * getting globally rate limited by Discord.
 *
 * @param sentMessages            how many messages were sent
 * @param targetMessagesPerSecond what is the message per second target
 */
fun RestAction<Message>.queueAfterWithMessagePerSecondTarget(
    sentMessages: Int,
    targetMessagesPerSecond: Int = 5
) {
    // Technically we can send 50 messages every 10s (so 10 messages per second)
    // To avoid getting global ratelimited to heck (and dying!), we need to have some delays to avoid that.
    //
    // So, let's reserve 5 of the total 10 messages to sending notification updates.
    // This should avoid spamming the API with requests.
    this.queueAfter(
        (sentMessages / targetMessagesPerSecond).toLong(),
        java.util.concurrent.TimeUnit.SECONDS
    )
}


/**
 * Make the message a reply to the referenced message.
 *
 * This checks if the bot has [net.dv8tion.jda.api.Permission.MESSAGE_HISTORY] and, if it has, the message is referenced.
 *
 * @param message The target message
 *
 * @return Updated MessageAction for chaining convenience
 */
fun MessageCreateAction.referenceIfPossible(message: Message): MessageCreateAction {
    if (message.isFromGuild && !message.guild.selfMember.hasPermission(message.channel as GuildChannel, Permission.MESSAGE_HISTORY))
        return this
    return this.setMessageReference(message)
}

fun Guild.getGuildMessageChannelByName(channelName: String, ignoreCase: Boolean) = this.channels
    .asSequence()
    .filterIsInstance<GuildMessageChannel>().filter { it.name.equals(channelName, ignoreCase) }
    .firstOrNull()

fun Guild.getGuildMessageChannelById(channelId: String) = getGuildMessageChannelById(channelId.toLong())

fun Guild.getGuildMessageChannelById(channelId: Long) = this.getGuildChannelById(channelId) as? GuildMessageChannel

/**
 * Gets the [User]'s name within a markdown inline code block, with their name mention and ID.
 */
fun User.asUserNameCodeBlockPreviewTag(
    stripCodeMarksFromInput: Boolean = true,
    stripLinksFromInput: Boolean = true
): String {
    return convertToUserNameCodeBlockPreviewTag(
        this.idLong,
        this.name,
        this.globalName,
        this.discriminator,
        stripCodeMarksFromInput,
        stripLinksFromInput
    )
}

/**
 * Converts user information to a fancy markdown inline code block, with their name mention and ID.
 */
fun convertToUserNameCodeBlockPreviewTag(
    userId: Long,
    name: String?,
    globalName: String?,
    discriminator: String?,
    stripCodeMarksFromInput: Boolean = true,
    stripLinksFromInput: Boolean = true
): String {
    var globalPreviewName = globalName

    // We only remove code marks and links from global names because usernames cannot have codemarks or links
    // And because a lot of usernames have ".", this ends up borking and making the username blank, so we don't strip from those
    if (globalPreviewName != null) {
        if (stripCodeMarksFromInput)
            globalPreviewName = globalPreviewName.stripCodeMarks()
        if (stripLinksFromInput)
            globalPreviewName = globalPreviewName.stripLinks()
    }

    val hasPomelo = discriminator == "0000"

    if (name == null) {
        // If the name is null, it means that we don't have information about the user, so let's bail out
        return "??? (??? | `$userId`)"
    }

    // We DO remove if they don't have pomelo tho
    val previewName = globalPreviewName ?: if (hasPomelo) name else name.stripCodeMarks().stripLinks()

    val nameDisplay = if (hasPomelo) {
        "@$name"
    } else {
        "$previewName#${discriminator}"
    }

    return "${safeInlineCodeBlock(previewName)} (${safeInlineCodeBlock(nameDisplay)} | `$userId`)"
}

fun <T> Optional<T>.getOrNull() = if (this.isPresent) this.get() else null

/**
 * Gets the [User]'s global name in a `Global Name` format, or gets the [User]'s legacy (old username system) in a `Username#1234` format,
 * depending if the user has already migrated to the new username system or not.
 */
val User.asGlobalNameOrLegacyTag: String
    get() {
        val globalName = this.globalName
        val hasPomelo = this.discriminator == "0000"

        if (globalName != null)
            return globalName

        return if (hasPomelo)
            this.name
        else
            this.asTag
    }

/**
 * Gets the [User]'s pomelo (new username system) tag in a `@username` format, or gets the [User]'s legacy (old username system) in a `Username#1234` format,
 * depending if the user has already migrated to the new username system or not.
 */
val User.asPomeloOrLegacyTag
    get() = if (this.discriminator == "0000") { "@${this.name}" } else this.asTag

/**
 * Safely creates an inline code block with the following [input]
 *
 * Code marks (`) and new lines are stripped from the input, and if the content is blank, the result will be ` ` to avoid formatting issues
 */
fun safeInlineCodeBlock(input: String): String {
    return "`${input.stripNewLines().stripCodeMarks().ifBlank { " " }}`"
}

/**
 * Checks if this channel is present in [channelIds], also matching the channel's category
 *
 * If this channel is a thread, the thread's parent channel and the parent channel's category are also checked, because threads aren't categorizable
 */
fun Channel.isChannelOrParentInList(channelIds: Collection<Long>): Boolean {
    if (this.idLong in channelIds)
        return true

    if (this is ICategorizableChannel && this.parentCategoryIdLong in channelIds)
        return true

    if (this is ThreadChannel)
        return this.parentChannel.isChannelOrParentInList(channelIds)

    return false
}
