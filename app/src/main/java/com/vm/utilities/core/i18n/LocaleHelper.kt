package com.vm.utilities.core.i18n

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocaleHelper {
    const val LANG_HINDI = "hi"
    const val LANG_ENGLISH = "en"

    fun wrapContext(base: Context, langTag: String): Context {
        val normalized = if (langTag == LANG_ENGLISH) LANG_ENGLISH else LANG_HINDI
        val locale = Locale.forLanguageTag(normalized)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    fun normalize(langTag: String?): String =
        if (langTag == LANG_ENGLISH) LANG_ENGLISH else LANG_HINDI
}
