package net.perfectdreams.interaktions

import net.dv8tion.jda.api.entities.Message
import net.dv8tion.jda.api.utils.messages.MessageEditData
import dev.minn.jda.ktx.messages.InlineMessage
import net.dv8tion.jda.api.interactions.InteractionHook
import dev.minn.jda.ktx.coroutines.await
import dev.minn.jda.ktx.messages.MessageEdit

/**
 * An interaction message that supports initial interaction message (which does NOT have the message data) and follow-up messages (which DO have the message data)
 */
public interface InteractionMessage {
    /**
     * Retrieves the original interaction message.
     *
     * **Does not work with ephemeral messages!**
     */
    public suspend fun retrieveOriginal(): Message

    public suspend fun editMessage(builder: suspend InlineMessage<MessageEditData>.() -> (Unit)): Message

    public class InitialInteractionMessage(public val hook: InteractionHook) : InteractionMessage {
        override suspend fun retrieveOriginal(): Message = hook.retrieveOriginal().await()

        override suspend fun editMessage(builder: suspend InlineMessage<MessageEditData>.() -> Unit): Message = hook.editOriginal(
            MessageEdit {
                builder()
            }
        ).await()
    }

    public class FollowUpInteractionMessage(public val message: Message) : InteractionMessage {
        override suspend fun retrieveOriginal(): Message = message

        override suspend fun editMessage(builder: suspend InlineMessage<MessageEditData>.() -> Unit): Message = message.editMessage(
            MessageEdit {
                builder()
            }
        ).await()
    }
}
