package net.perfectdreams.interaktions.listeners

import com.github.benmanes.caffeine.cache.Caffeine
import dev.minn.jda.ktx.coroutines.await
import net.dv8tion.jda.api.entities.Message
import net.dv8tion.jda.api.entities.MessageType
import net.dv8tion.jda.api.entities.channel.ChannelType
import net.dv8tion.jda.api.events.message.MessageReceivedEvent
import net.dv8tion.jda.api.events.message.MessageUpdateEvent
import net.dv8tion.jda.api.hooks.ListenerAdapter
import net.perfectdreams.harmony.logging.HarmonyLoggerFactory
import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.interaktions.InteraKTions
import net.perfectdreams.interaktions.commands.LegacyMessageCommandContext
import net.perfectdreams.interaktions.commands.LegacyMessageCommandExecutor
import net.perfectdreams.interaktions.commands.SlashCommandArguments
import net.perfectdreams.interaktions.commands.SlashCommandArgumentsSource
import net.perfectdreams.interaktions.events.MessageEvent
import net.perfectdreams.interaktions.exceptions.CommandException
import net.perfectdreams.interaktions.modules.MessageModule
import net.perfectdreams.interaktions.modules.MessageModuleContext
import net.perfectdreams.interaktions.modules.MessageModuleResult
import net.perfectdreams.interaktions.styled
import net.perfectdreams.interaktions.utils.I18nContextUtils
import java.util.Collections
import java.util.concurrent.TimeUnit

internal class MessageListener(private val interaktions: InteraKTions) : ListenerAdapter() {
    companion object {
        private val logger by HarmonyLoggerFactory.logger {}
        private val SPACE_PLUS_REGEX = Regex(" +")
        private const val EDIT_WINDOW_MILLIS = 900_000L

        // Pinning a message fires an update event, so pinned messages are ignored on edits
        private val unavailableMessages: MutableSet<Long> = Collections.newSetFromMap(
            Caffeine.newBuilder().expireAfterWrite(15L, TimeUnit.MINUTES).build<Long, Boolean>().asMap()
        )

        /**
         * Removes the bot mention or the [prefix] from [content], or returns null if there is no command after them
         */
        internal fun removeCommandPrefix(content: String, prefix: String, selfId: String): String? {
            // Mentions are checked first because Discord adds a space after them, even when the prefix itself is the mention
            val mention = listOf("<@$selfId>", "<@!$selfId>").firstOrNull { content.startsWith(it) }

            return when {
                mention != null -> content.removePrefix(mention).trimStart()
                prefix.isNotEmpty() && content.startsWith(prefix) -> content.removePrefix(prefix)
                else -> null
            }?.takeIf { it.isNotEmpty() }
        }
    }

    // Kept sorted by priority, replaced as a whole on every change so the event handlers can iterate it without locking
    @Volatile
    internal var modules: List<MessageModule> = emptyList()
        private set

    private val config get() = interaktions.config.messageCommands

    private suspend fun getPrefix(event: MessageEvent): String = config.prefixProvider?.invoke(event) ?: config.prefix

    // The configured provider wins, then the language of the user's last interaction, then the guild's language, then the default language
    private suspend fun getI18nContext(event: MessageEvent): I18nContext = config.languageProvider?.invoke(event)
        ?: interaktions.getMessageLocale(event.author.idLong, event.guild)
            ?.let { I18nContextUtils.convertDiscordLocaleToI18nContext(interaktions.languageManager, it) }
        ?: interaktions.languageManager.defaultI18nContext

    @Synchronized
    fun register(vararg modules: MessageModule) {
        // sortedByDescending is stable, so modules with the same priority keep their registration order
        this.modules = (this.modules + modules).sortedByDescending { it.priority }
    }

    @Synchronized
    fun unregister(module: MessageModule) {
        modules = modules - module
    }

    override fun onMessageReceived(event: MessageReceivedEvent) {
        if (event.author.isBot)
            return

        if (event.message.type != MessageType.DEFAULT && event.message.type != MessageType.INLINE_REPLY)
            return

        interaktions.launchMessageJob(event) {
            val messageEvent = event.message.toMessageEvent()
            val i18nContext = getI18nContext(messageEvent)
            val prefix = getPrefix(messageEvent)
            val context = MessageModuleContext(interaktions, messageEvent, i18nContext, prefix)

            if (runModules(context) { it.onMessageReceived(context) } == MessageModuleResult.STOP_PROCESSING)
                return@launchMessageJob

            val commandDispatched = dispatchLegacyCommand(messageEvent, i18nContext, prefix)
            runModules(context) { it.onAfterCommands(context, commandDispatched) }
        }
    }

    override fun onMessageUpdate(event: MessageUpdateEvent) {
        if (event.message.isPinned)
            unavailableMessages.add(event.messageIdLong)
        if (event.messageIdLong in unavailableMessages)
            return

        if (System.currentTimeMillis() - EDIT_WINDOW_MILLIS >= event.message.timeCreated.toInstant().toEpochMilli())
            return

        if (event.author.isBot)
            return

        interaktions.launchMessageJob(event) {
            val messageEvent = event.message.toMessageEvent()
            val i18nContext = getI18nContext(messageEvent)
            val prefix = getPrefix(messageEvent)
            val context = MessageModuleContext(interaktions, messageEvent, i18nContext, prefix)

            if (runModules(context) { it.onMessageEdited(context) } == MessageModuleResult.STOP_PROCESSING)
                return@launchMessageJob

            // Discord also sends update events when it adds a link preview, so only messages actually edited by the user run commands again
            if (!event.message.isEdited)
                return@launchMessageJob

            val commandDispatched = dispatchLegacyCommand(messageEvent, i18nContext, prefix)
            runModules(context) { it.onAfterCommands(context, commandDispatched) }
        }
    }

    private suspend fun runModules(context: MessageModuleContext, action: suspend (MessageModule) -> MessageModuleResult): MessageModuleResult {
        for (module in modules) {
            // A failing module must not stop the other modules or the commands
            val result = try {
                action(module)
            } catch (e: Exception) {
                logger.warn(e) { "Something went wrong while executing message module ${module::class.simpleName} on message ${context.event.messageId}!" }
                MessageModuleResult.CONTINUE
            }

            if (result == MessageModuleResult.STOP_PROCESSING)
                return result
        }
        return MessageModuleResult.CONTINUE
    }

    /**
     * Checks and dispatches legacy message commands
     *
     * @return if a command was dispatched
     */
    private suspend fun dispatchLegacyCommand(event: MessageEvent, i18nContext: I18nContext, prefix: String): Boolean {
        val manager = interaktions.commandManager

        // Trying to reply in a channel where we can't talk would only fail later
        if (!event.channel.canTalk())
            return false

        val rawArguments = removeCommandPrefix(event.message.contentRaw, prefix, event.jda.selfUser.id)
            ?.split(SPACE_PLUS_REGEX)
            ?.toMutableList()
            ?: return false

        // Splits "+eval\ncode" into "eval" and "\ncode"
        if (rawArguments[0].contains("\n")) {
            val splitNewLines = rawArguments[0].split(Regex("(?=\n+)", RegexOption.MULTILINE))
            rawArguments[0] = splitNewLines[0].replace("\n", "")
            rawArguments.addAll(1, splitNewLines.drop(1))
        }

        // The longest path wins, so "user avatar" is matched before "user"
        val maxDepth = minOf(rawArguments.size, manager.maxLegacyPathDepth)
        for (depth in maxDepth downTo 1) {
            val path = rawArguments.take(depth).joinToString(" ")
            val pair = manager.findLegacyCommandByPath(path) ?: continue
            val executor = pair.slashDeclaration.executor
            if (executor == null) {
                // Commands with subcommands or groups can't be executed directly, so the user is told which ones exist
                val subcommandPaths = manager.legacyCommandPathToDeclarations
                    .filter { (otherPath, otherPair) -> otherPath.startsWith("${path.lowercase()} ") && otherPair.slashDeclaration.executor != null }
                    .keys
                    .map { "$prefix$it" }

                event.channel.sendMessage("❓ " + interaktions.config.messages.subcommandRequired(i18nContext, subcommandPaths)).await()
                return true
            }
            val args = rawArguments.drop(depth)

            val context = LegacyMessageCommandContext(interaktions, i18nContext, event, args, pair.rootDeclaration, pair.slashDeclaration)

            try {
                val guild = event.guild
                if (guild != null) {
                    val missingPermissions = pair.slashDeclaration.botPermissions.filterNot { guild.selfMember.hasPermission(event.message.guildChannel, it) }

                    if (missingPermissions.isNotEmpty()) {
                        val required = missingPermissions.joinToString(", ") { "`${it.getName()}`" }
                        context.reply(false) {
                            styled(interaktions.config.messages.missingBotPermissions(i18nContext, required), "❌")
                        }
                        return true
                    }
                }

                // UnleashedCommandManager.register guarantees that the executor supports legacy messages
                val arguments = (executor as LegacyMessageCommandExecutor).convertToInteractionsArguments(context, args) ?: return true

                executor.execute(
                    context,
                    SlashCommandArguments(SlashCommandArgumentsSource.SlashCommandArgumentsMapSource(arguments))
                )
            } catch (e: CommandException) {
                context.reply(e.ephemeral, e.builder)
            } catch (e: Exception) {
                logger.warn(e) { "Something went wrong while executing legacy command ${executor::class.simpleName}!" }
                try {
                    context.reply(false) {
                        styled(interaktions.config.messages.error(i18nContext), "❌")
                    }
                } catch (e: Exception) {
                    logger.warn(e) { "Something went wrong while sending the error message to the user!" }
                }
            }
            return true
        }

        return false
    }

    private fun Message.toMessageEvent() = MessageEvent(
        author,
        member,
        this,
        id,
        if (isFromGuild) guild else null,
        channel,
        if (channelType == ChannelType.TEXT) channel.asTextChannel() else null
    )
}
