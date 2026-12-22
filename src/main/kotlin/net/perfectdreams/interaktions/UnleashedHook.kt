package net.perfectdreams.interaktions

import dev.minn.jda.ktx.messages.MessageEdit
import net.dv8tion.jda.api.utils.messages.MessageEditData
import dev.minn.jda.ktx.messages.InlineMessage
import dev.minn.jda.ktx.coroutines.await
import net.dv8tion.jda.api.entities.Message

public abstract class UnleashedHook {
    public class InteractionHook(public val jdaHook: net.dv8tion.jda.api.interactions.InteractionHook) : UnleashedHook() {
        public suspend fun editOriginal(message: MessageEditData): Message {
            return jdaHook.editOriginal(message).await()
        }

        public suspend fun editOriginal(message: InlineMessage<MessageEditData>.() -> (Unit)): Message = editOriginal(
            MessageEdit {
                message()
            }
        )
    }

    public class LegacyMessageHook : UnleashedHook()
}
