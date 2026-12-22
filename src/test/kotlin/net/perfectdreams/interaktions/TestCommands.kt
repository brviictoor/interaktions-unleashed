package net.perfectdreams.interaktions

import net.perfectdreams.interaktions.commands.LegacyMessageCommandContext
import net.perfectdreams.interaktions.commands.LegacyMessageCommandExecutor
import net.perfectdreams.interaktions.commands.SlashCommandArguments
import net.perfectdreams.interaktions.commands.SlashCommandDeclarationWrapper
import net.perfectdreams.interaktions.commands.SlashCommandExecutor
import net.perfectdreams.interaktions.commands.api.MetadataKey
import net.perfectdreams.interaktions.commands.options.ApplicationCommandOptions
import net.perfectdreams.interaktions.commands.options.OptionReference
import net.perfectdreams.interaktions.commands.slashCommand
import java.util.UUID

internal fun testInteraKTions(block: InteraKTionsConfig.() -> Unit = {}): InteraKTions = InteraKTions(block)

internal val CATEGORY = MetadataKey<String>("category")

internal open class NoopExecutor : SlashCommandExecutor() {
    override suspend fun execute(context: UnleashedContext, args: SlashCommandArguments) {}
}

internal class LegacyNoopExecutor : NoopExecutor(), LegacyMessageCommandExecutor {
    override suspend fun convertToInteractionsArguments(context: LegacyMessageCommandContext, args: List<String>): Map<OptionReference<*>, Any?> = emptyMap()
}

internal class OptionsExecutor : NoopExecutor() {
    inner class Options : ApplicationCommandOptions() {
        val text = string("text", "Some text", 1..100)
        val count = optionalLong("count", "How many", 1L..10L)
    }

    override val options: Options = Options()
}

internal class PingCommand : SlashCommandDeclarationWrapper {
    override fun command() = slashCommand("ping", "Pong!", UUID.randomUUID()) {
        enableLegacyMessageSupport = true
        alternativeLegacyLabels.add("pong")
        metadata(CATEGORY, "Utilities")
        executor = LegacyNoopExecutor()
    }
}

internal class UserCommand : SlashCommandDeclarationWrapper {
    override fun command() = slashCommand("user", "User commands", UUID.randomUUID()) {
        enableLegacyMessageSupport = true
        subcommand("avatar", "Shows the avatar", UUID.randomUUID()) {
            alternativeLegacyAbsoluteCommandPaths.add("avatar")
            executor = LegacyNoopExecutor()
        }
    }
}

internal class SlashOnlyLegacyCommand : SlashCommandDeclarationWrapper {
    override fun command() = slashCommand("broken", "Legacy without a legacy executor", UUID.randomUUID()) {
        enableLegacyMessageSupport = true
        executor = NoopExecutor()
    }
}

internal class OptionsCommand : SlashCommandDeclarationWrapper {
    override fun command() = slashCommand("Options", "Has options", UUID.randomUUID()) {
        executor = OptionsExecutor()
    }
}
