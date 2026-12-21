package net.perfectdreams.interaktions.modules

import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.interaktions.InteraKTions
import net.perfectdreams.interaktions.events.MessageEvent

/**
 * A module that processes messages around the legacy message command dispatch
 *
 * Modules with a higher [priority] run first, modules with the same priority run in the order they were registered.
 * Returning [MessageModuleResult.STOP_PROCESSING] skips the remaining modules of the same phase, and when returned
 * before the commands, it also skips the command dispatch and [onAfterCommands].
 */
interface MessageModule {
    val priority: Int
        get() = 0

    suspend fun onMessageReceived(context: MessageModuleContext): MessageModuleResult = MessageModuleResult.CONTINUE

    /**
     * Only called for messages sent in the last 15 minutes
     */
    suspend fun onMessageEdited(context: MessageModuleContext): MessageModuleResult = MessageModuleResult.CONTINUE

    /**
     * Called after the command dispatch of received messages and of edited messages that were actually edited by the user
     *
     * @param commandDispatched if the message ran a command
     */
    suspend fun onAfterCommands(context: MessageModuleContext, commandDispatched: Boolean): MessageModuleResult = MessageModuleResult.CONTINUE
}

enum class MessageModuleResult {
    CONTINUE,
    STOP_PROCESSING
}

class MessageModuleContext(
    val interaktions: InteraKTions,
    val event: MessageEvent,
    val i18nContext: I18nContext
)
