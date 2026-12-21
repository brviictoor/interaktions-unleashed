package net.perfectdreams.interaktions.testbot

import net.perfectdreams.interaktions.InteraKTions
import net.perfectdreams.interaktions.testbot.commands.DiceCommand
import net.perfectdreams.interaktions.testbot.commands.EchoCommand
import net.perfectdreams.interaktions.testbot.commands.HelpCommand
import net.perfectdreams.interaktions.testbot.commands.PingCommand
import net.perfectdreams.interaktions.testbot.modules.DidYouMeanModule
import net.perfectdreams.interaktions.testbot.modules.GreetingModule
import net.perfectdreams.interaktions.testbot.i18n.I18nKeysData
import net.perfectdreams.interaktions.utils.config.InteraKTionsConfig

fun main() {
    val token = System.getenv("DISCORD_TOKEN") ?: error("Set the DISCORD_TOKEN environment variable")
    // Registering in a single guild makes command changes show up instantly, global registration can take a while
    val guildId = System.getenv("TEST_GUILD_ID")?.toLong()

    val config = InteraKTionsConfig(
        token = token,
        prefix = "!",
        registerGlobally = guildId == null,
        guildsToBeRegistered = listOfNotNull(guildId),
        languageManager = InteraKTionsConfig.LanguageManagerConfig(
            defaultLanguageId = "en",
            languagesPath = "/languages/"
        )
    )

    val interaktions = InteraKTions(config, token)

    val manager = interaktions.interactionsListener.manager
    manager.register(PingCommand())
    manager.register(EchoCommand())
    manager.register(DiceCommand())
    manager.register(HelpCommand())

    interaktions.messageListener.subcommandRequiredMessage = { i18nContext, subcommands ->
        "❓ " + i18nContext.get(I18nKeysData.Messages.SubcommandRequired(subcommands.joinToString(", ") { "`$it`" }))
    }
    interaktions.interactionsListener.errorMessage = { it.get(I18nKeysData.Messages.Error) }
    interaktions.interactionsListener.expiredInteractionMessage = { it.get(I18nKeysData.Messages.ExpiredInteraction) }
    interaktions.interactionsListener.missingBotPermissionsMessage = { i18nContext, permissions -> i18nContext.get(I18nKeysData.Messages.MissingBotPermissions(permissions)) }
    interaktions.interactionsListener.unknownCommandMessage = { it.get(I18nKeysData.Messages.UnknownCommand) }

    interaktions.registerMessageModule(
        GreetingModule(),
        DidYouMeanModule(manager)
    )

    interaktions.connect()
}
