package net.perfectdreams.interaktions

import net.dv8tion.jda.api.interactions.commands.OptionType
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CommandManagerTest {
    private val interaktions = testInteraKTions()
    private val manager = interaktions.commandManager

    @AfterTest
    fun shutdown() = interaktions.shutdown()

    @Test
    fun `legacy paths include labels, aliases, subcommands and absolute paths`() {
        interaktions.register(PingCommand(), UserCommand())

        assertEquals(setOf("ping", "pong", "user", "user avatar", "avatar"), interaktions.legacyCommandPaths)
        assertEquals(2, manager.maxLegacyPathDepth)
    }

    @Test
    fun `legacy lookup ignores case and points to the subcommand`() {
        interaktions.register(UserCommand())

        val pair = manager.findLegacyCommandByPath("USER Avatar")!!
        assertEquals("user", pair.rootDeclaration.name.resolve(interaktions.languageManager.defaultI18nContext))
        assertSame(pair.slashDeclaration, manager.findLegacyCommandByPath("avatar")!!.slashDeclaration)
        assertNull(manager.findLegacyCommandByPath("user banner"))
    }

    @Test
    fun `legacy support requires legacy executors`() {
        assertFailsWith<IllegalStateException> {
            interaktions.register(SlashOnlyLegacyCommand())
        }
    }

    @Test
    fun `slash commands are found by their full name`() {
        interaktions.register(UserCommand())

        assertTrue(manager.findSlashCommandByFullCommandName("user avatar") != null)
        assertEquals(1, interaktions.slashCommands.size)
    }

    @Test
    fun `declarations convert to JDA command data`() {
        interaktions.register(OptionsCommand())

        val data = manager.convertDeclarationToJDA(interaktions.slashCommands.single())
        assertEquals("options", data.name)
        assertEquals("Has options", data.description)

        val (text, count) = data.options
        assertEquals(OptionType.STRING, text.type)
        assertTrue(text.isRequired)
        assertEquals(1, text.minLength)
        assertEquals(100, text.maxLength)
        assertEquals(OptionType.INTEGER, count.type)
        assertTrue(!count.isRequired)
        assertEquals(10, count.maxValue?.toInt())
    }

    @Test
    fun `metadata is kept on the declaration`() {
        interaktions.register(PingCommand())

        assertEquals("Utilities", interaktions.slashCommands.single().metadata[CATEGORY])
    }
}
