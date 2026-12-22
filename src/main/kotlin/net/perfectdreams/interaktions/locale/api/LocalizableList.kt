package net.perfectdreams.interaktions.locale.api

import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.i18nhelper.core.keydata.ListI18nData

public sealed interface LocalizableList {
    public fun resolve(i18nContext: I18nContext): List<String>

    public data class Plain(val lines: List<String>) : LocalizableList {
        override fun resolve(i18nContext: I18nContext): List<String> = lines
    }

    public data class Localized(val data: ListI18nData) : LocalizableList {
        override fun resolve(i18nContext: I18nContext): List<String> = i18nContext.get(data)
    }
}
