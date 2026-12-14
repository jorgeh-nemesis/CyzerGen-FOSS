package com.cyzer.cyzergen.util

import android.content.Context
import android.content.ContextWrapper
import java.util.Locale

object LocaleHelper {
    fun wrap(context: Context, languageCode: String): ContextWrapper {
        val locale = Locale.forLanguageTag(languageCode)
        val config = context.resources.configuration.apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return ContextWrapper(context.createConfigurationContext(config))
    }
}
