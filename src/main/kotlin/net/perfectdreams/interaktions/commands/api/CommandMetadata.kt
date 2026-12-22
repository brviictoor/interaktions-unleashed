package net.perfectdreams.interaktions.commands.api

public class MetadataKey<T>(public val name: String)

public class CommandMetadata private constructor(
    private val data: Map<MetadataKey<*>, Any?>
) {
    @Suppress("UNCHECKED_CAST")
    public operator fun <T> get(key: MetadataKey<T>): T? = data[key] as T?

    public fun <T> with(key: MetadataKey<T>, value: T): CommandMetadata = CommandMetadata(data + (key to value))

    public companion object {
        public val EMPTY: CommandMetadata = CommandMetadata(emptyMap())
    }
}