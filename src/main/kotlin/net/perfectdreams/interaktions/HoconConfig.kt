package net.perfectdreams.interaktions

import com.typesafe.config.ConfigFactory
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.hocon.Hocon
import kotlinx.serialization.hocon.decodeFromConfig

// Mirror of InteraKTionsConfig for HOCON files. Every field is optional, missing ones keep the defaults of InteraKTionsConfig
@Serializable
internal data class HoconConfig(
    val token: String? = null,
    val languages: Languages = Languages(),
    val commands: Commands = Commands(),
    val messageCommands: MessageCommands = MessageCommands(),
    val messages: Messages = Messages()
) {
    @Serializable
    data class Languages(val defaultLanguageId: String? = null, val path: String? = null)

    @Serializable
    data class Commands(
        val guildIds: Set<Long>? = null,
        val registerGlobally: Boolean? = null,
        val deleteUnknownCommands: Boolean? = null
    )

    @Serializable
    data class MessageCommands(val enabled: Boolean? = null, val prefix: String? = null)

    @Serializable
    data class Messages(
        val error: String? = null,
        val expiredInteraction: String? = null,
        val missingBotPermissions: String? = null,
        val unknownCommand: String? = null,
        val subcommandRequired: String? = null,
        val wrongUser: String? = null
    )

    fun applyTo(config: InteraKTionsConfig) {
        config.token = token ?: config.token

        languages.defaultLanguageId?.let { config.languages.defaultLanguageId = it }
        languages.path?.let { config.languages.path = it }

        commands.guildIds?.let { config.commands.guildIds = it }
        commands.registerGlobally?.let { config.commands.registerGlobally = it }
        commands.deleteUnknownCommands?.let { config.commands.deleteUnknownCommands = it }

        messageCommands.enabled?.let { config.messageCommands.enabled = it }
        messageCommands.prefix?.let { config.messageCommands.prefix = it }

        with(config.messages) {
            messages.error?.let { text -> error = { text } }
            messages.expiredInteraction?.let { text -> expiredInteraction = { text } }
            messages.missingBotPermissions?.let { text -> missingBotPermissions = { _, permissions -> text.replace("{permissions}", permissions) } }
            messages.unknownCommand?.let { text -> unknownCommand = { text } }
            messages.subcommandRequired?.let { text ->
                subcommandRequired = { _, subcommands -> text.replace("{subcommands}", subcommands.joinToString(", ") { "`$it`" }) }
            }
            messages.wrongUser?.let { text -> wrongUser = { _, targetUserId -> text.replace("{user}", "<@$targetUserId>") } }
        }
    }

    companion object {
        @OptIn(ExperimentalSerializationApi::class)
        private val hocon = Hocon { useConfigNamingConvention = true }

        @OptIn(ExperimentalSerializationApi::class)
        fun parse(text: String): HoconConfig = hocon.decodeFromConfig(ConfigFactory.parseString(text).resolve())
    }
}
