package net.perfectdreams.interaktions.testbot

import net.perfectdreams.interaktions.InteraKTions
import net.perfectdreams.interaktions.testbot.commands.DiceCommand
import net.perfectdreams.interaktions.testbot.commands.EchoCommand
import net.perfectdreams.interaktions.testbot.commands.HelpCommand
import net.perfectdreams.interaktions.testbot.commands.PingCommand
import net.perfectdreams.interaktions.testbot.i18n.I18nKeysData
import net.perfectdreams.interaktions.testbot.modules.DidYouMeanModule
import net.perfectdreams.interaktions.testbot.modules.GreetingModule

fun main() {
    val interaktions = InteraKTions {
        token = System.getenv("DISCORD_TOKEN") ?: error("Set the DISCORD_TOKEN environment variable")

        commands {
            // Registering in a single guild makes command changes show up instantly, global registration can take a while
            guildIds = setOfNotNull(System.getenv("TEST_GUILD_ID")?.toLong())
        }

        messageCommands {
            prefix = "!"
        }

        messages {
            error = { it.get(I18nKeysData.Messages.Error) }
            expiredInteraction = { it.get(I18nKeysData.Messages.ExpiredInteraction) }
            missingBotPermissions = { i18nContext, permissions -> i18nContext.get(I18nKeysData.Messages.MissingBotPermissions(permissions)) }
            unknownCommand = { it.get(I18nKeysData.Messages.UnknownCommand) }
            subcommandRequired = { i18nContext, subcommands ->
                i18nContext.get(I18nKeysData.Messages.SubcommandRequired(subcommands.joinToString(", ") { "`$it`" }))
            }
        }
    }
    Runtime.getRuntime().addShutdownHook(Thread { interaktions.shutdown() })

    interaktions.register(PingCommand(), EchoCommand(), DiceCommand(), HelpCommand())
    interaktions.registerModule(GreetingModule(), DidYouMeanModule())

    interaktions.connect()
}
