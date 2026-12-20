package com.vm.utilities.data.repository

import com.vm.utilities.data.db.AlarmEventEntity
import com.vm.utilities.data.db.BatteryDao
import com.vm.utilities.data.db.ChargeAlarmEntity
import com.vm.utilities.data.db.ChargeSampleEntity
import com.vm.utilities.data.db.ChargeSessionEntity
import kotlinx.coroutines.flow.Flow

class BatteryRepository(private val dao: BatteryDao) {
    val alarms: Flow<List<ChargeAlarmEntity>> = dao.observeAlarms()
    val alarmEvents: Flow<List<AlarmEventEntity>> = dao.observeAlarmEvents()
    val sessions: Flow<List<ChargeSessionEntity>> = dao.observeSessions()

    suspend fun getEnabledAlarms(): List<ChargeAlarmEntity> = dao.getEnabledAlarms()
    suspend fun upsertAlarm(alarm: ChargeAlarmEntity): Long = dao.upsertAlarm(alarm)
    suspend fun deleteAlarm(alarm: ChargeAlarmEntity) = dao.deleteAlarm(alarm)
    suspend fun logAlarmEvent(event: AlarmEventEntity) = dao.insertAlarmEvent(event)

    suspend fun insertSession(session: ChargeSessionEntity): Long = dao.insertSession(session)
    suspend fun updateSession(session: ChargeSessionEntity) = dao.updateSession(session)
    suspend fun getSessionById(id: Long): ChargeSessionEntity? = dao.getSessionById(id)
    suspend fun deleteSession(session: ChargeSessionEntity) {
        dao.deleteSamplesForSession(session.id)
        dao.deleteSession(session)
    }

    suspend fun deleteOlderThanMonths(months: Long = 6) {
        val cutoff = System.currentTimeMillis() - months * 30L * 24L * 3600L * 1000L
        dao.deleteSessionsOlderThan(cutoff)
    }

    suspend fun enforceMaxSessions(maxCount: Int = 500) {
        val all = dao.getAllSessionsOnce()
        if (all.size > maxCount) {
            all.drop(maxCount).forEach {
                dao.deleteSamplesForSession(it.id)
                dao.deleteSession(it)
            }
        }
    }

    fun observeSamples(sessionId: Long): Flow<List<ChargeSampleEntity>> = dao.observeSamples(sessionId)
    suspend fun insertSample(sample: ChargeSampleEntity) = dao.insertSample(sample)
}
