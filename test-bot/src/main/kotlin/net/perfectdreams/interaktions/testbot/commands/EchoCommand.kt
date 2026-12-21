package net.perfectdreams.interaktions.testbot.commands

import net.perfectdreams.interaktions.UnleashedContext
import net.perfectdreams.interaktions.commands.LegacyMessageCommandContext
import net.perfectdreams.interaktions.commands.LegacyMessageCommandExecutor
import net.perfectdreams.interaktions.commands.SlashCommandArguments
import net.perfectdreams.interaktions.commands.SlashCommandDeclarationWrapper
import net.perfectdreams.interaktions.commands.SlashCommandExecutor
import net.perfectdreams.interaktions.commands.options.ApplicationCommandOptions
import net.perfectdreams.interaktions.commands.options.OptionReference
import net.perfectdreams.interaktions.commands.slashCommand
import net.perfectdreams.interaktions.testbot.i18n.I18nKeysData
import java.util.UUID

class EchoCommand : SlashCommandDeclarationWrapper {
    override fun command() = slashCommand(I18nKeysData.Commands.Echo.Label, I18nKeysData.Commands.Echo.Description, UUID.fromString("0b7c2f6e-9d1a-4e8b-a3f5-7c4d2e1b9a60")) {
        enableLegacyMessageSupport = true
        metadata(TestBotMetadata.CATEGORY, "Fun")

        subcommand(I18nKeysData.Commands.Echo.Normal.Label, I18nKeysData.Commands.Echo.Normal.Description, UUID.fromString("3e5a8c1d-2b4f-4a6e-9c7d-8f1e0a2b3c45")) {
            executor = EchoExecutor(uppercase = false)
        }

        subcommand(I18nKeysData.Commands.Echo.Loud.Label, I18nKeysData.Commands.Echo.Loud.Description, UUID.fromString("9a1b2c3d-4e5f-4a7b-8c9d-0e1f2a3b4c5d")) {
            alternativeLegacyAbsoluteCommandPaths.add("shout")
            executor = EchoExecutor(uppercase = true)
        }
    }

    class EchoExecutor(private val uppercase: Boolean) : SlashCommandExecutor(), LegacyMessageCommandExecutor {
        inner class Options : ApplicationCommandOptions() {
            val text = string("text", I18nKeysData.Commands.Echo.TextOption, 1..2000)
        }

        override val options = Options()

        override suspend fun execute(context: UnleashedContext, args: SlashCommandArguments) {
            val text = args[options.text]
            context.reply(false, if (uppercase) text.uppercase() else text)
        }

        override suspend fun convertToInteractionsArguments(context: LegacyMessageCommandContext, args: List<String>): Map<OptionReference<*>, Any?>? {
            if (args.isEmpty()) {
                context.reply(false, context.i18nContext.get(I18nKeysData.Commands.Echo.Usage(context.event.message.contentRaw.trim())))
                return null
            }

            return mapOf(options.text to args.joinToString(" "))
        }
    }
}
