package net.perfectdreams.interaktions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class HoconConfigTest {
    @Test
    fun `reads every setting`() {
        val config = InteraKTionsConfig.fromHocon(
            """
            token = "abc"
            languages { default-language-id = "pt", path = "/i18n/" }
            commands { guild-ids = [1, 2], register-globally = true, delete-unknown-commands = false }
            message-commands { enabled = false, prefix = "?" }
            messages {
                error = "Oops"
                missing-bot-permissions = "Missing {permissions}"
                subcommand-required = "Use {subcommands}"
            }
            """.trimIndent()
        )

        assertEquals("abc", config.token)
        assertEquals("pt", config.languages.defaultLanguageId)
        assertEquals("/i18n/", config.languages.path)
        assertEquals(setOf(1L, 2L), config.commands.guildIds)
        assertEquals(true, config.commands.registerGlobally)
        assertFalse(config.commands.deleteUnknownCommands)
        assertFalse(config.messageCommands.enabled)
        assertEquals("?", config.messageCommands.prefix)

        val interaktions = testInteraKTions()
        val i18nContext = interaktions.languageManager.defaultI18nContext
        assertEquals("Oops", config.messages.error(i18nContext))
        assertEquals("Missing `Ban Members`", config.messages.missingBotPermissions(i18nContext, "`Ban Members`"))
        assertEquals("Use `!a`, `!b`", config.messages.subcommandRequired(i18nContext, listOf("!a", "!b")))
        interaktions.shutdown()
    }

    @Test
    fun `missing keys keep the defaults`() {
        val config = InteraKTionsConfig.fromHocon("message-commands { prefix = \"+\" }")

        assertNull(config.token)
        assertEquals("en", config.languages.defaultLanguageId)
        assertEquals(emptySet(), config.commands.guildIds)
        assertNull(config.commands.registerGlobally)
        assertEquals("+", config.messageCommands.prefix)
    }

    @Test
    fun `unset environment variables are skipped`() {
        val config = InteraKTionsConfig.fromHocon("token = \${?INTERAKTIONS_TEST_UNSET_VARIABLE}")

        assertNull(config.token)
    }
}
