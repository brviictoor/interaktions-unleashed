package net.perfectdreams.interaktions.locale.api

import net.perfectdreams.i18nhelper.core.keydata.StringI18nData
import net.perfectdreams.i18nhelper.core.keydata.ListI18nData

fun String.plain() = LocalizableText.Plain(this)
fun StringI18nData.localized() = LocalizableText.Localized(this)
fun List<String>.plain() = LocalizableList.Plain(this)
fun ListI18nData.localized() = LocalizableList.Localized(this)