package net.perfectdreams.interaktions.testbot.modules

import dev.minn.jda.ktx.coroutines.await
import net.dv8tion.jda.api.entities.emoji.Emoji
import net.perfectdreams.interaktions.modules.MessageModule
import net.perfectdreams.interaktions.modules.MessageModuleContext
import net.perfectdreams.interaktions.modules.MessageModuleResult

/**
 * Reacts to greetings and stops "!ignore" messages before they reach the commands
 */
class GreetingModule : MessageModule {
    override val priority = 10

    private val greetings = setOf("hi", "hello", "oi", "olá")

    override suspend fun onMessageReceived(context: MessageModuleContext): MessageModuleResult {
        val content = context.event.message.contentRaw.lowercase()

        if (content.startsWith("!ignore"))
            return MessageModuleResult.STOP_PROCESSING

        if (content in greetings)
            context.event.message.addReaction(Emoji.fromUnicode("👋")).queue()

        return MessageModuleResult.CONTINUE
    }

    override suspend fun onMessageEdited(context: MessageModuleContext): MessageModuleResult {
        context.event.message.addReaction(Emoji.fromUnicode("✏️")).await()
        return MessageModuleResult.CONTINUE
    }
}
