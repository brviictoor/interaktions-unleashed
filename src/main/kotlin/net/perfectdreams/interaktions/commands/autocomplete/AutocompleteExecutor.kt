package net.perfectdreams.interaktions.commands.autocomplete

public fun interface AutocompleteExecutor<T> {
    public suspend fun execute(
        context: AutocompleteContext
    ): Map<String, T>
}
