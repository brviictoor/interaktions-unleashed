package net.perfectdreams.interaktions

import com.github.benmanes.caffeine.cache.Caffeine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import net.dv8tion.jda.api.components.buttons.Button
import net.dv8tion.jda.api.components.buttons.ButtonStyle
import net.dv8tion.jda.api.components.selections.EntitySelectMenu
import net.dv8tion.jda.api.components.selections.StringSelectMenu
import net.dv8tion.jda.api.entities.IMentionable
import net.dv8tion.jda.api.entities.User
import net.dv8tion.jda.api.entities.emoji.Emoji
import java.util.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration
import net.perfectdreams.interaktions.components.ComponentContext
import net.perfectdreams.interaktions.modals.ModalArguments
import net.perfectdreams.interaktions.modals.ModalContext

public class InteractivityManager internal constructor(private val interaktions: InteraKTions) {
    public companion object {
        // "Interaction tokens are valid for 15 minutes, meaning you can respond to an interaction within that amount of time."
        // However technically we don't care about the token invalidation time if a component is clicked
        public val INTERACTION_INVALIDATION_DELAY: Duration = 5.minutes
    }

    internal val buttonInteractionCallbacks = Caffeine
        .newBuilder()
        .expireAfterWrite(INTERACTION_INVALIDATION_DELAY.toJavaDuration())
        .build<UUID, ButtonInteractionCallback>()
        .asMap()
    internal val selectMenuInteractionCallbacks = Caffeine
        .newBuilder()
        .expireAfterWrite(INTERACTION_INVALIDATION_DELAY.toJavaDuration())
        .build<UUID, SelectMenuInteractionCallback>()
        .asMap()
    internal val selectMenuEntityInteractionCallbacks = Caffeine
        .newBuilder()
        .expireAfterWrite(INTERACTION_INVALIDATION_DELAY.toJavaDuration())
        .build<UUID, SelectMenuEntityInteractionCallback>()
        .asMap()
    internal val modalCallbacks = Caffeine
        .newBuilder()
        .expireAfterWrite(INTERACTION_INVALIDATION_DELAY.toJavaDuration())
        .build<UUID, ModalInteractionCallback>()
        .asMap()

    private suspend fun isTargetUser(context: ComponentContext, targetUserId: Long): Boolean {
        if (context.user.idLong == targetUserId)
            return true

        context.reply(true) {
            styled(interaktions.config.messages.wrongUser(context, targetUserId), "🚫")
        }
        return false
    }

    /**
     * Creates an interactive button
     */
    public fun buttonForUser(
        targetUser: User,
        callbackAlwaysEphemeral: Boolean,
        style: ButtonStyle,
        label: String = "",
        builder: (JDAButtonBuilder).() -> (Unit) = {},
        callback: suspend (ComponentContext) -> (Unit)
    ): Button = buttonForUser(targetUser.idLong, callbackAlwaysEphemeral, style, label, builder, callback)

    /**
     * Creates an interactive button, the ID in the [button] will be replaced with a [UnleashedComponentId]
     */
    public fun buttonForUser(
        targetUser: User,
        callbackAlwaysEphemeral: Boolean,
        button: Button,
        callback: suspend (ComponentContext) -> (Unit)
    ): Button = buttonForUser(targetUser.idLong, callbackAlwaysEphemeral, button, callback)

    /**
     * Creates an interactive button
     */
    public fun buttonForUser(
        targetUserId: Long,
        callbackAlwaysEphemeral: Boolean,
        style: ButtonStyle,
        label: String = "",
        builder: (JDAButtonBuilder).() -> (Unit) = {},
        callback: suspend (ComponentContext) -> (Unit)
    ): Button = button(
        callbackAlwaysEphemeral,
        style,
        label,
        builder
    ) {
        if (isTargetUser(it, targetUserId))
            callback.invoke(it)
    }

    /**
     * Creates an interactive button, the ID in the [button] will be replaced with a [UnleashedComponentId]
     */
    public fun buttonForUser(
        targetUserId: Long,
        callbackAlwaysEphemeral: Boolean,
        button: Button,
        callback: suspend (ComponentContext) -> (Unit)
    ): Button = button(
        callbackAlwaysEphemeral,
        button
    ) {
        if (isTargetUser(it, targetUserId))
            callback.invoke(it)
    }

    /**
     * Creates an interactive button
     */
    public fun button(
        callbackAlwaysEphemeral: Boolean,
        style: ButtonStyle,
        label: String = "",
        builder: (JDAButtonBuilder).() -> (Unit) = {},
        callback: suspend (ComponentContext) -> (Unit)
    ): Button = button(
        callbackAlwaysEphemeral,
        UnleashedButton.of(style, label, null)
            .let {
                JDAButtonBuilder(it).apply(builder).button
            },
        callback
    )

    /**
     * Creates an interactive button, the ID in the [button] will be replaced with a [UnleashedComponentId]
     */
    public fun button(
        callbackAlwaysEphemeral: Boolean,
        button: Button,
        callback: suspend (ComponentContext) -> (Unit)
    ): Button {
        val buttonId = UUID.randomUUID()
        buttonInteractionCallbacks[buttonId] = ButtonInteractionCallback(callbackAlwaysEphemeral, callback)
        return button
            .withCustomId(UnleashedComponentId(buttonId).toString())
    }

    /**
     * Creates an disabled button
     */
    public fun disabledButton(
        style: ButtonStyle,
        label: String = "",
        builder: (JDAButtonBuilder).() -> (Unit) = {}
    ): Button {
        val buttonId = UUID.randomUUID()
        // In recent JDA updates, JDA trips a check if the label && emoji are empty
        // This is bad for us, because we use this as a builder and, in some things, we set the emoji after the button is created, which
        // completely borks out any buttons that have an empty label + button
        //
        // To work around this, we set a " " label to bypass the check
        // This MUST be refactored later, because if JDA changes the check again, this WILL break!
        return Button.of(style, "disabled:$buttonId", label.let { if (it.isEmpty()) " " else it })
            .let {
                JDAButtonBuilder(it).apply(builder)
                    .apply {
                        disabled = true
                    }
                    .button
            }
    }

    /**
     * Creates an interactive select menu
     */
    public fun stringSelectMenuForUser(
        targetUser: User,
        callbackAlwaysEphemeral: Boolean,
        builder: (StringSelectMenu.Builder).() -> (Unit) = {},
        callback: suspend (ComponentContext, List<String>) -> (Unit)
    ): StringSelectMenu = stringSelectMenuForUser(targetUser.idLong, callbackAlwaysEphemeral, builder, callback)

    /**
     * Creates an interactive select menu
     */
    public fun stringSelectMenuForUser(
        targetUserId: Long,
        callbackAlwaysEphemeral: Boolean,
        builder: (StringSelectMenu.Builder).() -> (Unit) = {},
        callback: suspend (ComponentContext, List<String>) -> (Unit)
    ): StringSelectMenu = stringSelectMenu(
        callbackAlwaysEphemeral,
        builder
    ) { context, strings ->
        if (isTargetUser(context, targetUserId))
            callback.invoke(context, strings)
    }

    /**
     * Creates an interactive select menu
     */
    public fun stringSelectMenu(
        callbackAlwaysEphemeral: Boolean,
        builder: (StringSelectMenu.Builder).() -> (Unit) = {},
        callback: suspend (ComponentContext, List<String>) -> (Unit)
    ): StringSelectMenu {
        val buttonId = UUID.randomUUID()
        selectMenuInteractionCallbacks[buttonId] = SelectMenuInteractionCallback(callbackAlwaysEphemeral, callback)
        return StringSelectMenu.create(UnleashedComponentId(buttonId).toString())
            .apply(builder)
            .build()
    }

    /**
     * Creates an interactive select menu
     */
    public fun entitySelectMenuForUser(
        targetUser: User,
        types: List<EntitySelectMenu.SelectTarget>,
        callbackAlwaysEphemeral: Boolean,
        builder: (EntitySelectMenu.Builder).() -> (Unit) = {},
        callback: suspend (ComponentContext, List<IMentionable>) -> (Unit)
    ): EntitySelectMenu = entitySelectMenuForUser(targetUser.idLong, types, callbackAlwaysEphemeral, builder, callback)

    /**
     * Creates an interactive select menu
     */
    public fun entitySelectMenuForUser(
        targetUserId: Long,
        types: List<EntitySelectMenu.SelectTarget>,
        callbackAlwaysEphemeral: Boolean,
        builder: (EntitySelectMenu.Builder).() -> (Unit) = {},
        callback: suspend (ComponentContext, List<IMentionable>) -> (Unit)
    ): EntitySelectMenu = entitySelectMenu(
        callbackAlwaysEphemeral,
        types,
        builder
    ) { context, strings ->
        if (isTargetUser(context, targetUserId))
            callback.invoke(context, strings)
    }

    /**
     * Creates an interactive select menu
     */
    public fun entitySelectMenu(
        callbackAlwaysEphemeral: Boolean,
        types: List<EntitySelectMenu.SelectTarget>,
        builder: (EntitySelectMenu.Builder).() -> (Unit) = {},
        callback: suspend (ComponentContext, List<IMentionable>) -> (Unit)
    ): EntitySelectMenu {
        val buttonId = UUID.randomUUID()
        selectMenuEntityInteractionCallbacks[buttonId] = SelectMenuEntityInteractionCallback(callbackAlwaysEphemeral, callback)
        return EntitySelectMenu.create(UnleashedComponentId(buttonId).toString(), types)
            .apply(builder)
            .build()
    }

    public class JDAButtonBuilder(internal var button: Button) {
        // https://youtrack.jetbrains.com/issue/KT-6519
        @get:JvmSynthetic // Hide from Java callers
        public var emoji: Emoji
            @Deprecated("", level = DeprecationLevel.ERROR) // Prevent Kotlin callers
            get() = throw UnsupportedOperationException()
            set(value) {
                button = button.withEmoji(value)
            }

        public var disabled: Boolean
            get() = button.isDisabled
            set(value) {
                this.button = button.withDisabled(value)
            }
    }

    internal data class ButtonInteractionCallback(
        /**
         * If true, the created context will always be ephemeral
         */
        val alwaysEphemeral: Boolean,
        val callback: suspend (ComponentContext) -> (Unit)
    )

    internal data class SelectMenuInteractionCallback(
        /**
         * If true, the created context will always be ephemeral
         */
        val alwaysEphemeral: Boolean,
        val callback: suspend (ComponentContext, List<String>) -> (Unit)
    )

    internal data class SelectMenuEntityInteractionCallback(
        /**
         * If true, the created context will always be ephemeral
         */
        val alwaysEphemeral: Boolean,
        val callback: suspend (ComponentContext, List<IMentionable>) -> (Unit)
    )

    internal data class ModalInteractionCallback(
        /**
         * If true, the created context will always be ephemeral
         */
        val alwaysEphemeral: Boolean,
        val callback: suspend (ModalContext, ModalArguments) -> (Unit)
    )
}
