package net.perfectdreams.interaktions

import com.github.benmanes.caffeine.cache.Caffeine
import dev.minn.jda.ktx.coroutines.await
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import net.dv8tion.jda.api.JDA
import net.dv8tion.jda.api.JDABuilder
import net.dv8tion.jda.api.entities.Guild
import net.dv8tion.jda.api.events.Event
import net.dv8tion.jda.api.interactions.DiscordLocale
import net.dv8tion.jda.api.requests.GatewayIntent
import net.perfectdreams.interaktions.commands.MessageCommandDeclaration
import net.perfectdreams.interaktions.commands.MessageCommandDeclarationWrapper
import net.perfectdreams.interaktions.commands.SlashCommandDeclaration
import net.perfectdreams.interaktions.commands.SlashCommandDeclarationWrapper
import net.perfectdreams.interaktions.commands.UnleashedCommandManager
import net.perfectdreams.interaktions.commands.UserCommandDeclaration
import net.perfectdreams.interaktions.commands.UserCommandDeclarationWrapper
import net.perfectdreams.interaktions.listeners.InteractionsListener
import net.perfectdreams.interaktions.listeners.MessageListener
import net.perfectdreams.interaktions.locale.LanguageManager
import net.perfectdreams.interaktions.modules.MessageModule
import net.perfectdreams.interaktions.utils.UnicodeEmojiManager
import java.util.concurrent.ConcurrentHashMap

/**
 * Creates an [InteraKTions] instance configured by [block]
 *
 * ```kotlin
 * val interaktions = InteraKTions {
 *     token = System.getenv("DISCORD_TOKEN")
 *     messageCommands { prefix = "!" }
 * }
 * ```
 */
public fun InteraKTions(block: InteraKTionsConfig.() -> Unit): InteraKTions = InteraKTions(InteraKTionsConfig().apply(block))

public class InteraKTions(public val config: InteraKTionsConfig) {
    public val languageManager: LanguageManager = LanguageManager(InteraKTions::class, config.languages.defaultLanguageId, config.languages.path).apply {
        loadLanguagesAndContexts()
    }
    public val interactivityManager: InteractivityManager = InteractivityManager(this)

    // Parent of every coroutine launched by the library, cancelled on shutdown
    internal val scope = CoroutineScope(Dispatchers.Default + SupervisorJob() + CoroutineName("InteraKTions"))
    internal val pendingJobs: MutableSet<Job> = ConcurrentHashMap.newKeySet()
    internal val unicodeEmojiManager = UnicodeEmojiManager()
    internal val commandManager = UnleashedCommandManager(this, languageManager)
    internal val interactionsListener = InteractionsListener(this)
    internal val messageListener = MessageListener(this)

    // JDA created by connect(), the library only shuts down the instance it created
    private var ownedJda: JDA? = null

    // Message events don't carry the user's locale, so the last locale seen in an interaction of each user is kept
    private val userLocales = Caffeine.newBuilder()
        .maximumSize(100_000)
        .build<Long, DiscordLocale>()

    /**
     * The listeners to add to your own JDA or ShardManager when not using [connect]. Message commands also need the
     * GUILD_MESSAGES, DIRECT_MESSAGES and MESSAGE_CONTENT intents, see [requiredIntents]
     */
    public val eventListeners: List<Any>
        get() = if (config.messageCommands.enabled) listOf(interactionsListener, messageListener) else listOf(interactionsListener)

    /**
     * The gateway intents the enabled features need
     */
    public val requiredIntents: Set<GatewayIntent>
        get() = if (config.messageCommands.enabled)
            setOf(GatewayIntent.GUILD_MESSAGES, GatewayIntent.DIRECT_MESSAGES, GatewayIntent.MESSAGE_CONTENT)
        else
            emptySet()

    /**
     * Every registered slash command, in registration order
     */
    public val slashCommands: List<SlashCommandDeclaration> get() = commandManager.slashCommands.toList()
    public val userCommands: List<UserCommandDeclaration> get() = commandManager.userCommands.toList()
    public val messageCommands: List<MessageCommandDeclaration> get() = commandManager.messageCommands.toList()

    /**
     * Every path that runs a command on messages, without the prefix, such as "ping" and "echo loud"
     */
    public val legacyCommandPaths: Set<String> get() = commandManager.legacyCommandPathToDeclarations.keys.toSet()

    /**
     * Registers commands. Commands are sent to Discord when the bot connects, so register them before that
     */
    public fun register(vararg commands: SlashCommandDeclarationWrapper) {
        commands.forEach { commandManager.register(it) }
    }

    public fun register(vararg commands: UserCommandDeclarationWrapper) {
        commands.forEach { commandManager.register(it) }
    }

    public fun register(vararg commands: MessageCommandDeclarationWrapper) {
        commands.forEach { commandManager.register(it) }
    }

    /**
     * Adds [guild] to the guilds the commands are registered in and sends the commands to it.
     *
     * The guild is only kept in memory. To keep its commands synced after a restart, save the ID and include it in
     * [InteraKTionsConfig.CommandsConfig.guildIds] on startup
     */
    public suspend fun registerInGuild(guild: Guild) {
        config.commands.addGuildId(guild.idLong)
        interactionsListener.syncGuildCommands(guild)
    }

    /**
     * Removes [guild] from the guilds the commands are registered in and deletes the bot's commands from it.
     * Global commands are not affected
     */
    public suspend fun unregisterFromGuild(guild: Guild) {
        config.commands.removeGuildId(guild.idLong)
        guild.updateCommands().await()
    }

    /**
     * Registers message modules, they only run when message commands are enabled
     */
    public fun registerModule(vararg modules: MessageModule) {
        messageListener.register(*modules)
    }

    public fun unregisterModule(module: MessageModule) {
        messageListener.unregister(module)
    }

    /**
     * The locale of the user's Discord client in their last interaction, or null if they haven't used an interaction yet
     */
    public fun getLastKnownUserLocale(userId: Long): DiscordLocale? = userLocales.getIfPresent(userId)

    /**
     * Stores the user's locale, called on every interaction. Call it yourself to restore locales saved somewhere else
     */
    public fun rememberUserLocale(userId: Long, locale: DiscordLocale) {
        if (locale != DiscordLocale.UNKNOWN)
            userLocales.put(userId, locale)
    }

    /**
     * The best locale guess for messages: the user's last known locale, then the guild's locale
     */
    public fun getMessageLocale(userId: Long, guild: Guild?): DiscordLocale? = getLastKnownUserLocale(userId)
        ?: guild?.takeUnless { it.isDetached }?.locale

    /**
     * Launches a coroutine to handle [event], tracking it until it completes
     */
    internal fun launchMessageJob(event: Event, block: suspend CoroutineScope.() -> Unit): Job {
        val job = scope.launch(CoroutineName("${event::class.simpleName} handler"), block = block)
        pendingJobs.add(job)
        job.invokeOnCompletion { pendingJobs.remove(job) }
        return job
    }

    /**
     * Creates a JDA instance with [InteraKTionsConfig.token], connects and waits until it is ready.
     * To use your own JDA or ShardManager, add [eventListeners] to it instead
     */
    public fun connect(): JDA {
        check(ownedJda == null) { "InteraKTions is already connected!" }
        val token = checkNotNull(config.token) { "Set the token in the InteraKTions config to use connect()" }

        // The listeners are registered before login, otherwise the ReadyEvent may be missed
        val jda = JDABuilder.createLight(token, requiredIntents)
            .apply(config.jdaBuilder)
            .addEventListeners(*eventListeners.toTypedArray())
            .build()

        ownedJda = jda
        return jda.awaitReady()
    }

    /**
     * Cancels every pending command, component and module job, and disconnects the JDA created by [connect]
     */
    public fun shutdown() {
        ownedJda?.shutdown()
        scope.cancel()
    }
}
