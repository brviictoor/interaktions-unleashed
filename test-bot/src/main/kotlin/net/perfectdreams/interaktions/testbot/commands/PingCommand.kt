package net.perfectdreams.interaktions.testbot.commands

import net.dv8tion.jda.api.components.actionrow.ActionRow
import net.dv8tion.jda.api.components.buttons.ButtonStyle
import net.perfectdreams.interaktions.UnleashedContext
import net.perfectdreams.interaktions.commands.LegacyMessageCommandContext
import net.perfectdreams.interaktions.commands.LegacyMessageCommandExecutor
import net.perfectdreams.interaktions.commands.SlashCommandArguments
import net.perfectdreams.interaktions.commands.SlashCommandDeclarationWrapper
import net.perfectdreams.interaktions.commands.SlashCommandExecutor
import net.perfectdreams.interaktions.commands.options.OptionReference
import net.perfectdreams.interaktions.commands.slashCommand
import net.perfectdreams.interaktions.testbot.i18n.I18nKeysData
import java.util.UUID

class PingCommand : SlashCommandDeclarationWrapper {
    override fun command() = slashCommand(I18nKeysData.Commands.Ping.Label, I18nKeysData.Commands.Ping.Description, UUID.fromString("6f0d3a52-58a4-4c43-9e0b-1f0c6c2a8b11")) {
        enableLegacyMessageSupport = true
        metadata(TestBotMetadata.CATEGORY, "Utilities")
        alternativeLegacyLabels.add("pong")
        executor = PingExecutor()
    }

    class PingExecutor : SlashCommandExecutor(), LegacyMessageCommandExecutor {
        override suspend fun execute(context: UnleashedContext, args: SlashCommandArguments) {
            val gatewayPing = context.jda.gatewayPing

            context.reply(false) {
                content = context.i18nContext.get(I18nKeysData.Commands.Ping.Response(gatewayPing))

                components += ActionRow.of(
                    context.interaktions.interactivityManager.buttonForUser(context.user.idLong, true, ButtonStyle.PRIMARY, context.i18nContext.get(I18nKeysData.Commands.Ping.Button)) {
                        it.reply(true, it.i18nContext.get(I18nKeysData.Commands.Ping.ButtonResponse(it.user.asMention)))
                    }
                )
            }
        }

        override suspend fun convertToInteractionsArguments(context: LegacyMessageCommandContext, args: List<String>): Map<OptionReference<*>, Any?> = LegacyMessageCommandExecutor.NO_ARGS
    }
}
