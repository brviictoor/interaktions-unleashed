package net.perfectdreams.interaktions

import net.perfectdreams.interaktions.commands.LegacyMessageCommandContext
import net.perfectdreams.interaktions.listeners.MessageListener
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MessagePrefixTest {
    private fun remove(content: String, prefix: String) = MessageListener.removeCommandPrefix(content, prefix, "123")

    @Test
    fun `bot mention as the prefix`() {
        assertEquals("ping", remove("<@123> ping", "<@123>"))
        assertEquals("ping", remove("<@!123> ping", "<@123>"))
        assertEquals("ping", remove("<@123>ping", "<@123>"))
        assertEquals("ping", remove("<@123> ping", "<@123> "))
    }

    @Test
    fun `bot mention with another prefix`() {
        assertEquals("ping", remove("<@123> ping", "!"))
        assertEquals("echo a  b", remove("!echo a  b", "!"))
    }

    @Test
    fun `prefix with a space`() {
        assertEquals("ping", remove("hey bot ping", "hey bot "))
    }

    @Test
    fun `the bot is only a mentioned user when it is in the arguments`() {
        assertFalse(LegacyMessageCommandContext.isUserInArguments(emptyList(), 123L))
        assertFalse(LegacyMessageCommandContext.isUserInArguments(listOf("<@456>"), 123L))
        assertTrue(LegacyMessageCommandContext.isUserInArguments(listOf("<@456>", "<@123>"), 123L))
        assertTrue(LegacyMessageCommandContext.isUserInArguments(listOf("<@!123>"), 123L))
    }

    @Test
    fun `messages without a command`() {
        assertNull(remove("<@123>", "<@123>"))
        assertNull(remove("!", "!"))
        assertNull(remove("<@456> ping", "<@123>"))
        assertNull(remove("ping", "!"))
        assertNull(remove("ping", ""))
    }
}
