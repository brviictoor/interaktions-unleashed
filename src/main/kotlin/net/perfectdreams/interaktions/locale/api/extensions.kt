package net.perfectdreams.interaktions.locale.api

import net.perfectdreams.i18nhelper.core.keydata.StringI18nData
import net.perfectdreams.i18nhelper.core.keydata.ListI18nData

public fun String.plain(): LocalizableText.Plain = LocalizableText.Plain(this)
public fun StringI18nData.localized(): LocalizableText.Localized = LocalizableText.Localized(this)
public fun List<String>.plain(): LocalizableList.Plain = LocalizableList.Plain(this)
public fun ListI18nData.localized(): LocalizableList.Localized = LocalizableList.Localized(this)