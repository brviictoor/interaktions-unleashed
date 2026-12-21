package net.perfectdreams.interaktions.commands.autocomplete

fun interface AutocompleteExecutor<T> {
    suspend fun execute(
        context: AutocompleteContext
    ): Map<String, T>
}
