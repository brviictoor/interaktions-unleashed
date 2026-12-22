package net.perfectdreams.interaktions

import net.dv8tion.jda.api.JDABuilder
import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.interaktions.commands.InteraKTionsUnleashedDsl
import net.perfectdreams.interaktions.components.ComponentContext
import net.perfectdreams.interaktions.events.MessageEvent
import java.io.File

/**
 * Settings of an [InteraKTions] instance, usually written with the `InteraKTions { }` builder
 */
@InteraKTionsUnleashedDsl
public class InteraKTionsConfig {
    public companion object {
        /**
         * Reads the settings from a HOCON file, see [fromHocon] with a String for the format
         */
        public fun fromHocon(file: File): InteraKTionsConfig = fromHocon(file.readText())

        /**
         * Reads the settings from HOCON text. Keys use kebab-case and every key is optional:
         *
         * ```hocon
         * token = ${?DISCORD_TOKEN}
         * languages { default-language-id = "en", path = "/languages/" }
         * commands { guild-ids = [123456789012345678], register-globally = true, delete-unknown-commands = true }
         * message-commands { enabled = true, prefix = "!" }
         * messages {
         *     error = "Something went wrong!"
         *     missing-bot-permissions = "I need these permissions: {permissions}"
         *     subcommand-required = "Pick a subcommand: {subcommands}"
         *     wrong-user = "Only {user} can use this!"
         * }
         * ```
         *
         * Messages from HOCON are the same in every language. Providers and the JDA builder can only be set in code,
         * on the returned config
         */
        public fun fromHocon(text: String): InteraKTionsConfig = InteraKTionsConfig().also { HoconConfig.parse(text).applyTo(it) }
    }

    /**
     * The bot token, only needed when [InteraKTions.connect] creates the JDA instance
     */
    public var token: String? = null

    public val languages: LanguagesConfig = LanguagesConfig()
    public val commands: CommandsConfig = CommandsConfig()
    public val messageCommands: MessageCommandsConfig = MessageCommandsConfig()
    public val messages: MessagesConfig = MessagesConfig()

    internal var jdaBuilder: JDABuilder.() -> Unit = {}

    public fun languages(block: LanguagesConfig.() -> Unit) { languages.apply(block) }
    public fun commands(block: CommandsConfig.() -> Unit) { commands.apply(block) }
    public fun messageCommands(block: MessageCommandsConfig.() -> Unit) { messageCommands.apply(block) }
    public fun messages(block: MessagesConfig.() -> Unit) { messages.apply(block) }

    /**
     * Customizes the JDA builder used by [InteraKTions.connect], such as caches, intents and activities
     */
    public fun jda(block: JDABuilder.() -> Unit) {
        jdaBuilder = block
    }

    @InteraKTionsUnleashedDsl
    public class LanguagesConfig {
        /**
         * The folder of the language used when no other language matches
         */
        public var defaultLanguageId: String = "en"

        /**
         * The resources folder with one subfolder per language
         */
        public var path: String = "/languages/"
    }

    @InteraKTionsUnleashedDsl
    public class CommandsConfig {
        /**
         * Guilds the commands are registered in. To change them while the bot is running, use [InteraKTions.registerInGuild]
         * and [InteraKTions.unregisterFromGuild]
         */
        @Volatile
        public var guildIds: Set<Long> = emptySet()

        /**
         * Registers the commands globally, in addition to [guildIds]. Null registers them globally only if [guildIds] is empty.
         *
         * Discord shows a command twice in guilds that have it registered both globally and in the guild
         */
        @Volatile
        public var registerGlobally: Boolean? = null

        internal val registersGlobally get() = registerGlobally ?: guildIds.isEmpty()

        @Synchronized
        internal fun addGuildId(guildId: Long) {
            pinGlobalRegistration()
            guildIds = guildIds + guildId
        }

        @Synchronized
        internal fun removeGuildId(guildId: Long) {
            pinGlobalRegistration()
            guildIds = guildIds - guildId
        }

        // Adding the first guild or removing the last one at runtime must not switch global registration on or off
        private fun pinGlobalRegistration() {
            registerGlobally = registersGlobally
        }

        /**
         * Cleans up commands registered on Discord that the bot doesn't know when someone uses them, such as leftovers of older versions.
         * In a scope the bot registers to, the commands are synced again. In any other scope, the unknown command is deleted.
         */
        public var deleteUnknownCommands: Boolean = true
    }

    @InteraKTionsUnleashedDsl
    public class MessageCommandsConfig {
        /**
         * Enables commands and modules on messages. Requires the privileged Message Content intent on the Discord Developer Portal
         */
        public var enabled: Boolean = true

        /**
         * The prefix used when no [prefixProvider] is set. Mentioning the bot also works as a prefix
         */
        public var prefix: String = "!"

        internal var prefixProvider: (suspend (MessageEvent) -> String)? = null
        internal var languageProvider: (suspend (MessageEvent) -> I18nContext?)? = null

        /**
         * Picks the prefix of each message, such as a per guild prefix
         */
        public fun prefix(provider: suspend (event: MessageEvent) -> String) {
            prefixProvider = provider
        }

        /**
         * Picks the language of each message. Returning null falls back to the language of the user's last interaction, then the guild's language
         */
        public fun language(provider: suspend (event: MessageEvent) -> I18nContext?) {
            languageProvider = provider
        }
    }

    /**
     * Texts the library sends by itself. Each one receives the language of the user
     */
    @InteraKTionsUnleashedDsl
    public class MessagesConfig {
        public var error: (i18nContext: I18nContext) -> String = { "Something went wrong while executing this command!" }
        public var expiredInteraction: (i18nContext: I18nContext) -> String = { "This interaction has expired! Run the command again." }
        public var missingBotPermissions: (i18nContext: I18nContext, permissions: String) -> String = { _, permissions -> "I don't have the permissions needed to do this: $permissions" }
        public var unknownCommand: (i18nContext: I18nContext) -> String = { "This command doesn't exist anymore!" }

        /**
         * Sent when a command that only has subcommands is used without one. The subcommands already include the prefix
         */
        public var subcommandRequired: (i18nContext: I18nContext, subcommands: List<String>) -> String = { _, subcommands ->
            "This command needs a subcommand: ${subcommands.joinToString(", ") { "`$it`" }}"
        }

        /**
         * Sent when someone uses a component created for another user
         */
        public var wrongUser: (context: ComponentContext, targetUserId: Long) -> String = { _, targetUserId ->
            "Only <@$targetUserId> can use this!"
        }
    }
}
