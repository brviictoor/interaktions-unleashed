package net.perfectdreams.interaktions.commands

import net.perfectdreams.interaktions.commands.options.OptionReference

public class SlashCommandArguments(private val event: SlashCommandArgumentsSource) {
    public operator fun <T> get(argument: OptionReference<T>): T = event[argument]
}