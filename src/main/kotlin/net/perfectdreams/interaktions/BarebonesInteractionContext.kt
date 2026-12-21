package net.perfectdreams.interaktions

import net.dv8tion.jda.api.JDA
import dev.minn.jda.ktx.messages.MessageCreateBuilder
import net.dv8tion.jda.api.utils.messages.MessageCreateData
import dev.minn.jda.ktx.messages.InlineMessage
import net.dv8tion.jda.api.entities.Message
import net.dv8tion.jda.api.interactions.InteractionHook
import dev.minn.jda.ktx.coroutines.await

class BarebonesInteractionContext(
    val jda: JDA,
    val token: String
) {
    val hook = InteractionHook.from(jda, token)
    
    /**
     * Sends a message with the interaction token.
     */
    suspend fun reply(ephemeral: Boolean, block: suspend InlineMessage<MessageCreateData>.() -> Unit): Message? {
        val builtMessage = MessageCreateBuilder {
            block.invoke(this)
        }.build()

        return hook.setEphemeral(ephemeral)
            .sendMessage(builtMessage)
            .await()
    }
}
