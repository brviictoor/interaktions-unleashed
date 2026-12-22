package net.perfectdreams.interaktions

import net.dv8tion.jda.api.interactions.DiscordLocale
import net.dv8tion.jda.api.requests.GatewayIntent
import net.perfectdreams.interaktions.modules.MessageModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InteraKTionsTest {
    private class Module(override val priority: Int) : MessageModule

    @Test
    fun `message commands add their listener and intents`() {
        val withMessages = testInteraKTions()
        val withoutMessages = testInteraKTions { messageCommands { enabled = false } }

        assertEquals(2, withMessages.eventListeners.size)
        assertTrue(GatewayIntent.MESSAGE_CONTENT in withMessages.requiredIntents)
        assertEquals(1, withoutMessages.eventListeners.size)
        assertTrue(withoutMessages.requiredIntents.isEmpty())

        withMessages.shutdown()
        withoutMessages.shutdown()
    }

    @Test
    fun `modules run from the highest priority, ties keep registration order`() {
        val interaktions = testInteraKTions()
        val low = Module(-10)
        val first = Module(0)
        val second = Module(0)
        val high = Module(10)

        interaktions.registerModule(low, first)
        interaktions.registerModule(high, second)
        assertEquals(listOf(high, first, second, low), interaktions.messageListener.modules)

        interaktions.unregisterModule(first)
        assertEquals(listOf(high, second, low), interaktions.messageListener.modules)
        interaktions.shutdown()
    }

    @Test
    fun `unknown locales are not remembered`() {
        val interaktions = testInteraKTions()

        interaktions.rememberUserLocale(1L, DiscordLocale.UNKNOWN)
        assertNull(interaktions.getLastKnownUserLocale(1L))

        interaktions.rememberUserLocale(1L, DiscordLocale.PORTUGUESE_BRAZILIAN)
        assertEquals(DiscordLocale.PORTUGUESE_BRAZILIAN, interaktions.getMessageLocale(1L, null))
        interaktions.shutdown()
    }

    @Test
    fun `global registration follows guildIds unless set`() {
        val commands = InteraKTionsConfig().commands
        assertTrue(commands.registersGlobally)

        commands.guildIds = setOf(1L)
        assertFalse(commands.registersGlobally)

        commands.registerGlobally = true
        assertTrue(commands.registersGlobally)
    }

    @Test
    fun `runtime guild changes keep global registration as it was`() {
        val global = InteraKTionsConfig().commands
        global.addGuildId(1L)
        assertEquals(setOf(1L), global.guildIds)
        assertTrue(global.registersGlobally)

        val guildOnly = InteraKTionsConfig().commands.apply { guildIds = setOf(1L) }
        guildOnly.removeGuildId(1L)
        assertEquals(emptySet(), guildOnly.guildIds)
        assertFalse(guildOnly.registersGlobally)
    }

    @Test
    fun `connect needs a token`() {
        val interaktions = testInteraKTions()
        assertFailsWith<IllegalStateException> { interaktions.connect() }
        interaktions.shutdown()
    }
}
