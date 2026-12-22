package net.perfectdreams.interaktions.modals.options

import net.dv8tion.jda.api.components.label.Label
import net.dv8tion.jda.api.components.textinput.TextInput
import net.dv8tion.jda.api.components.textinput.TextInputStyle
import net.dv8tion.jda.api.interactions.modals.ModalMapping
import java.util.UUID

public sealed class ModalOptionReference<T>

public sealed class DiscordModalOptionReference<T>(
    public val label: String,
    public val required: Boolean
) : ModalOptionReference<T>() {
    public val name: String = UUID.randomUUID().toString()

    public abstract fun get(option: ModalMapping): T

    public abstract fun toJDA(): Label
}

public class StringDiscordModalOptionReference<T>(
    label: String,
    public val style: TextInputStyle,
    public val value: String?,
    required: Boolean,
    public val placeholder: String?,
    public val range: IntRange?
) : DiscordModalOptionReference<T>(label, required) {
    override fun get(option: ModalMapping): T {
        val value = option.asString

        // Discord, when using an optional option, sends down a "" string when the user has not filled it with anything
        //
        // To make the behavior consistent between slash command args and modal args, we will manually send down null if
        // we detect that the parameter is blank
        if (!required && value.isBlank())
            return null as T

        return value as T
    }

    override fun toJDA(): Label = Label.of(
        label,
        TextInput.create(name, style)
            .setValue(value)
            .setPlaceholder(placeholder)
            .setRequired(required)
            .apply {
                if (range != null)
                    setRequiredRange(range.first, range.last)
            }
            .build()
    )
}

// ===[ BUILDERS ]===
public fun modalString(label: String, style: TextInputStyle, value: String? = null, placeholder: String? = null, range: IntRange? = null): StringDiscordModalOptionReference<String> = StringDiscordModalOptionReference<String>(
    label,
    style,
    value,
    true,
    placeholder,
    range
)

public fun optionalModalString(label: String, style: TextInputStyle, value: String? = null, placeholder: String? = null, range: IntRange? = null): StringDiscordModalOptionReference<String?> = StringDiscordModalOptionReference<String?>(
    label,
    style,
    value,
    false,
    placeholder,
    range
)
