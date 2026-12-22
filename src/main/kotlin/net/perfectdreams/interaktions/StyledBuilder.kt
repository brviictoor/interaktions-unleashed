package net.perfectdreams.interaktions

import dev.minn.jda.ktx.messages.InlineMessage

/**
 * Appends a styled message to the builder's message content.
 *
 * By default, styled formatting looks like this: `[prefix] **|** [content]`.
 *
 * If there's already content present in the builder, a new line will be inserted before the styled replied!
 *
 * @param content the content of the styled message
 * @param prefix  the emote prefix of the styled message
 */
public fun InlineMessage<*>.styled(content: String, prefix: String = "🔹") {
    val styled = createStyledContent(content, prefix)

    if (this.content != null) {
        this.content += "\n"
        this.content += styled
    } else {
        this.content = styled
    }
}

/**
 * Creates a styled content.
 *
 * By default, styled formatting looks like this: `[prefix] **|** [content]`.
 *
 * @param content the content of the styled message
 * @param prefix  the emote prefix of the styled message
 */
public fun createStyledContent(content: String, prefix: String = "🔹"): String = "$prefix **|** $content"
