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
fun slashCommand(name: LocalizableText, description: LocalizableText, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)) = SlashCommandDeclarationBuilder(
    name,
    description,
    uniqueId
).apply(block)

fun slashCommand(name: String, description: String, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)) =
    slashCommand(name.plain(), description.plain(), uniqueId, block)
    
fun slashCommand(name: StringI18nData, description: StringI18nData, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)) =
    slashCommand(name.localized(), description.localized(), uniqueId, block)

@InteraKTionsUnleashedDsl
class SlashCommandDeclarationBuilder(
    val name: LocalizableText,
    val description: LocalizableText,
    val uniqueId: UUID
) {
    constructor(name: String, description: String, uniqueId: UUID) : this(name.plain(), description.plain(), uniqueId)
    constructor(name: StringI18nData, description: StringI18nData, uniqueId: UUID) : this(name.localized(), description.localized(), uniqueId)
    
    var executor: SlashCommandExecutor? = null
    var botPermissions: Set<Permission>? = null
    var defaultMemberPermissions: DefaultMemberPermissions? = null
    var enableLegacyMessageSupport = false
    var alternativeLegacyLabels = mutableListOf<String>()
    var alternativeLegacyAbsoluteCommandPaths = mutableListOf<String>()
    val subcommands = mutableListOf<SlashCommandDeclarationBuilder>()
    val subcommandGroups = mutableListOf<SlashCommandGroupDeclarationBuilder>()
    var integrationTypes = listOf(IntegrationType.GUILD_INSTALL)
    var interactionContexts = listOf(InteractionContextType.GUILD, InteractionContextType.BOT_DM, InteractionContextType.PRIVATE_CHANNEL)
    var metadata = CommandMetadata.EMPTY

    /**
     * Attaches [value] to this command under [key], read it later with `declaration.metadata[key]`
     */
    fun <T> metadata(key: MetadataKey<T>, value: T) {
        metadata = metadata.with(key, value)
    }

    fun subcommand(name: String, description: String, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)) =
        subcommand(name.plain(), description.plain(), uniqueId, block)
        
    fun subcommand(name: StringI18nData, description: StringI18nData, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)) =
        subcommand(name.localized(), description.localized(), uniqueId, block)

    fun subcommand(name: LocalizableText, description: LocalizableText, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)) {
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
    
    fun subcommandGroup(name: String, description: String, block: SlashCommandGroupDeclarationBuilder.() -> (Unit)) =
        subcommandGroup(name.plain(), description.plain(), block)
        
    fun subcommandGroup(name: StringI18nData, description: StringI18nData, block: SlashCommandGroupDeclarationBuilder.() -> (Unit)) =
        subcommandGroup(name.localized(), description.localized(), block)

    fun subcommandGroup(name: LocalizableText, description: LocalizableText, block: SlashCommandGroupDeclarationBuilder.() -> (Unit)) {
        subcommandGroups.add(
            SlashCommandGroupDeclarationBuilder(
                name,
                description,
                integrationTypes,
                interactionContexts
            ).apply(block)
        )
    }

    fun build(enableLegacyMessageSupport: Boolean): SlashCommandDeclaration {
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
class SlashCommandGroupDeclarationBuilder(
    val name: LocalizableText,
    val description: LocalizableText,
    private val integrationTypes: List<IntegrationType>,
    private val interactionContexts: List<InteractionContextType>
) {
    constructor(name: String, description: String, integrationTypes: List<IntegrationType>, interactionContexts: List<InteractionContextType>) : this(
        name.plain(),
        description.plain(),
        integrationTypes,
        interactionContexts
    )
    
    constructor(name: StringI18nData, description: StringI18nData, integrationTypes: List<IntegrationType>, interactionContexts: List<InteractionContextType>) : this(
        name.localized(),
        description.localized(),
        integrationTypes,
        interactionContexts
    )
    
    // Groups can't have executors!
    val subcommands = mutableListOf<SlashCommandDeclarationBuilder>()
    var alternativeLegacyLabels = mutableListOf<String>()
    
    fun subcommand(name: String, description: String, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)) =
        subcommand(name.plain(), description.plain(), uniqueId, block)
        
    fun subcommand(name: StringI18nData, description: StringI18nData, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)) =
        subcommand(name.localized(), description.localized(), uniqueId, block)

    fun subcommand(name: LocalizableText, description: LocalizableText, uniqueId: UUID, block: SlashCommandDeclarationBuilder.() -> (Unit)) {
        subcommands += SlashCommandDeclarationBuilder(
            name,
            description,
            uniqueId
        ).apply {
            this.integrationTypes = this@SlashCommandGroupDeclarationBuilder.integrationTypes
            this.interactionContexts = this@SlashCommandGroupDeclarationBuilder.interactionContexts
        }.apply(block)
    }

    fun build(enableLegacyMessageSupport: Boolean): SlashCommandGroupDeclaration {
        return SlashCommandGroupDeclaration(
            name,
            description,
            alternativeLegacyLabels,
            subcommands.map { it.build(enableLegacyMessageSupport) }
        )
    }
}

// ===[ USER COMMANDS ]===
fun userCommand(name: LocalizableText, uniqueId: UUID, executor: UserCommandExecutor, block: UserCommandDeclarationBuilder.() -> (Unit) = {}) = UserCommandDeclarationBuilder(name, uniqueId, executor)
    .apply(block)
    
fun userCommand(name: String, uniqueId: UUID, executor: UserCommandExecutor, block: UserCommandDeclarationBuilder.() -> (Unit) = {}) =
    userCommand(name.plain(), uniqueId, executor, block)
    
fun userCommand(name: StringI18nData, uniqueId: UUID, executor: UserCommandExecutor, block: UserCommandDeclarationBuilder.() -> (Unit) = {}) =
    userCommand(name.localized(), uniqueId, executor, block)

@InteraKTionsUnleashedDsl
class UserCommandDeclarationBuilder(
    val name: LocalizableText,
    val uniqueId: UUID,
    val executor: UserCommandExecutor,
) {
    constructor(name: String, uniqueId: String, executor: UserCommandExecutor) : this(
        name.plain(),
        UUID.fromString(uniqueId),
        executor
    )
    
    constructor(name: StringI18nData, uniqueId: String, executor: UserCommandExecutor) : this(
        name.localized(),
        UUID.fromString(uniqueId),
        executor
    )
    
    var defaultMemberPermissions: DefaultMemberPermissions? = null
    var integrationTypes = listOf(IntegrationType.GUILD_INSTALL)
    var interactionContexts = listOf(InteractionContextType.GUILD, InteractionContextType.BOT_DM, InteractionContextType.PRIVATE_CHANNEL)
    var metadata = CommandMetadata.EMPTY

    /**
     * Attaches [value] to this command under [key], read it later with `declaration.metadata[key]`
     */
    fun <T> metadata(key: MetadataKey<T>, value: T) {
        metadata = metadata.with(key, value)
    }

    fun build(): UserCommandDeclaration {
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
fun messageCommand(name: LocalizableText, uniqueId: UUID, executor: MessageCommandExecutor, block: MessageCommandDeclarationBuilder.() -> (Unit) = {}) = MessageCommandDeclarationBuilder(name, uniqueId, executor)
    .apply(block)
    
fun messageCommand(name: String, uniqueId: UUID, executor: MessageCommandExecutor, block: MessageCommandDeclarationBuilder.() -> (Unit) = {}) =
    messageCommand(name.plain(), uniqueId, executor, block)
    
fun messageCommand(name: StringI18nData, uniqueId: UUID, executor: MessageCommandExecutor, block: MessageCommandDeclarationBuilder.() -> (Unit) = {}) =
    messageCommand(name.localized(), uniqueId, executor, block)

@InteraKTionsUnleashedDsl
class MessageCommandDeclarationBuilder(
    val name: LocalizableText,
    val uniqueId: UUID,
    val executor: MessageCommandExecutor
) {
    constructor(name: String, uniqueId: UUID, executor: MessageCommandExecutor) : this(
        name.plain(),
        uniqueId,
        executor
    )
    
    constructor(name: StringI18nData, uniqueId: UUID, executor: MessageCommandExecutor) : this(
        name.localized(),
        uniqueId,
        executor
    )
    
    var defaultMemberPermissions: DefaultMemberPermissions? = null
    var integrationTypes = listOf(IntegrationType.GUILD_INSTALL)
    var interactionContexts = listOf(InteractionContextType.GUILD, InteractionContextType.BOT_DM, InteractionContextType.PRIVATE_CHANNEL)
    var metadata = CommandMetadata.EMPTY

    /**
     * Attaches [value] to this command under [key], read it later with `declaration.metadata[key]`
     */
    fun <T> metadata(key: MetadataKey<T>, value: T) {
        metadata = metadata.with(key, value)
    }

    fun build(): MessageCommandDeclaration {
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