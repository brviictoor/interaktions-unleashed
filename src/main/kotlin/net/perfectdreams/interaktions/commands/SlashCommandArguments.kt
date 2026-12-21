package net.perfectdreams.interaktions.commands

import net.perfectdreams.interaktions.commands.options.OptionReference

class SlashCommandArguments(private val event: SlashCommandArgumentsSource) {
    operator fun <T> get(argument: OptionReference<T>) = event[argument]
}