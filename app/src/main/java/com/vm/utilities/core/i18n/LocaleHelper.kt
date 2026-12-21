package com.vm.utilities.core.i18n

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

object LocaleHelper {
    const val LANG_HINDI = "hi"
    const val LANG_ENGLISH = "en"

    /**
     * Wraps [base] in a [ContextWrapper] that serves localized resources/assets for [langTag]
     * without breaking the Activity base-context chain (required by CameraX,
     * rememberLauncherForActivityResult, BiometricPrompt, and system services).
     */
    fun wrapContext(base: Context, langTag: String): Context {
        val normalized = if (langTag == LANG_ENGLISH) LANG_ENGLISH else LANG_HINDI
        val locale = Locale.forLanguageTag(normalized)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        val localized = base.createConfigurationContext(config)
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = localized.resources
            override fun getAssets(): AssetManager = localized.assets
            override fun getSystemService(name: String): Any? = base.getSystemService(name)
        }
    }

    fun normalize(langTag: String?): String =
        if (langTag == LANG_ENGLISH) LANG_ENGLISH else LANG_HINDI
}
