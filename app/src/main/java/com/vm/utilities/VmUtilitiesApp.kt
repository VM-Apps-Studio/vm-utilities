package com.vm.utilities

import android.app.Application
import com.vm.utilities.core.i18n.LocaleHelper
import com.vm.utilities.core.notifications.NotificationChannels
import com.vm.utilities.core.prefs.UserPreferencesRepository
import com.vm.utilities.data.db.VmDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class VmUtilitiesApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
        VmDatabase.getInstance(this)
        CoroutineScope(Dispatchers.Main).launch {
            val prefs = UserPreferencesRepository(this@VmUtilitiesApp).current()
            LocaleHelper.applyLanguage(prefs.language)
        }
    }
}
