package net.perfectdreams.interaktions.locale.api

import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.i18nhelper.core.keydata.ListI18nData

sealed interface LocalizableList {
    fun resolve(i18nContext: I18nContext): List<String>

    data class Plain(val lines: List<String>) : LocalizableList {
        override fun resolve(i18nContext: I18nContext) = lines
    }

    data class Localized(val data: ListI18nData) : LocalizableList {
        override fun resolve(i18nContext: I18nContext) = i18nContext.get(data)
    }
}
