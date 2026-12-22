package net.perfectdreams.interaktions.components

import dev.minn.jda.ktx.coroutines.await
import dev.minn.jda.ktx.interactions.components.asDisabled
import dev.minn.jda.ktx.messages.InlineMessage
import dev.minn.jda.ktx.messages.MessageEdit
import net.dv8tion.jda.api.components.Component
import net.dv8tion.jda.api.components.ModalTopLevelComponent
import net.dv8tion.jda.api.components.actionrow.ActionRow
import net.dv8tion.jda.api.components.buttons.Button
import net.dv8tion.jda.api.entities.Message
import net.dv8tion.jda.api.entities.emoji.Emoji
import net.dv8tion.jda.api.modals.Modal
import net.dv8tion.jda.api.interactions.InteractionHook
import net.dv8tion.jda.api.interactions.components.ComponentInteraction
import net.dv8tion.jda.api.utils.messages.MessageEditData
import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.interaktions.InteraKTions
import net.perfectdreams.interaktions.InteractionContext
import net.perfectdreams.interaktions.UnleashedComponentId
import net.perfectdreams.interaktions.UnleashedHook
import net.perfectdreams.interaktions.UnleashedMentions
import net.perfectdreams.interaktions.modals.ModalArguments
import net.perfectdreams.interaktions.modals.ModalContext
import net.perfectdreams.interaktions.styled
import java.util.UUID
import java.util.concurrent.CompletableFuture
import net.perfectdreams.interaktions.InteractivityManager

/**
 * Context of the executed command
 */
public class ComponentContext(
    interaktions: InteraKTions,
    i18nContext: I18nContext,
    public val event: ComponentInteraction
) : InteractionContext(interaktions, i18nContext, UnleashedMentions(emptyList(), emptyList(), emptyList(), emptyList()), event) {
    public suspend fun deferEdit(): InteractionHook = event.deferEdit().await()

    public suspend fun deferEditAsync(): CompletableFuture<InteractionHook> = event.deferEdit().submit()

    /**
     * Edits the message that invoked the action
     */
    public suspend inline fun editMessage(isReplace: Boolean = false, action: InlineMessage<*>.() -> (Unit)): UnleashedHook = editMessage(isReplace, MessageEdit { action() })

    /**
     * Edits the message that invoked the action
     */
    public suspend inline fun editMessage(isReplace: Boolean = false, messageEditData: MessageEditData): UnleashedHook {
        return UnleashedHook.InteractionHook(event.editMessage(messageEditData).apply { this.isReplace = isReplace }.await())
    }

    /**
     * Defers the edit with [deferEdit] and edits the message with the result of the [action]
     */
    public suspend inline fun deferAndEditOriginal(action: InlineMessage<*>.() -> (Unit)): Message = deferAndEditOriginal(MessageEdit { action() })

    /**
     * Defers the edit with [deferEdit] and edits the message with the result of the [action]
     */
    public suspend inline fun deferAndEditOriginal(messageEditData: MessageEditData): Message {
        val hook = deferEdit()

        return hook.editOriginal(messageEditData).await()
    }

    public suspend fun updateMessageSetLoadingState(
        updateMessageContent: Boolean = !event.message.isUsingComponentsV2,
        disableComponents: Boolean = true,
        loadingEmoji: Emoji = Emoji.fromUnicode("⏳"),
        loadingText: String = "Loading..."
    ): InteractionHook {
        val hook = deferEdit()

        val builtMessage = MessageEdit {
            // We need to pass through the "useComponentsV2" flag
            this.useComponentsV2 = event.message.isUsingComponentsV2

            if (updateMessageContent)
                styled(loadingText, loadingEmoji.formatted)

            if (disableComponents) {
                if (this.useComponentsV2) {
                    // TODO: It would be cool to replace the button with the loading emoji like the non-components v2 codepath
                    //  However that is a bit harder to do here, because we need to loop through ALL components and, because the components are not mutable, we need to
                    //  "recreate" them manually
                    this.components += event.message.components.asDisabled()
                } else {
                    event.message.components.asDisabled().forEach {
                        if (it is ActionRow) {
                            this.actionRow(
                                it.components.map {
                                    if (it is Button && event.componentId == it.customId)
                                        it.withEmoji(loadingEmoji)
                                    else
                                        it
                                }
                            )
                        }
                    }
                }
            }
        }

        hook.editOriginal(builtMessage).await()
        return hook
    }

    /**
     * Edits the message in an async manner
     *
     * The edit is "async" because the job is submitted instead of awaited, useful if you want to edit the message while doing other work in parallel
     */
    public inline fun editMessageAsync(action: InlineMessage<*>.() -> (Unit)): CompletableFuture<InteractionHook> = editMessageAsync(MessageEdit { action() })

    /**
     * Edits the message in an async manner
     *
     * The edit is "async" because the job is submitted instead of awaited, useful if you want to edit the message while doing other work in parallel
     */
    public fun editMessageAsync(messageEditData: MessageEditData): CompletableFuture<InteractionHook> {
        return event.editMessage(messageEditData).submit()
    }

    /**
     * Invalidates the component callback
     *
     * If this component is invocated in the future, it will fail with "callback not found"!
     *
     * Useful if you are making a "one shot" component
     */
    public fun invalidateComponentCallback() {
        val componentId = UnleashedComponentId(event.componentId)

        val manager = interaktions.interactivityManager
        when (event.componentType) {
            Component.Type.BUTTON -> manager.buttonInteractionCallbacks.remove(componentId.uniqueId)
            Component.Type.STRING_SELECT -> manager.selectMenuInteractionCallbacks.remove(componentId.uniqueId)
            Component.Type.USER_SELECT,
            Component.Type.ROLE_SELECT,
            Component.Type.MENTIONABLE_SELECT,
            Component.Type.CHANNEL_SELECT -> manager.selectMenuEntityInteractionCallbacks.remove(componentId.uniqueId)
            // Other component types can't trigger a component interaction, so there is no callback to invalidate
            else -> {}
        }
    }

    public suspend fun sendModal(
        title: String,
        components: List<ModalTopLevelComponent>,
        callback: suspend (ModalContext, ModalArguments) -> (Unit)
    ) {
        val unleashedComponentId = UnleashedComponentId(UUID.randomUUID())
        interaktions.interactivityManager.modalCallbacks[unleashedComponentId.uniqueId] = InteractivityManager.ModalInteractionCallback(this.alwaysEphemeral, callback)

        event.replyModal(
            Modal.create(unleashedComponentId.toString(), title)
                .addComponents(components)
                .build()
        ).await()
    }
}
