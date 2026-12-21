package net.perfectdreams.interaktions.commands.autocomplete

import net.perfectdreams.interaktions.InteraKTions
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent
import net.perfectdreams.i18nhelper.core.I18nContext

class AutocompleteContext(
    val interaktions: InteraKTions,
    val i18nContext: I18nContext,
    val event: CommandAutoCompleteInteractionEvent
)
