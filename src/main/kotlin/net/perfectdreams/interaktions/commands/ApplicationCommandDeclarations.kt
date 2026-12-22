package net.perfectdreams.interaktions.commands

import net.perfectdreams.i18nhelper.core.keydata.StringI18nData
import net.dv8tion.jda.api.interactions.IntegrationType
import net.dv8tion.jda.api.interactions.InteractionContextType
import java.util.UUID
import net.dv8tion.jda.api.Permission
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions
import net.perfectdreams.interaktions.locale.api.plain
import net.perfectdreams.interaktions.locale.api.LocalizableText
import net.perfectdreams.interaktions.commands.api.CommandMetadata
import net.perfectdreams.interaktions.locale.api.localized

public sealed class ExecutableApplicationCommandDeclaration {
    public abstract val name: LocalizableText
    public abstract val uniqueId: UUID
    public abstract val integrationTypes: List<IntegrationType>
    public abstract val interactionContexts: List<InteractionContextType>
    public abstract val metadata: CommandMetadata
}

public data class SlashCommandDeclaration(
    override val name: LocalizableText,
    val description: LocalizableText,
    override val uniqueId: UUID,
    val botPermissions: Set<Permission>,
    val defaultMemberPermissions: DefaultMemberPermissions?,
    val enableLegacyMessageSupport: Boolean,
    val alternativeLegacyLabels: List<String>,
    val alternativeLegacyAbsoluteCommandPaths: List<String>,
    override val integrationTypes: List<IntegrationType>,
    override val interactionContexts: List<InteractionContextType>,
    val executor: SlashCommandExecutor?,
    val subcommands: List<SlashCommandDeclaration>,
    val subcommandGroups: List<SlashCommandGroupDeclaration>,
    override val metadata: CommandMetadata = CommandMetadata.EMPTY
) : ExecutableApplicationCommandDeclaration() {
    public constructor(
        name: String, 
        description: String, 
        uniqueId: UUID, 
        botPermissions: Set<Permission>,
        defaultMemberPermissions: DefaultMemberPermissions,
        enableLegacyMessageSupport: Boolean,
        alternativeLegacyLabels: List<String>,
        alternativeLegacyAbsoluteCommandPaths: List<String>,
        integrationTypes: List<IntegrationType>,
        interactionContexts: List<InteractionContextType>,
        executor: SlashCommandExecutor?,
        subcommands: List<SlashCommandDeclaration>,
        subcommandGroups: List<SlashCommandGroupDeclaration>,
        metadata: CommandMetadata = CommandMetadata.EMPTY
    ) : this(
        name.plain(), 
        description.plain(), 
        uniqueId,
        botPermissions,
        defaultMemberPermissions, 
        enableLegacyMessageSupport, 
        alternativeLegacyLabels, 
        alternativeLegacyAbsoluteCommandPaths,
        integrationTypes,
        interactionContexts,
        executor,
        subcommands,
        subcommandGroups,
        metadata
    )
    
    public constructor(
        name: StringI18nData,
        description: StringI18nData,
        uniqueId: UUID, 
        botPermissions: Set<Permission>,
        defaultMemberPermissions: DefaultMemberPermissions,
        enableLegacyMessageSupport: Boolean,
        alternativeLegacyLabels: List<String>,
        alternativeLegacyAbsoluteCommandPaths: List<String>,
        integrationTypes: List<IntegrationType>,
        interactionContexts: List<InteractionContextType>,
        executor: SlashCommandExecutor?,
        subcommands: List<SlashCommandDeclaration>,
        subcommandGroups: List<SlashCommandGroupDeclaration>,
        metadata: CommandMetadata = CommandMetadata.EMPTY
    ) : this(
        name.localized(), 
        description.localized(), 
        uniqueId,
        botPermissions,
        defaultMemberPermissions, 
        enableLegacyMessageSupport, 
        alternativeLegacyLabels, 
        alternativeLegacyAbsoluteCommandPaths,
        integrationTypes,
        interactionContexts,
        executor,
        subcommands,
        subcommandGroups,
        metadata
    )
}

public data class SlashCommandGroupDeclaration(
    val name: LocalizableText,
    val description: LocalizableText,
    val alternativeLegacyLabels: List<String>,
    val subcommands: List<SlashCommandDeclaration>
) {
    public constructor(
        name: String,
        description: String,
        alternativeLegacyLabels: List<String>,
        subcommands: List<SlashCommandDeclaration>
    ) : this(name.plain(), description.plain(), alternativeLegacyLabels, subcommands)
    
    public constructor(
        name: StringI18nData,
        description: StringI18nData,
        alternativeLegacyLabels: List<String>,
        subcommands: List<SlashCommandDeclaration>
    ) : this(name.localized(), description.localized(), alternativeLegacyLabels, subcommands)
}

public data class UserCommandDeclaration(
    override val name: LocalizableText,
    override val uniqueId: UUID,
    val defaultMemberPermissions: DefaultMemberPermissions?,
    override val integrationTypes: List<IntegrationType>,
    override val interactionContexts: List<InteractionContextType>,
    val executor: UserCommandExecutor?,
    override val metadata: CommandMetadata = CommandMetadata.EMPTY
) : ExecutableApplicationCommandDeclaration() {
    public constructor(
        name: String,
        uniqueId: UUID,
        defaultMemberPermissions: DefaultMemberPermissions?,
        integrationTypes: List<IntegrationType>,
        interactionContexts: List<InteractionContextType>,
        executor: UserCommandExecutor?,
        metadata: CommandMetadata = CommandMetadata.EMPTY
    ) : this(name.plain(), uniqueId, defaultMemberPermissions, integrationTypes, interactionContexts, executor, metadata)
    
    public constructor(
        name: StringI18nData,
        uniqueId: UUID,
        defaultMemberPermissions: DefaultMemberPermissions?,
        integrationTypes: List<IntegrationType>,
        interactionContexts: List<InteractionContextType>,
        executor: UserCommandExecutor?,
        metadata: CommandMetadata = CommandMetadata.EMPTY
    ) : this(name.localized(), uniqueId, defaultMemberPermissions, integrationTypes, interactionContexts, executor, metadata)
}

public data class MessageCommandDeclaration(
    override val name: LocalizableText,
    override val uniqueId: UUID,
    val defaultMemberPermissions: DefaultMemberPermissions?,
    override val integrationTypes: List<IntegrationType>,
    override val interactionContexts: List<InteractionContextType>,
    val executor: MessageCommandExecutor?,
    override val metadata: CommandMetadata = CommandMetadata.EMPTY
) : ExecutableApplicationCommandDeclaration() {
    public constructor(
        name: String,
        uniqueId: UUID,
        defaultMemberPermissions: DefaultMemberPermissions?,
        integrationTypes: List<IntegrationType>,
        interactionContexts: List<InteractionContextType>,
        executor: MessageCommandExecutor?,
        metadata: CommandMetadata = CommandMetadata.EMPTY
    ) : this(name.plain(), uniqueId, defaultMemberPermissions, integrationTypes, interactionContexts, executor, metadata)
    
    public constructor(
        name: StringI18nData,
        uniqueId: UUID,
        defaultMemberPermissions: DefaultMemberPermissions?,
        integrationTypes: List<IntegrationType>,
        interactionContexts: List<InteractionContextType>,
        executor: MessageCommandExecutor?,
        metadata: CommandMetadata = CommandMetadata.EMPTY
    ) : this(name.localized(), uniqueId, defaultMemberPermissions, integrationTypes, interactionContexts, executor, metadata)
}
