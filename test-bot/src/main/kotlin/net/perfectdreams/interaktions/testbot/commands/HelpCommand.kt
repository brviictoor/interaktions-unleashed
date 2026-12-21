package net.perfectdreams.interaktions.testbot.commands

import dev.minn.jda.ktx.messages.Embed
import net.perfectdreams.interaktions.UnleashedContext
import net.perfectdreams.interaktions.commands.LegacyMessageCommandContext
import net.perfectdreams.interaktions.commands.LegacyMessageCommandExecutor
import net.perfectdreams.interaktions.commands.SlashCommandArguments
import net.perfectdreams.interaktions.commands.SlashCommandDeclarationWrapper
import net.perfectdreams.interaktions.commands.SlashCommandExecutor
import net.perfectdreams.interaktions.commands.options.OptionReference
import net.perfectdreams.interaktions.commands.slashCommand
import java.util.UUID

/**
 * Lists the registered commands grouped by the [TestBotMetadata.CATEGORY] metadata
 */
class HelpCommand : SlashCommandDeclarationWrapper {
    override fun command() = slashCommand("help", "Lists the bot's commands", UUID.fromString("7f3a9c2e-1b4d-4e8f-9a6b-2c5d8e1f4a7b")) {
        enableLegacyMessageSupport = true
        alternativeLegacyLabels.add("commands")
        metadata(TestBotMetadata.CATEGORY, "Utilities")
        executor = HelpExecutor()
    }

    class HelpExecutor : SlashCommandExecutor(), LegacyMessageCommandExecutor {
        override suspend fun execute(context: UnleashedContext, args: SlashCommandArguments) {
            val commands = context.interaktions.interactionsListener.manager.slashCommands
                .filter { it.metadata[TestBotMetadata.HIDDEN] != true }
                .groupBy { it.metadata[TestBotMetadata.CATEGORY] ?: "Other" }
                .toSortedMap()

            context.reply(true) {
                embeds += Embed {
                    title = "Commands"
                    color = 0x3B82F6

                    for ((category, declarations) in commands) {
                        field(
                            category,
                            declarations.joinToString("\n") { "`/${it.name.resolve(context.i18nContext)}` ${it.description.resolve(context.i18nContext)}" },
                            false
                        )
                    }
                }
            }
        }

        override suspend fun convertToInteractionsArguments(context: LegacyMessageCommandContext, args: List<String>): Map<OptionReference<*>, Any?> = LegacyMessageCommandExecutor.NO_ARGS
    }
}
