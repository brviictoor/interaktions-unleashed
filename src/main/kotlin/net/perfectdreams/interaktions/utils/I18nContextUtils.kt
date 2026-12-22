package net.perfectdreams.interaktions.utils

import net.dv8tion.jda.api.interactions.DiscordLocale
import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.interaktions.locale.LanguageManager

public object I18nContextUtils {
    /**
     * Finds the language of a [DiscordLocale] by the language folder name: first the full locale ("pt-BR"), then the language alone ("pt")
     *
     * @return the [I18nContext], or null if no language matches
     */
    public fun convertDiscordLocaleToI18nContext(languageManager: LanguageManager, discordLocale: DiscordLocale): I18nContext? {
        if (discordLocale == DiscordLocale.UNKNOWN)
            return null

        return languageManager.getI18nContextOrNullById(discordLocale.locale)
            ?: languageManager.getI18nContextOrNullById(discordLocale.locale.substringBefore('-'))
    }

    /**
     * Every [DiscordLocale] that has a loaded language, used to send command localizations to Discord
     */
    public fun getSupportedDiscordLocales(languageManager: LanguageManager): Map<DiscordLocale, I18nContext> = DiscordLocale.entries
        .mapNotNull { discordLocale -> convertDiscordLocaleToI18nContext(languageManager, discordLocale)?.let { discordLocale to it } }
        .toMap()
}
