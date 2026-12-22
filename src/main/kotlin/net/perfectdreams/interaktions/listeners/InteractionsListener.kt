package net.perfectdreams.interaktions.listeners

import dev.minn.jda.ktx.coroutines.await
import dev.minn.jda.ktx.interactions.commands.updateCommands
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import net.dv8tion.jda.api.events.guild.GuildJoinEvent
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent
import net.dv8tion.jda.api.events.interaction.command.GenericCommandInteractionEvent
import net.dv8tion.jda.api.events.interaction.command.MessageContextInteractionEvent
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent
import net.dv8tion.jda.api.events.interaction.command.UserContextInteractionEvent
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent
import net.dv8tion.jda.api.events.interaction.component.EntitySelectInteractionEvent
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent
import net.dv8tion.jda.api.events.session.ReadyEvent
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent
import net.dv8tion.jda.api.JDA
import net.dv8tion.jda.api.entities.Guild
import net.dv8tion.jda.api.exceptions.ErrorResponseException
import net.dv8tion.jda.api.hooks.ListenerAdapter
import net.dv8tion.jda.api.interactions.DiscordLocale
import net.dv8tion.jda.api.interactions.commands.Command
import net.dv8tion.jda.api.interactions.commands.build.CommandData
import net.dv8tion.jda.api.requests.ErrorResponse
import net.perfectdreams.harmony.logging.HarmonyLoggerFactory
import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.interaktions.InteraKTions
import net.perfectdreams.interaktions.UnleashedComponentId
import net.perfectdreams.interaktions.UnleashedContext
import net.perfectdreams.interaktions.commands.ApplicationCommandContext
import net.perfectdreams.interaktions.commands.SlashCommandArguments
import net.perfectdreams.interaktions.commands.SlashCommandArgumentsSource
import java.util.concurrent.atomic.AtomicBoolean
import net.perfectdreams.interaktions.commands.autocomplete.AutocompleteContext
import net.perfectdreams.interaktions.commands.autocomplete.AutocompleteExecutor
import net.perfectdreams.interaktions.commands.options.LongDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.NumberDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.StringDiscordOptionReference
import net.perfectdreams.interaktions.components.ComponentContext
import net.perfectdreams.interaktions.exceptions.CommandException
import net.perfectdreams.interaktions.modals.ModalArguments
import net.perfectdreams.interaktions.modals.ModalContext
import net.perfectdreams.interaktions.styled
import net.perfectdreams.interaktions.utils.I18nContextUtils

internal class InteractionsListener(private val interaktions: InteraKTions) : ListenerAdapter() {
    companion object {
        private val logger by HarmonyLoggerFactory.logger {}
    }

    private val manager get() = interaktions.commandManager
    private val messages get() = interaktions.config.messages
    private val guildIds get() = interaktions.config.commands.guildIds
    private val registersGlobally get() = interaktions.config.commands.registersGlobally

    // Global commands are shared by every shard, so they are synced only once
    private val hasSyncedGlobalCommands = AtomicBoolean(false)

    override fun onReady(event: ReadyEvent) {
        interaktions.scope.launch {
            if (registersGlobally && hasSyncedGlobalCommands.compareAndSet(false, true))
                logSyncFailure("globally") { syncGlobalCommands(event.jda) }

            // Each shard only sees its own guilds
            event.jda.guilds.filter { it.idLong in guildIds }
                .forEach { guild -> logSyncFailure("on guild ${guild.idLong}") { syncGuildCommands(guild) } }
        }
    }

    // Covers guilds that were already in guildIds before adding the bot
    override fun onGuildJoin(event: GuildJoinEvent) {
        if (event.guild.idLong !in guildIds)
            return

        interaktions.scope.launch {
            logSyncFailure("on guild ${event.guild.idLong}") { syncGuildCommands(event.guild) }
        }
    }

    // A failure in one scope must not stop the others from syncing
    private suspend fun logSyncFailure(scope: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn(e) { "Something went wrong while syncing the application commands $scope!" }
        }
    }

    // Bulk overwrites replace every command of the scope, so commands removed from the bot are deleted and changed ones are updated
    private suspend fun syncGlobalCommands(jda: JDA) = updateCommands("globally") { commands ->
        jda.updateCommands {
            addCommands(*commands.toTypedArray())
        }.await()
    }

    internal suspend fun syncGuildCommands(guild: Guild) = updateCommands("on guild ${guild.idLong}") { commands ->
        guild.updateCommands {
            addCommands(*commands.toTypedArray())
        }.await()
    }

    override fun onGenericInteractionCreate(event: GenericInteractionCreateEvent) {
        interaktions.rememberUserLocale(event.user.idLong, event.userLocale)
    }

    override fun onSlashCommandInteraction(event: SlashCommandInteractionEvent) {
        interaktions.launchMessageJob(event) {
            val slashSearchResult = manager.findSlashCommandByFullCommandName(event.fullCommandName) ?: return@launchMessageJob handleUnknownCommand(event)
            val slashDeclaration = slashSearchResult.slashDeclaration
            val executor = slashDeclaration.executor ?: error("Missing executor on $slashDeclaration!")

            val i18nContext = getI18nContext(event.userLocale)
            val context = ApplicationCommandContext(interaktions, i18nContext, event, slashSearchResult.rootDeclaration, slashDeclaration)

            try {
                val guild = event.guild
                // Private messages do not have any permissions
                if (guild != null && !guild.isDetached) {
                    val missingPermissions = slashDeclaration.botPermissions.filterNot { guild.selfMember.hasPermission(event.guildChannel, it) }

                    if (missingPermissions.isNotEmpty()) {
                        val required = missingPermissions.joinToString(", ") { "`${it.getName()}`" }
                        context.reply(true) {
                            styled(messages.missingBotPermissions(i18nContext, required), "❌")
                        }
                        return@launchMessageJob
                    }
                }

                executor.execute(
                    context,
                    SlashCommandArguments(SlashCommandArgumentsSource.SlashCommandArgumentsEventSource(event))
                )
            } catch (e: CommandException) {
                context.reply(e.ephemeral, e.builder)
            } catch (e: Exception) {
                logger.warn(e) { "Something went wrong while executing command ${executor::class.simpleName}!" }
                sendErrorMessage(context, i18nContext, e)
            }
        }
    }

    override fun onUserContextInteraction(event: UserContextInteractionEvent) {
        interaktions.launchMessageJob(event) {
            val declaration = manager.findUserCommandByFullCommandName(event.fullCommandName) ?: return@launchMessageJob handleUnknownCommand(event)
            val executor = declaration.executor ?: error("Missing executor on $declaration!")

            val i18nContext = getI18nContext(event.userLocale)
            val context = ApplicationCommandContext(interaktions, i18nContext, event, declaration, declaration)

            try {
                executor.execute(context, event.target)
            } catch (e: CommandException) {
                context.reply(e.ephemeral, e.builder)
            } catch (e: Exception) {
                logger.warn(e) { "Something went wrong while executing user command ${executor::class.simpleName}!" }
                sendErrorMessage(context, i18nContext, e)
            }
        }
    }

    override fun onMessageContextInteraction(event: MessageContextInteractionEvent) {
        interaktions.launchMessageJob(event) {
            val declaration = manager.findMessageCommandByFullCommandName(event.fullCommandName) ?: return@launchMessageJob handleUnknownCommand(event)
            val executor = declaration.executor ?: error("Missing executor on $declaration!")

            val i18nContext = getI18nContext(event.userLocale)
            val context = ApplicationCommandContext(interaktions, i18nContext, event, declaration, declaration)

            try {
                executor.execute(context, event.target)
            } catch (e: CommandException) {
                context.reply(e.ephemeral, e.builder)
            } catch (e: Exception) {
                logger.warn(e) { "Something went wrong while executing message command ${executor::class.simpleName}!" }
                sendErrorMessage(context, i18nContext, e)
            }
        }
    }

    override fun onButtonInteraction(event: ButtonInteractionEvent) {
        // Ignore components that weren't created by InteraKTions Unleashed
        val componentId = parseComponentId(event.componentId) ?: return

        interaktions.launchMessageJob(event) {
            val i18nContext = getI18nContext(event.userLocale)
            val context = ComponentContext(interaktions, i18nContext, event)

            try {
                val callbackData = interaktions.interactivityManager.buttonInteractionCallbacks[componentId.uniqueId]
                if (callbackData == null) {
                    sendExpiredMessage(context, i18nContext)
                    return@launchMessageJob
                }

                context.alwaysEphemeral = callbackData.alwaysEphemeral
                callbackData.callback.invoke(context)
            } catch (e: CommandException) {
                context.reply(e.ephemeral, e.builder)
            } catch (e: Exception) {
                logger.warn(e) { "Something went wrong while executing button interaction!" }
                sendErrorMessage(context, i18nContext, e)
            }
        }
    }

    override fun onStringSelectInteraction(event: StringSelectInteractionEvent) {
        val componentId = parseComponentId(event.componentId) ?: return

        interaktions.launchMessageJob(event) {
            val i18nContext = getI18nContext(event.userLocale)
            val context = ComponentContext(interaktions, i18nContext, event)

            try {
                val callbackData = interaktions.interactivityManager.selectMenuInteractionCallbacks[componentId.uniqueId]
                if (callbackData == null) {
                    sendExpiredMessage(context, i18nContext)
                    return@launchMessageJob
                }

                context.alwaysEphemeral = callbackData.alwaysEphemeral
                callbackData.callback.invoke(context, event.interaction.values)
            } catch (e: CommandException) {
                context.reply(e.ephemeral, e.builder)
            } catch (e: Exception) {
                logger.warn(e) { "Something went wrong while executing select menu interaction!" }
                sendErrorMessage(context, i18nContext, e)
            }
        }
    }

    override fun onEntitySelectInteraction(event: EntitySelectInteractionEvent) {
        val componentId = parseComponentId(event.componentId) ?: return

        interaktions.launchMessageJob(event) {
            val i18nContext = getI18nContext(event.userLocale)
            val context = ComponentContext(interaktions, i18nContext, event)

            try {
                val callbackData = interaktions.interactivityManager.selectMenuEntityInteractionCallbacks[componentId.uniqueId]
                if (callbackData == null) {
                    sendExpiredMessage(context, i18nContext)
                    return@launchMessageJob
                }

                context.alwaysEphemeral = callbackData.alwaysEphemeral
                callbackData.callback.invoke(context, event.interaction.values)
            } catch (e: CommandException) {
                context.reply(e.ephemeral, e.builder)
            } catch (e: Exception) {
                logger.warn(e) { "Something went wrong while executing entity select menu interaction!" }
                sendErrorMessage(context, i18nContext, e)
            }
        }
    }

    override fun onModalInteraction(event: ModalInteractionEvent) {
        val modalId = parseComponentId(event.modalId) ?: return

        interaktions.launchMessageJob(event) {
            val i18nContext = getI18nContext(event.userLocale)
            val context = ModalContext(interaktions, i18nContext, event)

            try {
                val callbackData = interaktions.interactivityManager.modalCallbacks[modalId.uniqueId]
                if (callbackData == null) {
                    sendExpiredMessage(context, i18nContext)
                    return@launchMessageJob
                }

                context.alwaysEphemeral = callbackData.alwaysEphemeral
                callbackData.callback.invoke(context, ModalArguments(event))
            } catch (e: CommandException) {
                context.reply(e.ephemeral, e.builder)
            } catch (e: Exception) {
                logger.warn(e) { "Something went wrong while executing modal interaction!" }
                sendErrorMessage(context, i18nContext, e)
            }
        }
    }

    override fun onCommandAutoCompleteInteraction(event: CommandAutoCompleteInteractionEvent) {
        interaktions.launchMessageJob(event) {
            // Unknown commands are deleted when someone executes them
            val slashSearchResult = manager.findSlashCommandByFullCommandName(event.fullCommandName) ?: return@launchMessageJob
            // No executor, bail out!
            val executor = slashSearchResult.slashDeclaration.executor ?: return@launchMessageJob

            val autocompletingOption = executor.options.registeredOptions
                .firstOrNull { it.name == event.focusedOption.name }
                ?: error("Received Autocomplete request for ${event.focusedOption.name}, but the option doesn't exist!")

            try {
                val context = AutocompleteContext(interaktions, getI18nContext(event.userLocale), event)

                val choices = when (autocompletingOption) {
                    is StringDiscordOptionReference -> getAutocompleteExecutor<String>(autocompletingOption.autocompleteExecutor, event)
                        .execute(context)
                        .map { Command.Choice(it.key, it.value) }
                    is LongDiscordOptionReference -> getAutocompleteExecutor<Long>(autocompletingOption.autocompleteExecutor, event)
                        .execute(context)
                        .map { Command.Choice(it.key, it.value) }
                    is NumberDiscordOptionReference -> getAutocompleteExecutor<Double>(autocompletingOption.autocompleteExecutor, event)
                        .execute(context)
                        .map { Command.Choice(it.key, it.value) }
                    else -> error("Unsupported option reference for autocomplete ${autocompletingOption::class.simpleName}")
                }

                event.replyChoices(choices).await()
            } catch (e: Exception) {
                logger.warn(e) { "Something went wrong while executing auto complete interaction!" }
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> getAutocompleteExecutor(executor: AutocompleteExecutor<*>?, event: CommandAutoCompleteInteractionEvent) = executor as? AutocompleteExecutor<T>
        ?: error("Received Autocomplete request for ${event.focusedOption.name}, but the autocomplete callback doesn't exist!")

    private fun getI18nContext(locale: DiscordLocale) = I18nContextUtils.convertDiscordLocaleToI18nContext(interaktions.languageManager, locale)
        ?: interaktions.languageManager.defaultI18nContext

    // Returns null if the ID was not created by InteraKTions Unleashed
    private fun parseComponentId(id: String) = try {
        UnleashedComponentId(id)
    } catch (_: IllegalArgumentException) {
        null
    }

    private suspend fun handleUnknownCommand(event: GenericCommandInteractionEvent) {
        logger.warn { "Received unknown command \"${event.fullCommandName}\" (${event.commandId}, guild command: ${event.isGuildCommand})" }

        try {
            event.reply(messages.unknownCommand(getI18nContext(event.userLocale)))
                .setEphemeral(true)
                .await()
        } catch (e: Exception) {
            logger.warn(e) { "Something went wrong while replying to unknown command ${event.fullCommandName}!" }
        }

        if (!interaktions.config.commands.deleteUnknownCommands)
            return

        try {
            val guild = event.guild?.takeUnless { it.isDetached }
            val managesGlobalCommands = registersGlobally
            val managesGuildCommands = guild != null && guild.idLong in guildIds

            when {
                // The command lives in a scope the bot registers to, so the whole scope is synced again
                !event.isGuildCommand && managesGlobalCommands -> {
                    syncGlobalCommands(event.jda)
                    logger.info { "Synced global commands after the unknown command \"${event.fullCommandName}\"" }
                }
                event.isGuildCommand && managesGuildCommands -> {
                    syncGuildCommands(guild)
                    logger.info { "Synced commands of guild ${guild.idLong} after the unknown command \"${event.fullCommandName}\"" }
                }
                // Leftover in a scope the bot doesn't register to, the ID only matches the command in its own scope
                !event.isGuildCommand -> {
                    event.jda.deleteCommandById(event.commandIdLong).await()
                    logger.info { "Deleted unknown global command \"${event.fullCommandName}\" (${event.commandId})" }
                }
                guild != null -> {
                    guild.deleteCommandById(event.commandIdLong).await()
                    logger.info { "Deleted unknown command \"${event.fullCommandName}\" (${event.commandId}) of guild ${guild.idLong}" }
                }
            }
        } catch (e: Exception) {
            logger.warn(e) { "Something went wrong while cleaning up unknown command ${event.fullCommandName}!" }
        }
    }

    private suspend fun sendExpiredMessage(context: UnleashedContext, i18nContext: I18nContext) {
        context.reply(true) {
            styled(messages.expiredInteraction(i18nContext), "⏰")
        }
    }

    private suspend fun sendErrorMessage(context: UnleashedContext, i18nContext: I18nContext, e: Exception) {
        // Replying to an unknown interaction would only cause yet another unknown interaction exception
        if (e is ErrorResponseException && e.errorResponse == ErrorResponse.UNKNOWN_INTERACTION)
            return

        try {
            context.reply(context.wasInitiallyDeferredEphemerally == null || context.wasInitiallyDeferredEphemerally == true) {
                styled(messages.error(i18nContext), "❌")
            }
        } catch (e: Exception) {
            logger.warn(e) { "Something went wrong while sending the error message to the user!" }
        }
    }

    private suspend fun updateCommands(scope: String, action: suspend (List<CommandData>) -> List<Command>) {
        logger.info { "Updating application commands $scope..." }

        val applicationCommands = manager.slashCommands.map { manager.convertDeclarationToJDA(it) } +
                manager.userCommands.map { manager.convertDeclarationToJDA(it) } +
                manager.messageCommands.map { manager.convertDeclarationToJDA(it) }

        val registeredCommands = action.invoke(applicationCommands)
        logger.info { "Successfully registered ${registeredCommands.size} application commands $scope!" }
    }
}
