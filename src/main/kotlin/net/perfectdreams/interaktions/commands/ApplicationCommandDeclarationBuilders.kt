package net.perfectdreams.interaktions.commands

import net.perfectdreams.interaktions.commands.api.CommandMetadata
import net.perfectdreams.interaktions.commands.api.MetadataKey

import net.perfectdreams.interaktions.locale.api.LocalizableText
import java.util.UUID
import net.perfectdreams.i18nhelper.core.keydata.StringI18nData
import net.dv8tion.jda.api.Permission
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions
import net.dv8tion.jda.api.interactions.InteractionContextType
import net.dv8tion.jda.api.interactions.IntegrationType
import net.perfectdreams.interaktions.locale.api.plain
import net.perfectdreams.interaktions.locale.api.localized

// ===[ SLASH COMMANDS ]===
public fun slashCommand(name: LocalizableText, description: LocalizableText, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)): SlashCommandDeclarationBuilder = SlashCommandDeclarationBuilder(
    name,
    description,
    uniqueId
).apply(block)

public fun slashCommand(name: String, description: String, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)): SlashCommandDeclarationBuilder =
    slashCommand(name.plain(), description.plain(), uniqueId, block)
    
public fun slashCommand(name: StringI18nData, description: StringI18nData, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)): SlashCommandDeclarationBuilder =
    slashCommand(name.localized(), description.localized(), uniqueId, block)

@InteraKTionsUnleashedDsl
public class SlashCommandDeclarationBuilder(
    public val name: LocalizableText,
    public val description: LocalizableText,
    public val uniqueId: UUID
) {
    public constructor(name: String, description: String, uniqueId: UUID) : this(name.plain(), description.plain(), uniqueId)
    public constructor(name: StringI18nData, description: StringI18nData, uniqueId: UUID) : this(name.localized(), description.localized(), uniqueId)
    
    public var executor: SlashCommandExecutor? = null
    public var botPermissions: Set<Permission>? = null
    public var defaultMemberPermissions: DefaultMemberPermissions? = null
    public var enableLegacyMessageSupport: Boolean = false
    public var alternativeLegacyLabels: MutableList<String> = mutableListOf<String>()
    public var alternativeLegacyAbsoluteCommandPaths: MutableList<String> = mutableListOf<String>()
    public val subcommands: MutableList<SlashCommandDeclarationBuilder> = mutableListOf<SlashCommandDeclarationBuilder>()
    public val subcommandGroups: MutableList<SlashCommandGroupDeclarationBuilder> = mutableListOf<SlashCommandGroupDeclarationBuilder>()
    public var integrationTypes: List<IntegrationType> = listOf(IntegrationType.GUILD_INSTALL)
    public var interactionContexts: List<InteractionContextType> = listOf(InteractionContextType.GUILD, InteractionContextType.BOT_DM, InteractionContextType.PRIVATE_CHANNEL)
    public var metadata: CommandMetadata = CommandMetadata.EMPTY

    /**
     * Attaches [value] to this command under [key], read it later with `declaration.metadata[key]`
     */
    public fun <T> metadata(key: MetadataKey<T>, value: T) {
        metadata = metadata.with(key, value)
    }

    public fun subcommand(name: String, description: String, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)): Unit =
        subcommand(name.plain(), description.plain(), uniqueId, block)
        
    public fun subcommand(name: StringI18nData, description: StringI18nData, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)): Unit =
        subcommand(name.localized(), description.localized(), uniqueId, block)

    public fun subcommand(name: LocalizableText, description: LocalizableText, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)) {
        subcommands.add(
            SlashCommandDeclarationBuilder(
                name,
                description,
                uniqueId
            ).apply {
                this.integrationTypes = this@SlashCommandDeclarationBuilder.integrationTypes
                this.interactionContexts = this@SlashCommandDeclarationBuilder.interactionContexts
            }.apply(block)
        )
    }
    
    public fun subcommandGroup(name: String, description: String, block: SlashCommandGroupDeclarationBuilder.() -> (Unit)): Unit =
        subcommandGroup(name.plain(), description.plain(), block)
        
    public fun subcommandGroup(name: StringI18nData, description: StringI18nData, block: SlashCommandGroupDeclarationBuilder.() -> (Unit)): Unit =
        subcommandGroup(name.localized(), description.localized(), block)

    public fun subcommandGroup(name: LocalizableText, description: LocalizableText, block: SlashCommandGroupDeclarationBuilder.() -> (Unit)) {
        subcommandGroups.add(
            SlashCommandGroupDeclarationBuilder(
                name,
                description,
                integrationTypes,
                interactionContexts
            ).apply(block)
        )
    }

    public fun build(enableLegacyMessageSupport: Boolean): SlashCommandDeclaration {
        return SlashCommandDeclaration(
            name,
            description,
            uniqueId,
            botPermissions ?: emptySet(),
            defaultMemberPermissions,
            enableLegacyMessageSupport,
            alternativeLegacyLabels,
            alternativeLegacyAbsoluteCommandPaths,
            integrationTypes,
            interactionContexts,
            executor,
            subcommands.map { it.build(enableLegacyMessageSupport) },
            subcommandGroups.map { it.build(enableLegacyMessageSupport) },
            metadata
        )
    }
}

@InteraKTionsUnleashedDsl
public class SlashCommandGroupDeclarationBuilder(
    public val name: LocalizableText,
    public val description: LocalizableText,
    private val integrationTypes: List<IntegrationType>,
    private val interactionContexts: List<InteractionContextType>
) {
    public constructor(name: String, description: String, integrationTypes: List<IntegrationType>, interactionContexts: List<InteractionContextType>) : this(
        name.plain(),
        description.plain(),
        integrationTypes,
        interactionContexts
    )
    
    public constructor(name: StringI18nData, description: StringI18nData, integrationTypes: List<IntegrationType>, interactionContexts: List<InteractionContextType>) : this(
        name.localized(),
        description.localized(),
        integrationTypes,
        interactionContexts
    )
    
    // Groups can't have executors!
    public val subcommands: MutableList<SlashCommandDeclarationBuilder> = mutableListOf<SlashCommandDeclarationBuilder>()
    public var alternativeLegacyLabels: MutableList<String> = mutableListOf<String>()
    
    public fun subcommand(name: String, description: String, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)): Unit =
        subcommand(name.plain(), description.plain(), uniqueId, block)
        
    public fun subcommand(name: StringI18nData, description: StringI18nData, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)): Unit =
        subcommand(name.localized(), description.localized(), uniqueId, block)

    public fun subcommand(name: LocalizableText, description: LocalizableText, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)) {
        subcommands += SlashCommandDeclarationBuilder(
            name,
            description,
            uniqueId
        ).apply {
            this.integrationTypes = this@SlashCommandGroupDeclarationBuilder.integrationTypes
            this.interactionContexts = this@SlashCommandGroupDeclarationBuilder.interactionContexts
        }.apply(block)
    }

    public fun build(enableLegacyMessageSupport: Boolean): SlashCommandGroupDeclaration {
        return SlashCommandGroupDeclaration(
            name,
            description,
            alternativeLegacyLabels,
            subcommands.map { it.build(enableLegacyMessageSupport) }
        )
    }
}

// ===[ USER COMMANDS ]===
public fun userCommand(name: LocalizableText, uniqueId: UUID, executor: UserCommandExecutor, block: UserCommandDeclarationBuilder.() -> (Unit) = {}): UserCommandDeclarationBuilder = UserCommandDeclarationBuilder(name, uniqueId, executor)
    .apply(block)
    
public fun userCommand(name: String, uniqueId: UUID, executor: UserCommandExecutor, block: UserCommandDeclarationBuilder.() -> (Unit) = {}): UserCommandDeclarationBuilder =
    userCommand(name.plain(), uniqueId, executor, block)
    
public fun userCommand(name: StringI18nData, uniqueId: UUID, executor: UserCommandExecutor, block: UserCommandDeclarationBuilder.() -> (Unit) = {}): UserCommandDeclarationBuilder =
    userCommand(name.localized(), uniqueId, executor, block)

@InteraKTionsUnleashedDsl
public class UserCommandDeclarationBuilder(
    public val name: LocalizableText,
    public val uniqueId: UUID,
    public val executor: UserCommandExecutor,
) {
    public constructor(name: String, uniqueId: String, executor: UserCommandExecutor) : this(
        name.plain(),
        UUID.fromString(uniqueId),
        executor
    )
    
    public constructor(name: StringI18nData, uniqueId: String, executor: UserCommandExecutor) : this(
        name.localized(),
        UUID.fromString(uniqueId),
        executor
    )
    
    public var defaultMemberPermissions: DefaultMemberPermissions? = null
    public var integrationTypes: List<IntegrationType> = listOf(IntegrationType.GUILD_INSTALL)
    public var interactionContexts: List<InteractionContextType> = listOf(InteractionContextType.GUILD, InteractionContextType.BOT_DM, InteractionContextType.PRIVATE_CHANNEL)
    public var metadata: CommandMetadata = CommandMetadata.EMPTY

    /**
     * Attaches [value] to this command under [key], read it later with `declaration.metadata[key]`
     */
    public fun <T> metadata(key: MetadataKey<T>, value: T) {
        metadata = metadata.with(key, value)
    }

    public fun build(): UserCommandDeclaration {
        return UserCommandDeclaration(
            name,
            uniqueId,
            defaultMemberPermissions,
            integrationTypes,
            interactionContexts,
            executor,
            metadata
        )
    }
}

// ===[ MESSAGE COMMANDS ]===
public fun messageCommand(name: LocalizableText, uniqueId: UUID, executor: MessageCommandExecutor, block: MessageCommandDeclarationBuilder.() -> (Unit) = {}): MessageCommandDeclarationBuilder = MessageCommandDeclarationBuilder(name, uniqueId, executor)
    .apply(block)
    
public fun messageCommand(name: String, uniqueId: UUID, executor: MessageCommandExecutor, block: MessageCommandDeclarationBuilder.() -> (Unit) = {}): MessageCommandDeclarationBuilder =
    messageCommand(name.plain(), uniqueId, executor, block)
    
public fun messageCommand(name: StringI18nData, uniqueId: UUID, executor: MessageCommandExecutor, block: MessageCommandDeclarationBuilder.() -> (Unit) = {}): MessageCommandDeclarationBuilder =
    messageCommand(name.localized(), uniqueId, executor, block)

@InteraKTionsUnleashedDsl
public class MessageCommandDeclarationBuilder(
    public val name: LocalizableText,
    public val uniqueId: UUID,
    public val executor: MessageCommandExecutor
) {
    public constructor(name: String, uniqueId: UUID, executor: MessageCommandExecutor) : this(
        name.plain(),
        uniqueId,
        executor
    )
    
    public constructor(name: StringI18nData, uniqueId: UUID, executor: MessageCommandExecutor) : this(
        name.localized(),
        uniqueId,
        executor
    )
    
    public var defaultMemberPermissions: DefaultMemberPermissions? = null
    public var integrationTypes: List<IntegrationType> = listOf(IntegrationType.GUILD_INSTALL)
    public var interactionContexts: List<InteractionContextType> = listOf(InteractionContextType.GUILD, InteractionContextType.BOT_DM, InteractionContextType.PRIVATE_CHANNEL)
    public var metadata: CommandMetadata = CommandMetadata.EMPTY

    /**
     * Attaches [value] to this command under [key], read it later with `declaration.metadata[key]`
     */
    public fun <T> metadata(key: MetadataKey<T>, value: T) {
        metadata = metadata.with(key, value)
    }

    public fun build(): MessageCommandDeclaration {
        return MessageCommandDeclaration(
            name,
            uniqueId,
            defaultMemberPermissions,
            integrationTypes,
            interactionContexts,
            executor,
            metadata
        )
    }
}