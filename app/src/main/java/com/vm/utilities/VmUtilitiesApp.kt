package com.vm.utilities

import android.app.Application
import com.vm.utilities.core.notifications.NotificationChannels
import com.vm.utilities.data.db.VmDatabase

class VmUtilitiesApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
        VmDatabase.getInstance(this)
    }
}
