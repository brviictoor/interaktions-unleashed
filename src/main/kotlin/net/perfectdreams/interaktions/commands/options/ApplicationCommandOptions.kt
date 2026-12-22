package net.perfectdreams.interaktions.commands.options

import net.perfectdreams.interaktions.locale.api.LocalizableText
import net.dv8tion.jda.api.entities.Role
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel
import net.perfectdreams.interaktions.locale.api.plain
import net.perfectdreams.i18nhelper.core.keydata.StringI18nData
import net.perfectdreams.interaktions.locale.api.localized
import net.dv8tion.jda.api.entities.Message

public open class ApplicationCommandOptions {
    public companion object {
        public val NO_OPTIONS: ApplicationCommandOptions = object : ApplicationCommandOptions() {}
    }

    public val registeredOptions: MutableList<OptionReference<*>> = mutableListOf<OptionReference<*>>()

    public fun string(name: String, description: String, range: IntRange? = null, builder: StringDiscordOptionReference<String>.() -> (Unit) = {}): StringDiscordOptionReference<String> =
        string(name, description.plain(), range, builder)
    public fun string(name: String, description: StringI18nData, range: IntRange? = null, builder: StringDiscordOptionReference<String>.() -> (Unit) = {}): StringDiscordOptionReference<String> =
        string(name, description.localized(), range, builder)
    public fun string(name: String, description: LocalizableText, range: IntRange? = null, builder: StringDiscordOptionReference<String>.() -> (Unit) = {}): StringDiscordOptionReference<String> = StringDiscordOptionReference<String>(name, description, true, range)
        .apply(builder)
        .also { registeredOptions.add(it) }

    public fun optionalString(name: String, description: String, range: IntRange? = null, builder: StringDiscordOptionReference<String?>.() -> (Unit) = {}): StringDiscordOptionReference<String?> =
        optionalString(name, description.plain(), range, builder)
    public fun optionalString(name: String, description: StringI18nData, range: IntRange? = null, builder: StringDiscordOptionReference<String?>.() -> (Unit) = {}): StringDiscordOptionReference<String?> =
        optionalString(name, description.localized(), range, builder)
    public fun optionalString(name: String, description: LocalizableText, range: IntRange? = null, builder: StringDiscordOptionReference<String?>.() -> (Unit) = {}): StringDiscordOptionReference<String?> = StringDiscordOptionReference<String?>(name, description, false, range)
        .apply(builder)
        .also { registeredOptions.add(it) }

    public fun boolean(name: String, description: String, builder: BooleanDiscordOptionReference<Boolean>.() -> (Unit) = {}): BooleanDiscordOptionReference<Boolean> =
        boolean(name, description.plain(), builder)
    public fun boolean(name: String, description: StringI18nData, builder: BooleanDiscordOptionReference<Boolean>.() -> (Unit) = {}): BooleanDiscordOptionReference<Boolean> =
        boolean(name, description.localized(), builder)
    public fun boolean(name: String, description: LocalizableText, builder: BooleanDiscordOptionReference<Boolean>.() -> (Unit) = {}): BooleanDiscordOptionReference<Boolean> = BooleanDiscordOptionReference<Boolean>(name, description, true)
        .apply(builder)
        .also { registeredOptions.add(it) }

    public fun optionalBoolean(name: String, description: String, builder: BooleanDiscordOptionReference<Boolean?>.() -> (Unit) = {}): BooleanDiscordOptionReference<Boolean?> =
        optionalBoolean(name, description.plain(), builder)
    public fun optionalBoolean(name: String, description: StringI18nData, builder: BooleanDiscordOptionReference<Boolean?>.() -> (Unit) = {}): BooleanDiscordOptionReference<Boolean?> =
        optionalBoolean(name, description.localized(), builder)
    public fun optionalBoolean(name: String, description: LocalizableText, builder: BooleanDiscordOptionReference<Boolean?>.() -> (Unit) = {}): BooleanDiscordOptionReference<Boolean?> = BooleanDiscordOptionReference<Boolean?>(name, description, false)
        .apply(builder)
        .also { registeredOptions.add(it) }

    public fun long(name: String, description: String, requiredRange: LongRange? = null): LongDiscordOptionReference<Long> =
        long(name, description.plain(), requiredRange)
    public fun long(name: String, description: StringI18nData, requiredRange: LongRange? = null): LongDiscordOptionReference<Long> =
        long(name, description.localized(), requiredRange)
    public fun long(name: String, description: LocalizableText, requiredRange: LongRange? = null): LongDiscordOptionReference<Long> = LongDiscordOptionReference<Long>(name, description, true, requiredRange)
        .also { registeredOptions.add(it) }

    public fun optionalLong(name: String, description: String, requiredRange: LongRange? = null): LongDiscordOptionReference<Long?> =
        optionalLong(name, description.plain(), requiredRange)
    public fun optionalLong(name: String, description: StringI18nData, requiredRange: LongRange? = null): LongDiscordOptionReference<Long?> =
        optionalLong(name, description.localized(), requiredRange)
    public fun optionalLong(name: String, description: LocalizableText, requiredRange: LongRange? = null): LongDiscordOptionReference<Long?> = LongDiscordOptionReference<Long?>(name, description, false, requiredRange)
        .also { registeredOptions.add(it) }

    public fun double(name: String, description: String, requiredRange: ClosedFloatingPointRange<Double>? = null): NumberDiscordOptionReference<Double> =
        double(name, description.plain(), requiredRange)
    public fun double(name: String, description: StringI18nData, requiredRange: ClosedFloatingPointRange<Double>? = null): NumberDiscordOptionReference<Double> =
        double(name, description.localized(), requiredRange)
    public fun double(name: String, description: LocalizableText, requiredRange: ClosedFloatingPointRange<Double>? = null): NumberDiscordOptionReference<Double> = NumberDiscordOptionReference<Double>(name, description, true, requiredRange)
        .also { registeredOptions.add(it) }

    public fun optionalDouble(name: String, description: String, requiredRange: ClosedFloatingPointRange<Double>? = null): NumberDiscordOptionReference<Double?> =
        optionalDouble(name, description.plain(), requiredRange)
    public fun optionalDouble(name: String, description: StringI18nData, requiredRange: ClosedFloatingPointRange<Double>? = null): NumberDiscordOptionReference<Double?> =
        optionalDouble(name, description.localized(), requiredRange)
    public fun optionalDouble(name: String, description: LocalizableText, requiredRange: ClosedFloatingPointRange<Double>? = null): NumberDiscordOptionReference<Double?> = NumberDiscordOptionReference<Double?>(name, description, false, requiredRange)
        .also { registeredOptions.add(it) }

    public fun channel(name: String, description: String): ChannelDiscordOptionReference<GuildChannel> =
        channel(name, description.plain())
    public fun channel(name: String, description: StringI18nData): ChannelDiscordOptionReference<GuildChannel> =
        channel(name, description.localized())
    public fun channel(name: String, description: LocalizableText): ChannelDiscordOptionReference<GuildChannel> = ChannelDiscordOptionReference<GuildChannel>(name, description, true)
        .also { registeredOptions.add(it) }

    public fun optionalChannel(name: String, description: String): ChannelDiscordOptionReference<GuildChannel?> =
        optionalChannel(name, description.plain())
    public fun optionalChannel(name: String, description: StringI18nData): ChannelDiscordOptionReference<GuildChannel?> =
        optionalChannel(name, description.localized())
    public fun optionalChannel(name: String, description: LocalizableText): ChannelDiscordOptionReference<GuildChannel?> = ChannelDiscordOptionReference<GuildChannel?>(name, description, false)
        .also { registeredOptions.add(it) }

    public fun user(name: String, description: String): UserDiscordOptionReference<UserAndMember> =
        user(name, description.plain())
    public fun user(name: String, description: StringI18nData): UserDiscordOptionReference<UserAndMember> =
        user(name, description.localized())
    public fun user(name: String, description: LocalizableText): UserDiscordOptionReference<UserAndMember> = UserDiscordOptionReference<UserAndMember>(name, description, true)
        .also { registeredOptions.add(it) }

    public fun optionalUser(name: String, description: String): UserDiscordOptionReference<UserAndMember?> =
        optionalUser(name, description.plain())
    public fun optionalUser(name: String, description: StringI18nData): UserDiscordOptionReference<UserAndMember?> =
        optionalUser(name, description.localized())
    public fun optionalUser(name: String, description: LocalizableText): UserDiscordOptionReference<UserAndMember?> = UserDiscordOptionReference<UserAndMember?>(name, description, false)
        .also { registeredOptions.add(it) }

    public fun role(name: String, description: String): RoleDiscordOptionReference<Role> =
        role(name, description.plain())
    public fun role(name: String, description: StringI18nData): RoleDiscordOptionReference<Role> =
        role(name, description.localized())
    public fun role(name: String, description: LocalizableText): RoleDiscordOptionReference<Role> = RoleDiscordOptionReference<Role>(name, description, true)
        .also { registeredOptions.add(it) }

    public fun optionalRole(name: String, description: String): RoleDiscordOptionReference<Role?> =
        optionalRole(name, description.plain())
    public fun optionalRole(name: String, description: StringI18nData): RoleDiscordOptionReference<Role?> =
        optionalRole(name, description.localized())
    public fun optionalRole(name: String, description: LocalizableText): RoleDiscordOptionReference<Role?> = RoleDiscordOptionReference<Role?>(name, description, false)
        .also { registeredOptions.add(it) }

    public fun attachment(name: String, description: String): AttachmentDiscordOptionReference<Message.Attachment> =
        attachment(name, description.plain())
    public fun attachment(name: String, description: StringI18nData): AttachmentDiscordOptionReference<Message.Attachment> =
        attachment(name, description.localized())
    public fun attachment(name: String, description: LocalizableText): AttachmentDiscordOptionReference<Message.Attachment> = AttachmentDiscordOptionReference<Message.Attachment>(name, description, true)
        .also { registeredOptions.add(it) }

    public fun optionalAttachment(name: String, description: String): AttachmentDiscordOptionReference<Message.Attachment?> =
        optionalAttachment(name, description.plain())
    public fun optionalAttachment(name: String, description: StringI18nData): AttachmentDiscordOptionReference<Message.Attachment?> =
        optionalAttachment(name, description.localized())
    public fun optionalAttachment(name: String, description: LocalizableText): AttachmentDiscordOptionReference<Message.Attachment?> = AttachmentDiscordOptionReference<Message.Attachment?>(name, description, false)
        .also { registeredOptions.add(it) }

    public fun imageReference(name: String): ImageReferenceDiscordOptionReference<ImageReference> = ImageReferenceDiscordOptionReference<ImageReference>(name)
        .also { registeredOptions.add(it) }

    
    public fun imageReferenceOrAttachment(name: String): ImageReferenceOrAttachmentDiscordOptionReference<ImageReferenceOrAttachment> = ImageReferenceOrAttachmentDiscordOptionReference<ImageReferenceOrAttachment>(name)
        .also { registeredOptions.add(it) }
}
