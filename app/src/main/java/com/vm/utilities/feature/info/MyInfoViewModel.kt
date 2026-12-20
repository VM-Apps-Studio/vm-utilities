package com.vm.utilities.feature.info

import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vm.utilities.MainActivity
import com.vm.utilities.R
import com.vm.utilities.core.notifications.NotificationChannels
import com.vm.utilities.core.notifications.NotificationHelper
import com.vm.utilities.core.prefs.UserPreferencesRepository
import com.vm.utilities.data.db.VmDatabase
import com.vm.utilities.data.repository.EmergencyCardModel
import com.vm.utilities.data.repository.InfoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MyInfoViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = InfoRepository(VmDatabase.getInstance(app).infoDao())
    private val prefsRepo = UserPreferencesRepository(app)

    val card: StateFlow<EmergencyCardModel?> = repo.emergencyCard.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    fun saveCard(model: EmergencyCardModel) {
        viewModelScope.launch {
            repo.saveEmergencyCard(model)
            val prefs = prefsRepo.current()
            if (prefs.emergencyLockNotif) {
                updateLockScreenNotification(model, prefs.emergencyLockShowBlood, prefs.emergencyLockShowContact)
            }
        }
    }

    fun setLockNotification(enabled: Boolean, showBlood: Boolean, showContact: Boolean) {
        viewModelScope.launch {
            prefsRepo.setEmergencyLockSettings(enabled, showBlood, showContact)
            val nm = getApplication<Application>().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!enabled) {
                nm.cancel(NotificationHelper.ID_EMERGENCY_CARD)
            } else {
                card.value?.let { updateLockScreenNotification(it, showBlood, showContact) }
            }
        }
    }

    private fun updateLockScreenNotification(model: EmergencyCardModel, showBlood: Boolean, showContact: Boolean) {
        val ctx = getApplication<Application>()
        val parts = mutableListOf<String>()
        if (model.fullName.isNotBlank()) parts.add(model.fullName)
        if (showBlood && model.bloodGroup.isNotBlank()) parts.add(model.bloodGroup)
        val firstContact = model.contacts.firstOrNull { it.phone.isNotBlank() }
        if (showContact && firstContact != null) parts.add("${firstContact.name}: ${firstContact.phone}")

        val pi = PendingIntent.getActivity(
            ctx,
            NotificationHelper.ID_EMERGENCY_CARD,
            Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(ctx, NotificationChannels.EMERGENCY_CARD)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(ctx.getString(R.string.home_emergency_card))
            .setContentText(parts.joinToString(" · "))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NotificationHelper.ID_EMERGENCY_CARD, notif)
    }
}
