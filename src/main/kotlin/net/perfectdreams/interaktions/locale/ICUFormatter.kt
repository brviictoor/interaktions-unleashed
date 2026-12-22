package net.perfectdreams.interaktions.locale

import com.ibm.icu.text.MessageFormat
import net.perfectdreams.i18nhelper.core.Formatter
import java.util.*

public class ICUFormatter(private val locale: Locale) : Formatter {
    override fun format(message: String, args: Map<String, Any?>): String {
        // TODO: Cache Message Format
        return MessageFormat(message, locale).format(args)
    }
}
