package com.vm.utilities.core.i18n

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object LocaleHelper {
    const val LANG_HINDI = "hi"
    const val LANG_ENGLISH = "en"

    fun applyLanguage(langTag: String) {
        val normalized = if (langTag == LANG_ENGLISH) LANG_ENGLISH else LANG_HINDI
        val locales = LocaleListCompat.forLanguageTags(normalized)
        AppCompatDelegate.setApplicationLocales(locales)
    }

    fun currentLanguageTag(): String {
        val current = AppCompatDelegate.getApplicationLocales()
        if (current.isEmpty) return LANG_HINDI
        val tag = current[0]?.language ?: LANG_HINDI
        return if (tag == LANG_ENGLISH) LANG_ENGLISH else LANG_HINDI
    }
}
