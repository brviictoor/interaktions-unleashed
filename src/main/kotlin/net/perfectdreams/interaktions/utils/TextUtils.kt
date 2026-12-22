package net.perfectdreams.interaktions.utils

import java.net.URLEncoder
import java.text.MessageFormat
import java.text.Normalizer
import net.dv8tion.jda.api.entities.MessageEmbed
import net.dv8tion.jda.api.EmbedBuilder
import java.util.regex.Pattern

internal object TextUtils {
    // https://stackoverflow.com/a/60010299/7271796
    private val camelRegex = "(?<=[a-zA-Z])[A-Z]".toRegex()
    private val snakeRegex = "_[a-zA-Z]".toRegex()
    private val kebabRegex = "-[a-zA-Z]".toRegex()
    private val markdownUrlsRegex = Regex("\\[(.+?)]\\((<?https?://.+?>?)\\)(!|\\.|\\.\\.\\.|\\?|;|:)?")
    val URL_WITH_OPTIONAL_HTTP_PATTERN = Pattern.compile("(https?:\\/\\/)?[-a-zA-Z0-9@:%._+~#=]{2,256}\\.[A-z]{2,7}\\b([-a-zA-Z0-9@:%_+.~#?&/=]*)")

    // String extensions
    fun camelToSnakeCase(string: String) = camelRegex.replace(string) {
        "_${it.value}"
    }.lowercase()

    fun snakeToLowerCamelCase(string: String) = snakeRegex.replace(string) {
        it.value.replace("_","")
            .uppercase()
    }

    fun kebabToLowerCamelCase(string: String) = kebabRegex.replace(string) {
        it.value.replace("-","")
            .uppercase()
    }

    fun snakeToUpperCamelCase(string: String) = snakeToLowerCamelCase(string).capitalize()

    /**
     * Shortens [this] to [maxLength], if the text would overflow, [suffix] is appended to the end of the string
     */
    fun String.shortenWithEllipsis(maxLength: Int, suffix: String = "..."): String {
        if (this.length >= maxLength)
            return this.take(maxLength - suffix.length) + suffix
        return this
    }

    /**
     * Strips code backticks from [this] and then [shortenWithEllipsis]
     */
    fun String.shortenAndStripCodeBackticks(maxLength: Int, suffix: String = "..."): String =
        this.stripCodeBackticks().shortenWithEllipsis(maxLength, suffix)

    /**
     * Strips code backticks from [this]
     */
    fun String.stripCodeBackticks(): String {
        return this.replace("`", "")
    }

    /**
     * Strips new lines from [this]
     */
    fun String.stripNewLines() = this.replace(Regex("[\\r\\n]"), "")

    /**
     * Converts Markdown links with label such as "[link here](https://loritta.website/)" to "link here https://loritta.website/"
     *
     * Links that have punctuation after the link, such as "[link here](https://loritta.website/)!" are converted to "link here! https://loritta.website/"
     *
     * Useful to convert messages to something that can be sent within bot messages that aren't within a webhook/interaction!
     */
    fun String.convertMarkdownLinksWithLabelsToPlainLinks(): String {
        return this.replace(markdownUrlsRegex) {
            val punctuation = it.groupValues[3]
            if (punctuation.isNotEmpty()) {
                "${it.groupValues[1]}${it.groupValues[3]} ${it.groupValues[2]}"
            } else {
                "${it.groupValues[1]} ${it.groupValues[2]}"
            }
        }
    }


    fun String.encodeToUrl(enc: String = "UTF-8"): String {
        return URLEncoder.encode(this, enc)
    }

    fun String.stripCodeMarks(): String {
        return this.replace("`", "")
    }

    fun String.stripZeroWidthSpace(): String {
        return this.replace("\u200B", "")
    }

    fun String.msgFormat(vararg arguments: Any?): String {
        return MessageFormat.format(this, *arguments)
    }

    fun String.f(vararg arguments: Any?): String {
        return msgFormat(*arguments)
    }

    fun String.substringIfNeeded(range: IntRange = 0 until 2000, suffix: String = "..."): String {
        if (this.isEmpty()) {
            return this
        }

        if (this.length - 1 in range)
            return this

        // We have a Math.max to avoid issues when the string is waaaay too small, causing the range.last - suffix.length be negative
        return this.substring(range.start .. Math.max(0, range.last - suffix.length)) + suffix
    }

    fun String.escapeMentions(): String {
        return this.replace(Regex("\\\\+@"), "@").replace("@", "@\u200B")
    }

    fun String.normalize(): String {
        val normalizedString = Normalizer.normalize(this, Normalizer.Form.NFD)
        val regex = "\\p{InCombiningDiacriticalMarks}+".toRegex()
        return regex.replace(normalizedString, "")
    }

    fun String?.isValidUrl(): Boolean {
        if (this == null)
            return false
        else if (this.length > MessageEmbed.URL_MAX_LENGTH)
            return false
        else if (!EmbedBuilder.URL_PATTERN.matcher(this).matches())
            return false
        return true
    }
    
    fun String.stripLinks(): String {
		var output = this

		output = output
			.replace("\u200B", "")
			.replace("\\", "")
			.replace(URL_WITH_OPTIONAL_HTTP_PATTERN.toRegex(), "")

		return output
	}

    /**
     * Creates a string from all the elements separated using [separator].
     *
     * The [characterLimit] limits how many characters can be in the resulting list, the elements will be appended up to [characterLimit], removing any elements
     * that won't fit on the resulting string and, if truncated, it will be followed by the [truncated] string (which defaults to "...").
     */
    fun <T> Iterable<T>.joinToStringLimitedByCharacters(separator: CharSequence = ", ", characterLimit: Int, truncated: CharSequence = "...", transform: ((T) -> CharSequence)? = null): String {
        val builder = StringBuilder()
        val trueLimit = characterLimit - truncated.length
        var isFirst = true
        for (element in this) {
            val input = buildString {
                if (!isFirst) {
                    this.append(separator)
                }
                this.append(transform?.invoke(element) ?: element)
            }

            if (builder.length + input.length > trueLimit) {
                // Too long, bail out!
                builder.append(truncated)
                break
            }

            // It fits! Append to the builder
            builder.append(input)
            isFirst = false
        }

        return builder.toString()
    }
}
