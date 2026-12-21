package net.perfectdreams.interaktions.locale.api

import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.i18nhelper.core.keydata.StringI18nData

sealed interface LocalizableText {
    fun resolve(i18nContext: I18nContext): String

    data class Plain(val text: String) : LocalizableText {
        override fun resolve(i18nContext: I18nContext) = text
    }

    data class Localized(val data: StringI18nData) : LocalizableText {
        override fun resolve(i18nContext: I18nContext) = i18nContext.get(data)
    }
}
