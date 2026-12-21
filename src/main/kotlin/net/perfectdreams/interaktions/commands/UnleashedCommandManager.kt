package net.perfectdreams.interaktions.commands

import net.perfectdreams.interaktions.InteraKTions
import net.perfectdreams.interaktions.locale.LanguageManager
import net.perfectdreams.harmony.logging.HarmonyLoggerFactory
import net.dv8tion.jda.api.interactions.DiscordLocale
import net.perfectdreams.i18nhelper.core.I18nContext
import java.util.Locale
import net.perfectdreams.interaktions.utils.I18nContextUtils
import net.dv8tion.jda.api.interactions.IntegrationType
import net.dv8tion.jda.api.interactions.InteractionContextType
import net.dv8tion.jda.api.interactions.commands.Command
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions
import net.dv8tion.jda.api.interactions.commands.OptionType
import net.dv8tion.jda.api.interactions.commands.build.CommandData
import net.dv8tion.jda.api.interactions.commands.build.Commands
import net.dv8tion.jda.api.interactions.commands.build.OptionData
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData
import net.dv8tion.jda.api.interactions.commands.build.SubcommandGroupData
import net.perfectdreams.interaktions.commands.options.AttachmentDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.BooleanDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.ChannelDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.DiscordOptionReference
import net.perfectdreams.interaktions.commands.options.ImageReferenceDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.ImageReferenceOrAttachmentDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.LongDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.NumberDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.RoleDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.StringDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.UserDiscordOptionReference
import net.perfectdreams.interaktions.locale.api.LocalizableText

class UnleashedCommandManager(
    val interaktions: InteraKTions,
    val languageManager: LanguageManager
) {
    companion object {
        private val logger by HarmonyLoggerFactory.logger {}
    }
    
    val slashCommands = mutableListOf<SlashCommandDeclaration>()
    val userCommands = mutableListOf<UserCommandDeclaration>()
    val messageCommands = mutableListOf<MessageCommandDeclaration>()
    val applicationCommands: List<ExecutableApplicationCommandDeclaration>
        get() = slashCommands + userCommands + messageCommands
        
    // Use English as the default name and description localizations
    // This is useful because Discord autocompletes the default string + the current Discord locale localization string
    val slashCommandDefaultI18nContext = languageManager.getI18nContextById("en")
    
    private var slashCommandPathToDeclarations = mutableMapOf<String, CommandDeclarationPair>()
    private var userCommandPathToDeclarations = mutableMapOf<String, UserCommandDeclaration>()
    private var messageCommandPathToDeclarations = mutableMapOf<String, MessageCommandDeclaration>()
    var legacyCommandPathToDeclarations = mutableMapOf<String, CommandDeclarationPair>()

    /**
     * How many words the longest legacy command path has, used to limit how many arguments are tried as a path
     */
    var maxLegacyPathDepth = 0
        private set
    
    fun register(declaration: SlashCommandDeclarationWrapper) {
        // The base command dictates if legacy message support is enabled or not
        val builtDeclaration = declaration.command().build(declaration.command().enableLegacyMessageSupport)

        if (builtDeclaration.enableLegacyMessageSupport) {
            // Validate if all executors inherit LorittaLegacyMessageCommandExecutor
            val executors = mutableListOf<Any>()
            if (builtDeclaration.executor != null)
                executors += builtDeclaration.executor

            for (subcommand in builtDeclaration.subcommands) {
                if (subcommand.defaultMemberPermissions != null)
                    error("Subcommands cannot have defaultMemberPermissions!")

                if (subcommand.executor != null)
                    executors += subcommand.executor
            }

            for (subcommandGroup in builtDeclaration.subcommandGroups) {
                for (subcommand in subcommandGroup.subcommands) {
                    if (subcommand.defaultMemberPermissions != null)
                        error("Subcommands cannot have defaultMemberPermissions!")

                    if (subcommand.executor != null)
                        executors += subcommand.executor
                }
            }

            for (executor in executors) {
                if (executor !is LegacyMessageCommandExecutor)
                    error("${executor::class.simpleName} does not inherit LorittaLegacyMessageCommandExecutor, but enable legacy message support is enabled!")
            }
        }

        slashCommands += builtDeclaration
        registerSlashCommandPaths(builtDeclaration)
        if (builtDeclaration.enableLegacyMessageSupport)
            registerLegacyCommandPaths(builtDeclaration)
    }

    fun register(declaration: UserCommandDeclarationWrapper) {
        val builtDeclaration = declaration.command().build()
        userCommands += builtDeclaration
        userCommandPathToDeclarations[builtDeclaration.name.resolve(slashCommandDefaultI18nContext)] = builtDeclaration
    }

    fun register(declaration: MessageCommandDeclarationWrapper) {
        val builtDeclaration = declaration.command().build()
        messageCommands += builtDeclaration
        messageCommandPathToDeclarations[builtDeclaration.name.resolve(slashCommandDefaultI18nContext)] = builtDeclaration
    }

    /**
     * Finds a slash command by its full command name, as provided by JDA's `fullCommandName` (example: "user avatar view")
     */
    fun findSlashCommandByFullCommandName(fullCommandName: String) = slashCommandPathToDeclarations[fullCommandName]

    fun findUserCommandByFullCommandName(fullCommandName: String) = userCommandPathToDeclarations[fullCommandName]

    fun findMessageCommandByFullCommandName(fullCommandName: String) = messageCommandPathToDeclarations[fullCommandName]

    /**
     * Finds a legacy message command by its path (example: "user avatar"), in any loaded language or alternative label
     */
    fun findLegacyCommandByPath(path: String) = legacyCommandPathToDeclarations[path.lowercase()]

    fun convertDeclarationToJDA(declaration: SlashCommandDeclaration): SlashCommandData {
        val commandData = Commands.slash(declaration.name.toCommandName(slashCommandDefaultI18nContext), declaration.description.resolve(slashCommandDefaultI18nContext))
            .setNameLocalizations(declaration.name.toLocalizations(lowercase = true))
            .setDescriptionLocalizations(declaration.description.toLocalizations())
            .addOptions(convertOptionsToJDA(declaration.executor))
            .addSubcommands(declaration.subcommands.map { convertSubcommandToJDA(it) })
            .addSubcommandGroups(
                declaration.subcommandGroups.map { group ->
                    SubcommandGroupData(group.name.toCommandName(slashCommandDefaultI18nContext), group.description.resolve(slashCommandDefaultI18nContext))
                        .setNameLocalizations(group.name.toLocalizations(lowercase = true))
                        .setDescriptionLocalizations(group.description.toLocalizations())
                        .addSubcommands(group.subcommands.map { convertSubcommandToJDA(it) })
                }
            )

        commandData.applyCommonData(declaration.defaultMemberPermissions, declaration.integrationTypes, declaration.interactionContexts)
        return commandData
    }

    fun convertDeclarationToJDA(declaration: UserCommandDeclaration): CommandData = Commands.user(declaration.name.resolve(slashCommandDefaultI18nContext))
        .setNameLocalizations(declaration.name.toLocalizations())
        .applyCommonData(declaration.defaultMemberPermissions, declaration.integrationTypes, declaration.interactionContexts)

    fun convertDeclarationToJDA(declaration: MessageCommandDeclaration): CommandData = Commands.message(declaration.name.resolve(slashCommandDefaultI18nContext))
        .setNameLocalizations(declaration.name.toLocalizations())
        .applyCommonData(declaration.defaultMemberPermissions, declaration.integrationTypes, declaration.interactionContexts)

    private fun CommandData.applyCommonData(
        defaultMemberPermissions: DefaultMemberPermissions?,
        integrationTypes: List<IntegrationType>,
        interactionContexts: List<InteractionContextType>
    ): CommandData {
        if (defaultMemberPermissions != null)
            setDefaultPermissions(defaultMemberPermissions)
        // JDA rejects empty collections, keep Discord's defaults in that case
        if (integrationTypes.isNotEmpty())
            setIntegrationTypes(integrationTypes)
        if (interactionContexts.isNotEmpty())
            setContexts(interactionContexts)
        return this
    }

    private fun convertSubcommandToJDA(declaration: SlashCommandDeclaration) = SubcommandData(declaration.name.toCommandName(slashCommandDefaultI18nContext), declaration.description.resolve(slashCommandDefaultI18nContext))
        .setNameLocalizations(declaration.name.toLocalizations(lowercase = true))
        .setDescriptionLocalizations(declaration.description.toLocalizations())
        .addOptions(convertOptionsToJDA(declaration.executor))

    private fun convertOptionsToJDA(executor: SlashCommandExecutor?): List<OptionData> {
        if (executor == null)
            return emptyList()

        return executor.options.registeredOptions.flatMap { option ->
            when (option) {
                is DiscordOptionReference -> listOf(convertOptionToJDA(option))
                is ImageReferenceDiscordOptionReference -> listOf(
                    OptionData(OptionType.STRING, option.name, "User, URL or emoji", true)
                )
                // Must match the option names read by SlashCommandArgumentsSource
                is ImageReferenceOrAttachmentDiscordOptionReference -> listOf(
                    OptionData(OptionType.STRING, "${option.name}_data", "User, URL or emoji", false),
                    OptionData(OptionType.ATTACHMENT, "${option.name}_attachment", "Image attachment", false)
                )
            }
        }
    }

    private fun convertOptionToJDA(option: DiscordOptionReference<*>): OptionData {
        val type = when (option) {
            is StringDiscordOptionReference -> OptionType.STRING
            is BooleanDiscordOptionReference -> OptionType.BOOLEAN
            is LongDiscordOptionReference -> OptionType.INTEGER
            is NumberDiscordOptionReference -> OptionType.NUMBER
            is ChannelDiscordOptionReference -> OptionType.CHANNEL
            is RoleDiscordOptionReference -> OptionType.ROLE
            is UserDiscordOptionReference -> OptionType.USER
            is AttachmentDiscordOptionReference -> OptionType.ATTACHMENT
        }

        val optionData = OptionData(type, option.name, option.description.resolve(slashCommandDefaultI18nContext), option.required)
            .setDescriptionLocalizations(option.description.toLocalizations())

        when (option) {
            is StringDiscordOptionReference -> {
                if (option.range != null)
                    optionData.setRequiredLength(option.range.first, option.range.last)
                optionData.setAutoComplete(option.autocompleteExecutor != null)
                optionData.addChoices(
                    option.choices.map {
                        when (it) {
                            is StringDiscordOptionReference.Choice.LocalizedChoice -> Command.Choice(it.name.resolve(slashCommandDefaultI18nContext), it.value)
                                .setNameLocalizations(it.name.toLocalizations())
                        }
                    }
                )
            }
            is LongDiscordOptionReference -> {
                if (option.requiredRange != null)
                    optionData.setRequiredRange(option.requiredRange.first, option.requiredRange.last)
                optionData.setAutoComplete(option.autocompleteExecutor != null)
            }
            is NumberDiscordOptionReference -> {
                if (option.requiredRange != null)
                    optionData.setRequiredRange(option.requiredRange.start, option.requiredRange.endInclusive)
                optionData.setAutoComplete(option.autocompleteExecutor != null)
            }
            else -> {}
        }

        return optionData
    }

    private fun registerSlashCommandPaths(root: SlashCommandDeclaration) {
        val rootName = root.name.toCommandName(slashCommandDefaultI18nContext)
        slashCommandPathToDeclarations[rootName] = CommandDeclarationPair(root, root)

        for (subcommand in root.subcommands)
            slashCommandPathToDeclarations["$rootName ${subcommand.name.toCommandName(slashCommandDefaultI18nContext)}"] = CommandDeclarationPair(root, subcommand)

        for (group in root.subcommandGroups) {
            val groupName = group.name.toCommandName(slashCommandDefaultI18nContext)
            for (subcommand in group.subcommands)
                slashCommandPathToDeclarations["$rootName $groupName ${subcommand.name.toCommandName(slashCommandDefaultI18nContext)}"] = CommandDeclarationPair(root, subcommand)
        }
    }

    private fun registerLegacyCommandPaths(root: SlashCommandDeclaration) {
        // Every loaded language label plus the alternative labels
        fun labelsOf(name: LocalizableText, alternativeLabels: List<String>) = (languageManager.languageContexts.values.map { name.toCommandName(it) } + alternativeLabels.map { it.lowercase() }).distinct()

        fun put(path: String, declaration: SlashCommandDeclaration) {
            legacyCommandPathToDeclarations[path] = CommandDeclarationPair(root, declaration)
            maxLegacyPathDepth = maxOf(maxLegacyPathDepth, path.split(" ").size)
        }

        for (rootLabel in labelsOf(root.name, root.alternativeLegacyLabels)) {
            put(rootLabel, root)

            for (subcommand in root.subcommands)
                for (subcommandLabel in labelsOf(subcommand.name, subcommand.alternativeLegacyLabels))
                    put("$rootLabel $subcommandLabel", subcommand)

            for (group in root.subcommandGroups)
                for (groupLabel in labelsOf(group.name, group.alternativeLegacyLabels))
                    for (subcommand in group.subcommands)
                        for (subcommandLabel in labelsOf(subcommand.name, subcommand.alternativeLegacyLabels))
                            put("$rootLabel $groupLabel $subcommandLabel", subcommand)
        }

        val allDeclarations = listOf(root) + root.subcommands + root.subcommandGroups.flatMap { it.subcommands }
        for (declaration in allDeclarations)
            for (absolutePath in declaration.alternativeLegacyAbsoluteCommandPaths)
                put(absolutePath.lowercase(), declaration)
    }

    // Discord only accepts lowercase names on slash commands, subcommands and groups
    private fun LocalizableText.toCommandName(i18nContext: I18nContext) = resolve(i18nContext).lowercase()

    // Plain texts are the same in every language, so they don't need localizations
    private fun LocalizableText.toLocalizations(lowercase: Boolean = false): Map<DiscordLocale, String> {
        if (this !is LocalizableText.Localized)
            return emptyMap()

        val localizations = mutableMapOf<DiscordLocale, String>()
        forEachI18nContextWithValidLocale { discordLocale, i18nContext ->
            val text = resolve(i18nContext)
            localizations[discordLocale] = if (lowercase) text.lowercase() else text
        }
        return localizations
    }

    /**
     * For each loop on every [I18nContext] that has a valid [DiscordLocale]
     *
     * @see [I18nContextUtils.convertLanguageIdToJDALocale]
     */
    private fun forEachI18nContextWithValidLocale(action: (DiscordLocale, I18nContext) -> (Unit)) {
        for ((languageId, i18nContext) in languageManager.languageContexts) {
            val discordLocale = I18nContextUtils.convertLanguageIdToJDALocale(languageId)
            if (discordLocale != null)
                action.invoke(discordLocale, i18nContext)
        }
    }

    private fun Map<Locale, String>.mapKeysToJDALocales() = this.mapKeys {
        val language = it.key.language
        val country = it.key.country
        var locale = language
        if (country != null)
            locale += "-$country"

        DiscordLocale.from(locale)
    }
    
    // Used for the commandPathToDeclarations
    data class CommandDeclarationPair(
        val rootDeclaration: SlashCommandDeclaration,
        val slashDeclaration: SlashCommandDeclaration
    )
}
