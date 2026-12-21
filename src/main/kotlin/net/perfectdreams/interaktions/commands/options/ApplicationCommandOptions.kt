package net.perfectdreams.interaktions.commands.options

import net.perfectdreams.interaktions.locale.api.LocalizableText
import net.dv8tion.jda.api.entities.Role
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel
import net.perfectdreams.interaktions.locale.api.plain
import net.perfectdreams.i18nhelper.core.keydata.StringI18nData
import net.perfectdreams.interaktions.locale.api.localized
import net.dv8tion.jda.api.entities.Message

open class ApplicationCommandOptions {
    companion object {
        val NO_OPTIONS = object : ApplicationCommandOptions() {}
    }

    val registeredOptions = mutableListOf<OptionReference<*>>()

    fun string(name: String, description: String, range: IntRange? = null, builder: StringDiscordOptionReference<String>.() -> (Unit) = {}) =
        string(name, description.plain(), range, builder)
    fun string(name: String, description: StringI18nData, range: IntRange? = null, builder: StringDiscordOptionReference<String>.() -> (Unit) = {}) =
        string(name, description.localized(), range, builder)
    fun string(name: String, description: LocalizableText, range: IntRange? = null, builder: StringDiscordOptionReference<String>.() -> (Unit) = {}) = StringDiscordOptionReference<String>(name, description, true, range)
        .apply(builder)
        .also { registeredOptions.add(it) }

    fun optionalString(name: String, description: String, range: IntRange? = null, builder: StringDiscordOptionReference<String?>.() -> (Unit) = {}) =
        optionalString(name, description.plain(), range, builder)
    fun optionalString(name: String, description: StringI18nData, range: IntRange? = null, builder: StringDiscordOptionReference<String?>.() -> (Unit) = {}) =
        optionalString(name, description.localized(), range, builder)
    fun optionalString(name: String, description: LocalizableText, range: IntRange? = null, builder: StringDiscordOptionReference<String?>.() -> (Unit) = {}) = StringDiscordOptionReference<String?>(name, description, false, range)
        .apply(builder)
        .also { registeredOptions.add(it) }

    fun boolean(name: String, description: String, builder: BooleanDiscordOptionReference<Boolean>.() -> (Unit) = {}) =
        boolean(name, description.plain(), builder)
    fun boolean(name: String, description: StringI18nData, builder: BooleanDiscordOptionReference<Boolean>.() -> (Unit) = {}) =
        boolean(name, description.localized(), builder)
    fun boolean(name: String, description: LocalizableText, builder: BooleanDiscordOptionReference<Boolean>.() -> (Unit) = {}) = BooleanDiscordOptionReference<Boolean>(name, description, true)
        .apply(builder)
        .also { registeredOptions.add(it) }

    fun optionalBoolean(name: String, description: String, builder: BooleanDiscordOptionReference<Boolean?>.() -> (Unit) = {}) =
        optionalBoolean(name, description.plain(), builder)
    fun optionalBoolean(name: String, description: StringI18nData, builder: BooleanDiscordOptionReference<Boolean?>.() -> (Unit) = {}) =
        optionalBoolean(name, description.localized(), builder)
    fun optionalBoolean(name: String, description: LocalizableText, builder: BooleanDiscordOptionReference<Boolean?>.() -> (Unit) = {}) = BooleanDiscordOptionReference<Boolean?>(name, description, false)
        .apply(builder)
        .also { registeredOptions.add(it) }

    fun long(name: String, description: String, requiredRange: LongRange? = null) =
        long(name, description.plain(), requiredRange)
    fun long(name: String, description: StringI18nData, requiredRange: LongRange? = null) =
        long(name, description.localized(), requiredRange)
    fun long(name: String, description: LocalizableText, requiredRange: LongRange? = null) = LongDiscordOptionReference<Long>(name, description, true, requiredRange)
        .also { registeredOptions.add(it) }

    fun optionalLong(name: String, description: String, requiredRange: LongRange? = null) =
        optionalLong(name, description.plain(), requiredRange)
    fun optionalLong(name: String, description: StringI18nData, requiredRange: LongRange? = null) =
        optionalLong(name, description.localized(), requiredRange)
    fun optionalLong(name: String, description: LocalizableText, requiredRange: LongRange? = null) = LongDiscordOptionReference<Long?>(name, description, false, requiredRange)
        .also { registeredOptions.add(it) }

    fun double(name: String, description: String, requiredRange: ClosedFloatingPointRange<Double>? = null) =
        double(name, description.plain(), requiredRange)
    fun double(name: String, description: StringI18nData, requiredRange: ClosedFloatingPointRange<Double>? = null) =
        double(name, description.localized(), requiredRange)
    fun double(name: String, description: LocalizableText, requiredRange: ClosedFloatingPointRange<Double>? = null) = NumberDiscordOptionReference<Double>(name, description, true, requiredRange)
        .also { registeredOptions.add(it) }

    fun optionalDouble(name: String, description: String, requiredRange: ClosedFloatingPointRange<Double>? = null) =
        optionalDouble(name, description.plain(), requiredRange)
    fun optionalDouble(name: String, description: StringI18nData, requiredRange: ClosedFloatingPointRange<Double>? = null) =
        optionalDouble(name, description.localized(), requiredRange)
    fun optionalDouble(name: String, description: LocalizableText, requiredRange: ClosedFloatingPointRange<Double>? = null) = NumberDiscordOptionReference<Double?>(name, description, false, requiredRange)
        .also { registeredOptions.add(it) }

    fun channel(name: String, description: String) =
        channel(name, description.plain())
    fun channel(name: String, description: StringI18nData) =
        channel(name, description.localized())
    fun channel(name: String, description: LocalizableText) = ChannelDiscordOptionReference<GuildChannel>(name, description, true)
        .also { registeredOptions.add(it) }

    fun optionalChannel(name: String, description: String) =
        optionalChannel(name, description.plain())
    fun optionalChannel(name: String, description: StringI18nData) =
        optionalChannel(name, description.localized())
    fun optionalChannel(name: String, description: LocalizableText) = ChannelDiscordOptionReference<GuildChannel?>(name, description, false)
        .also { registeredOptions.add(it) }

    fun user(name: String, description: String) =
        user(name, description.plain())
    fun user(name: String, description: StringI18nData) =
        user(name, description.localized())
    fun user(name: String, description: LocalizableText) = UserDiscordOptionReference<UserAndMember>(name, description, true)
        .also { registeredOptions.add(it) }

    fun optionalUser(name: String, description: String) =
        optionalUser(name, description.plain())
    fun optionalUser(name: String, description: StringI18nData) =
        optionalUser(name, description.localized())
    fun optionalUser(name: String, description: LocalizableText) = UserDiscordOptionReference<UserAndMember?>(name, description, false)
        .also { registeredOptions.add(it) }

    fun role(name: String, description: String) =
        role(name, description.plain())
    fun role(name: String, description: StringI18nData) =
        role(name, description.localized())
    fun role(name: String, description: LocalizableText) = RoleDiscordOptionReference<Role>(name, description, true)
        .also { registeredOptions.add(it) }

    fun optionalRole(name: String, description: String) =
        optionalRole(name, description.plain())
    fun optionalRole(name: String, description: StringI18nData) =
        optionalRole(name, description.localized())
    fun optionalRole(name: String, description: LocalizableText) = RoleDiscordOptionReference<Role?>(name, description, false)
        .also { registeredOptions.add(it) }

    fun attachment(name: String, description: String) =
        attachment(name, description.plain())
    fun attachment(name: String, description: StringI18nData) =
        attachment(name, description.localized())
    fun attachment(name: String, description: LocalizableText) = AttachmentDiscordOptionReference<Message.Attachment>(name, description, true)
        .also { registeredOptions.add(it) }

    fun optionalAttachment(name: String, description: String) =
        optionalAttachment(name, description.plain())
    fun optionalAttachment(name: String, description: StringI18nData) =
        optionalAttachment(name, description.localized())
    fun optionalAttachment(name: String, description: LocalizableText) = AttachmentDiscordOptionReference<Message.Attachment?>(name, description, false)
        .also { registeredOptions.add(it) }

    fun imageReference(name: String) = ImageReferenceDiscordOptionReference<ImageReference>(name)
        .also { registeredOptions.add(it) }

    
    fun imageReferenceOrAttachment(name: String) = ImageReferenceOrAttachmentDiscordOptionReference<ImageReferenceOrAttachment>(name)
        .also { registeredOptions.add(it) }
}
