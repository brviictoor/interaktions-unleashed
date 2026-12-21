package net.perfectdreams.interaktions.commands.api

class MetadataKey<T>(val name: String)

class CommandMetadata private constructor(
    private val data: Map<MetadataKey<*>, Any?>
) {
    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(key: MetadataKey<T>): T? = data[key] as T?

    fun <T> with(key: MetadataKey<T>, value: T) = CommandMetadata(data + (key to value))

    companion object {
        val EMPTY = CommandMetadata(emptyMap())
    }
}