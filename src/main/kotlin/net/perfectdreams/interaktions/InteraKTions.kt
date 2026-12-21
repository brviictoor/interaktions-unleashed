package net.perfectdreams.interaktions

import net.dv8tion.jda.api.JDA
import net.perfectdreams.interaktions.utils.UnicodeEmojiManager
import net.perfectdreams.interaktions.locale.LanguageManager
import net.perfectdreams.interaktions.listeners.InteractionsListener
import net.perfectdreams.interaktions.listeners.MessageListener
import net.perfectdreams.interaktions.modules.MessageModule
import net.dv8tion.jda.api.requests.GatewayIntent
import net.perfectdreams.interaktions.utils.config.InteraKTionsConfig
import net.dv8tion.jda.api.JDABuilder
import net.dv8tion.jda.api.events.Event
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import com.github.benmanes.caffeine.cache.Caffeine
import net.dv8tion.jda.api.entities.Guild
import net.dv8tion.jda.api.interactions.DiscordLocale

class InteraKTions(
    val config: InteraKTionsConfig,
    val token: String,
    val defaultLanguageId: String = "pt",
    val languagesPath: String = "/languages/"
) {
    lateinit var jda: JDA
    
    val languageManager = LanguageManager(InteraKTions::class, config.languageManager.defaultLanguageId, config.languageManager.languagesPath).apply {
        loadLanguagesAndContexts()
    }
    val interactivityManager = InteractivityManager()
    val unicodeEmojiManager = UnicodeEmojiManager()
    val interactionsListener = InteractionsListener(this)
    val messageListener = MessageListener(this)

    // Message events don't carry the user's locale, so the last locale seen in an interaction of each user is kept
    private val userLocales = Caffeine.newBuilder()
        .maximumSize(100_000)
        .build<Long, DiscordLocale>()

    /**
     * The locale of the user's Discord client in their last interaction, or null if they haven't used an interaction yet
     */
    fun getLastKnownUserLocale(userId: Long): DiscordLocale? = userLocales.getIfPresent(userId)

    /**
     * Stores the user's locale, called on every interaction. Call it yourself to restore locales saved somewhere else
     */
    fun rememberUserLocale(userId: Long, locale: DiscordLocale) {
        if (locale != DiscordLocale.UNKNOWN)
            userLocales.put(userId, locale)
    }

    /**
     * The best locale guess for messages: the user's last known locale, then the guild's locale
     */
    fun getMessageLocale(userId: Long, guild: Guild?): DiscordLocale? = getLastKnownUserLocale(userId)
        ?: guild?.takeUnless { it.isDetached }?.locale

    private val interactionsScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    val pendingMessages: MutableSet<Job> = ConcurrentHashMap.newKeySet()

    /**
     * Launches a coroutine to handle [event], tracking it in [pendingMessages] until it completes
     */
    fun launchMessageJob(event: Event, block: suspend CoroutineScope.() -> Unit): Job {
        val job = interactionsScope.launch(CoroutineName("${event::class.simpleName} handler"), block = block)
        pendingMessages.add(job)
        job.invokeOnCompletion { pendingMessages.remove(job) }
        return job
    }

    /**
     * Registers message modules, they only run when [InteraKTionsConfig.enableMessageCommands] is enabled
     */
    fun registerMessageModule(vararg modules: MessageModule) = messageListener.register(*modules)

    fun unregisterMessageModule(module: MessageModule) = messageListener.unregister(module)

    fun connect() {
        check(!this::jda.isInitialized) { "InteraKTions is already connected!" }

        // The listener is registered before login, otherwise the ReadyEvent may be missed
        val builder = JDABuilder.createLight(config.token)
            .addEventListeners(interactionsListener)

        // MESSAGE_CONTENT is privileged, so it must also be enabled in the Discord Developer Portal
        if (config.enableMessageCommands)
            builder.enableIntents(GatewayIntent.GUILD_MESSAGES, GatewayIntent.DIRECT_MESSAGES, GatewayIntent.MESSAGE_CONTENT)
                .addEventListeners(messageListener)

        jda = builder.build()

        jda.awaitReady()
    }
}
