package net.perfectdreams.interaktions

import net.dv8tion.jda.api.interactions.DiscordLocale
import net.perfectdreams.interaktions.utils.I18nContextUtils
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class I18nContextUtilsTest {
    private val interaktions = testInteraKTions()
    private val languageManager = interaktions.languageManager

    @AfterTest
    fun shutdown() = interaktions.shutdown()

    private fun idOf(locale: DiscordLocale) = I18nContextUtils.convertDiscordLocaleToI18nContext(languageManager, locale)
        ?.let { languageManager.getIdByI18nContext(it) }

    @Test
    fun `regional locales fall back to the base language`() {
        assertEquals("pt", idOf(DiscordLocale.PORTUGUESE_BRAZILIAN))
        assertEquals("en", idOf(DiscordLocale.ENGLISH_US))
        assertEquals("en", idOf(DiscordLocale.ENGLISH_UK))
    }

    @Test
    fun `locales without a language are not mapped`() {
        assertNull(idOf(DiscordLocale.JAPANESE))
        assertNull(idOf(DiscordLocale.UNKNOWN))
    }

    @Test
    fun `supported locales only include loaded languages`() {
        val supported = I18nContextUtils.getSupportedDiscordLocales(languageManager).keys
        assertEquals(setOf(DiscordLocale.PORTUGUESE_BRAZILIAN, DiscordLocale.ENGLISH_US, DiscordLocale.ENGLISH_UK), supported)
    }
}
