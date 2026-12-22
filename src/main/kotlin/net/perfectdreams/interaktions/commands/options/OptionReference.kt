package net.perfectdreams.interaktions.commands.options

import net.perfectdreams.interaktions.locale.api.LocalizableText
import net.dv8tion.jda.api.interactions.commands.OptionMapping
import net.perfectdreams.interaktions.commands.autocomplete.AutocompleteExecutor
import net.dv8tion.jda.api.entities.User
import net.dv8tion.jda.api.entities.Member
import net.dv8tion.jda.api.Permission
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel
import net.perfectdreams.interaktions.locale.api.plain
import net.perfectdreams.i18nhelper.core.keydata.StringI18nData
import net.perfectdreams.interaktions.locale.api.localized
import net.perfectdreams.interaktions.UnleashedContext
import dev.minn.jda.ktx.coroutines.await
import net.perfectdreams.interaktions.utils.ContentTypeUtils
import net.dv8tion.jda.api.entities.Message

public sealed class OptionReference<T>(
    public val name: String
)

public sealed class DiscordOptionReference<T>(
    name: String,
    public val description: LocalizableText,
    public val required: Boolean
) : OptionReference<T>(name) {
    protected constructor(name: String, description: String, required: Boolean) : this(name, description.plain(), required)
    protected constructor(name: String, description: StringI18nData, required: Boolean) : this(name, description.localized(), required)
    
    public abstract fun get(option: OptionMapping): T
}

public class StringDiscordOptionReference<T>(name: String, description: LocalizableText, required: Boolean, public val range: IntRange?) : DiscordOptionReference<T>(name, description, required) {
    public constructor(name: String, description: String, required: Boolean, range: IntRange?) : this(name, description.plain(), required, range)
    public constructor(name: String, description: StringI18nData, required: Boolean, range: IntRange?) : this(name, description.localized(), required, range)
    
    public val choices: MutableList<Choice> = mutableListOf<Choice>()
    public var autocompleteExecutor: AutocompleteExecutor<T>? = null

    public fun choice(name: String, value: String): Unit = choice(name.plain(), value)
    public fun choice(name: StringI18nData, value: String): Unit = choice(name.localized(), value)
    public fun choice(name: LocalizableText, value: String) {
        choices.add(Choice.LocalizedChoice(name, value))
    }

    public fun autocomplete(executor: AutocompleteExecutor<T>) {
        this.autocompleteExecutor = executor
    }

    override fun get(option: OptionMapping): T {
        return option.asString as T
    }

    public sealed class Choice {
        public class LocalizedChoice(
            public val name: LocalizableText,
            public val value: String
        ) : Choice()
    }
}

public class BooleanDiscordOptionReference<T>(name: String, description: LocalizableText, required: Boolean) : DiscordOptionReference<T>(name, description, required) {
    public constructor(name: String, description: String, required: Boolean) : this(name, description.plain(), required)
    public constructor(name: String, description: StringI18nData, required: Boolean) : this(name, description.localized(), required)
    
    override fun get(option: OptionMapping): T {
        return option.asBoolean as T
    }
}

public class LongDiscordOptionReference<T>(
    name: String,
    description: LocalizableText,
    required: Boolean,
    public val requiredRange: LongRange?
) : DiscordOptionReference<T>(name, description, required) {
    public constructor(name: String, description: String, required: Boolean, requiredRange: LongRange?) : this(name, description.plain(), required, requiredRange)
    public constructor(name: String, description: StringI18nData, required: Boolean, requiredRange: LongRange?) : this(name, description.localized(), required, requiredRange)
    
    public var autocompleteExecutor: AutocompleteExecutor<T>? = null

    public fun autocomplete(executor: AutocompleteExecutor<T>) {
        this.autocompleteExecutor = executor
    }

    override fun get(option: OptionMapping): T {
        return option.asLong as T
    }
}

public class NumberDiscordOptionReference<T>(
    name: String,
    description: LocalizableText,
    required: Boolean,
    public val requiredRange: ClosedFloatingPointRange<Double>?
) : DiscordOptionReference<T>(name, description, required) {
    public constructor(name: String, description: String, required: Boolean, requiredRange: ClosedFloatingPointRange<Double>?) : this(name, description.plain(), required, requiredRange)
    public constructor(name: String, description: StringI18nData, required: Boolean, requiredRange: ClosedFloatingPointRange<Double>?) : this(name, description.localized(), required, requiredRange)
    
    public var autocompleteExecutor: AutocompleteExecutor<T>? = null

    public fun autocomplete(executor: AutocompleteExecutor<T>) {
        this.autocompleteExecutor = executor
    }

    override fun get(option: OptionMapping): T {
        return option.asDouble as T
    }
}

public class ChannelDiscordOptionReference<T>(name: String, description: LocalizableText, required: Boolean) : DiscordOptionReference<T>(name, description, required) {
    public constructor(name: String, description: String, required: Boolean) : this(name, description.plain(), required)
    public constructor(name: String, description: StringI18nData, required: Boolean) : this(name, description.localized(), required)
    
    override fun get(option: OptionMapping): T = option.asChannel as T
}

public class RoleDiscordOptionReference<T>(name: String, description: LocalizableText, required: Boolean) : DiscordOptionReference<T>(name, description, required) {
    public constructor(name: String, description: String, required: Boolean) : this(name, description.plain(), required)
    public constructor(name: String, description: StringI18nData, required: Boolean) : this(name, description.localized(), required)
    
    override fun get(option: OptionMapping): T = option.asRole as T
}

public class UserDiscordOptionReference<T>(name: String, description: LocalizableText, required: Boolean) : DiscordOptionReference<T>(name, description, required) {
    public constructor(name: String, description: String, required: Boolean) : this(name, description.plain(), required)
    public constructor(name: String, description: StringI18nData, required: Boolean) : this(name, description.localized(), required)
    
    override fun get(option: OptionMapping): T {
        val user = option.asUser
        val member = option.asMember

        return UserAndMember(
            user,
            member
        ) as T
    }
}

public data class UserAndMember(
    val user: User,
    val member: Member?
)

public class AttachmentDiscordOptionReference<T>(name: String, description: LocalizableText, required: Boolean) : DiscordOptionReference<T>(name, description, required) {
    public constructor(name: String, description: String, required: Boolean) : this(name, description.plain(), required)
    public constructor(name: String, description: StringI18nData, required: Boolean) : this(name, description.localized(), required)
    
    override fun get(option: OptionMapping): T {
        return option.asAttachment as T
    }
}

public class ImageReferenceDiscordOptionReference<T>(name: String) : OptionReference<T>(name)

public class ImageReference(public val dataValue: String) {
    public companion object {
        /**
         * Gets an image URL from the [context] and [dataValue]
         *
         * @param context       the context
         * @param dataValue     the data value of the command
         * @param searchHistory if the channel history should be searched to find other images
         * @return an image URL string, of null if nothing was found
         */
        public suspend fun getImageUrl(
            context: UnleashedContext,
            dataValue: String?,
            searchHistory: Boolean
        ): String? {
            if (dataValue != null) {
                if (dataValue.startsWith("http")) {
                    // It is a URL!
                    // TODO: Use a RegEx to check if it is a valid URL
                    return dataValue
                }

                // It is a user mention!
                if (dataValue.startsWith("<@") && dataValue.endsWith(">")) {
                    val userIdAsString = dataValue.removePrefix("<@").removeSuffix(">")
                    val userId = userIdAsString.toLongOrNull()

                    // If it is a valid long (so, it must be a snowflake...)
                    if (userId != null) {
                        // And if the user is present in the mentions list...
                        val user = context.mentions.users.firstOrNull { it.idLong == userId }
                        if (user != null)
                        // Then yay! Get the user avatar!!
                            return user.effectiveAvatarUrl
                    }
                }

                // It is a emote!
                // Discord emotes always starts with "<" and ends with ">"
                if (dataValue.startsWith("<") && dataValue.endsWith(">")) {
                    val emoteId = dataValue.substringAfterLast(":").substringBefore(">")
                    return "https://cdn.discordapp.com/emojis/${emoteId}.png?v=1"
                }

                // It is a unicode emoji!
                if (context.interaktions.unicodeEmojiManager.regex.matches(dataValue)) {
                    val emoteId = dataValue.codePoints().toArray().asList()
                        .joinToString(separator = "-") { String.format("\\u%04x", it).substring(2) }
                    return "https://abs.twimg.com/emoji/v2/72x72/$emoteId.png"
                }
            }

            if (searchHistory) {
                // If no image was found, we will try to find the first recent message in this chat
                val channel = context.channelOrNull
                val guild = context.guildOrNull

                // Only non-detached channels have the ability of querying the channel history
                if (channel != null && !channel.isDetached) {
                    val canQuery = if (guild != null && channel is GuildChannel) {
                        guild.selfMember.hasPermission(channel, Permission.MESSAGE_HISTORY, Permission.MESSAGE_SEND)
                    } else true

                    if (canQuery) {
                        val messages = channel.history.retrievePast(100)
                            .await()

                        // Sort from the newest message to the oldest message
                        val attachmentUrl = messages.sortedByDescending { it.timeCreated }
                            .flatMap { it.attachments }
                            .firstOrNull {
                                // Only get filenames ending with "image" extensions
                                it.contentType != null && it.contentType in ContentTypeUtils.COMMON_IMAGE_CONTENT_TYPES
                            }?.url

                        if (attachmentUrl != null) {
                            // Found a valid URL, let's go!
                            return attachmentUrl
                        }
                    }
                }
            }

            return null
        }
    }

    public suspend fun get(context: UnleashedContext, searchHistory: Boolean = true): String? =
        getImageUrl(context, dataValue, searchHistory)
}

public class ImageReferenceOrAttachmentDiscordOptionReference<T>(name: String) : OptionReference<T>(name)

public class ImageReferenceOrAttachment(
    public val dataValue: String?,
    public val attachment: Message.Attachment?,
) {
    public suspend fun get(context: UnleashedContext, searchHistory: Boolean = true): String? {
        // Attachments take priority
        if (attachment != null) {
            val contentType = attachment.contentType
            if (contentType != null && contentType in ContentTypeUtils.COMMON_IMAGE_CONTENT_TYPES)
                return attachment.url
        }

        return ImageReference.getImageUrl(context, dataValue, searchHistory)
    }
}