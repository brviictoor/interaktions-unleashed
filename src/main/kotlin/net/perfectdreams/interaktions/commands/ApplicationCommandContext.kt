package net.perfectdreams.interaktions.commands

import net.perfectdreams.interaktions.InteraKTions
import net.dv8tion.jda.api.events.interaction.command.GenericCommandInteractionEvent
import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.interaktions.InteractionContext
import net.perfectdreams.interaktions.UnleashedMentions

/**
 * Context of the executed command
 */
public class ApplicationCommandContext(
    interaktions: InteraKTions,
    i18nContext: I18nContext,
    public val event: GenericCommandInteractionEvent,
    override val rootDeclaration: ExecutableApplicationCommandDeclaration,
    override val commandDeclaration: ExecutableApplicationCommandDeclaration
) : InteractionContext(
    interaktions,
    i18nContext,
    UnleashedMentions(
        event.options.flatMap { it.mentions.users },
        event.options.flatMap { it.mentions.channels },
        event.options.flatMap { it.mentions.customEmojis },
        event.options.flatMap { it.mentions.roles }
    ),
    event
), CommandContext