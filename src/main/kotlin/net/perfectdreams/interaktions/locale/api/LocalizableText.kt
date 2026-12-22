package net.perfectdreams.interaktions.locale.api

import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.i18nhelper.core.keydata.StringI18nData

public sealed interface LocalizableText {
    public fun resolve(i18nContext: I18nContext): String

    public data class Plain(val text: String) : LocalizableText {
        override fun resolve(i18nContext: I18nContext): String = text
    }

    public data class Localized(val data: StringI18nData) : LocalizableText {
        override fun resolve(i18nContext: I18nContext): String = i18nContext.get(data)
    }
}
