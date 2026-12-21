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
import java.util.UUID

/**
 * Uses plain strings instead of translation keys, so it looks the same in every language
 */
class DiceCommand : SlashCommandDeclarationWrapper {
    override fun command() = slashCommand("dice", "Rolls a dice", UUID.fromString("c4e7a1b2-5d3f-4e6a-8b9c-1d2e3f4a5b6c")) {
        enableLegacyMessageSupport = true
        alternativeLegacyLabels.add("roll")
        metadata(TestBotMetadata.CATEGORY, "Fun")
        executor = DiceExecutor()
    }

    class DiceExecutor : SlashCommandExecutor(), LegacyMessageCommandExecutor {
        inner class Options : ApplicationCommandOptions() {
            val sides = optionalLong("sides", "How many sides the dice has (default: 6)", 2L..1000L)
        }

        override val options = Options()

        override suspend fun execute(context: UnleashedContext, args: SlashCommandArguments) {
            val sides = args[options.sides] ?: 6L
            val result = (1..sides).random()

            context.reply(false, "🎲 ${context.user.asMention} rolled a d$sides and got **$result**!")
        }

        override suspend fun convertToInteractionsArguments(context: LegacyMessageCommandContext, args: List<String>): Map<OptionReference<*>, Any?>? {
            val rawSides = args.firstOrNull() ?: return mapOf(options.sides to null)
            val sides = rawSides.toLongOrNull()

            if (sides == null || sides !in 2L..1000L) {
                context.reply(false, "❌ `$rawSides` is not a valid number of sides! Use a number between 2 and 1000.")
                return null
            }

            return mapOf(options.sides to sides)
        }
    }
}
