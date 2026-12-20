package com.vm.utilities.core.export

import android.content.Context
import android.net.Uri
import com.vm.utilities.core.crypto.CryptoManager
import com.vm.utilities.core.prefs.UserPreferencesRepository
import com.vm.utilities.data.db.ChargeAlarmEntity
import com.vm.utilities.data.db.ChargeSessionEntity
import com.vm.utilities.data.db.EmergencyCardEntity
import com.vm.utilities.data.db.QrScanEntity
import com.vm.utilities.data.db.VmDatabase
import com.vm.utilities.data.db.WalletItemEntity
import com.vm.utilities.data.db.WaterLogEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupPreview(
    val version: Int,
    val counts: Map<String, Int>,
    val json: JSONObject
)

object BackupManager {
    private const val BACKUP_VERSION = 1

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        excludeSensitive: Boolean
    ): Boolean {
        return runCatching {
            val db = VmDatabase.getInstance(context)
            val root = JSONObject()
            root.put("backup_version", BACKUP_VERSION)
            root.put("exported_at", System.currentTimeMillis())

            val alarms = JSONArray()
            db.batteryDao().getAllAlarmsOnce().forEach { a ->
                alarms.put(JSONObject().apply {
                    put("kind", a.kind)
                    put("label", a.label)
                    put("threshold", a.threshold)
                    put("enabled", a.enabled)
                    put("sound_uri", a.soundUri ?: "")
                    put("vibrate", a.vibrate)
                    put("ring_mode", a.ringMode)
                    put("snooze_min", a.snoozeMin)
                    put("stop_on_unplug", a.stopOnUnplug)
                    put("fire_if_already_above", a.fireIfAlreadyAbove)
                })
            }
            root.put("charge_alarms", alarms)

            val sessions = JSONArray()
            db.batteryDao().getAllSessionsOnce().forEach { s ->
                sessions.put(JSONObject().apply {
                    put("start_ts", s.startTs)
                    put("end_ts", s.endTs ?: JSONObject.NULL)
                    put("start_level", s.startLevel)
                    put("end_level", s.endLevel)
                    put("plug_type", s.plugType)
                    put("max_temp_c10", s.maxTempC10)
                    put("avg_current_ma", s.avgCurrentMa ?: JSONObject.NULL)
                    put("label", s.label ?: "")
                })
            }
            root.put("charge_sessions", sessions)

            val scans = JSONArray()
            db.qrDao().getAllScansOnce().forEach { q ->
                scans.put(JSONObject().apply {
                    put("ts", q.ts)
                    put("raw", q.raw)
                    put("type", q.type)
                })
            }
            root.put("qr_scans", scans)

            val water = JSONArray()
            db.reminderDao().getAllWaterLogsOnce().forEach { w ->
                water.put(JSONObject().apply {
                    put("date", w.date)
                    put("ts", w.ts)
                    put("ml", w.ml)
                })
            }
            root.put("water_logs", water)

            if (!excludeSensitive) {
                val wallet = JSONArray()
                db.qrDao().getAllWalletItemsOnce().forEach { item ->
                    val plain = runCatching { CryptoManager.decrypt(item.payloadEnc) }.getOrDefault("")
                    wallet.put(JSONObject().apply {
                        put("title", item.title)
                        put("type", item.type)
                        put("payload", plain)
                        put("note", item.note ?: "")
                        put("pinned", item.pinned)
                        put("sort_order", item.sortOrder)
                        put("created_ts", item.createdTs)
                        put("updated_ts", item.updatedTs)
                    })
                }
                root.put("wallet_items", wallet)

                val card = db.infoDao().getEmergencyCardOnce()
                if (card != null) {
                    val plainCard = runCatching { CryptoManager.decrypt(card.payloadEnc) }.getOrDefault("")
                    root.put("emergency_card", plainCard)
                }
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: return false
            true
        }.getOrDefault(false)
    }

    fun parseAndValidate(context: Context, uri: Uri): BackupPreview? {
        return runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            } ?: return null
            val json = JSONObject(text)
            val version = json.optInt("backup_version", -1)
            if (version < 1 || version > BACKUP_VERSION) return null

            val counts = linkedMapOf<String, Int>()
            counts["Alarms"] = json.optJSONArray("charge_alarms")?.length() ?: 0
            counts["Sessions"] = json.optJSONArray("charge_sessions")?.length() ?: 0
            counts["QR Scans"] = json.optJSONArray("qr_scans")?.length() ?: 0
            counts["Water Logs"] = json.optJSONArray("water_logs")?.length() ?: 0
            counts["Wallet Items"] = json.optJSONArray("wallet_items")?.length() ?: 0
            counts["Emergency Card"] = if (json.has("emergency_card") && json.optString("emergency_card").isNotEmpty()) 1 else 0
            BackupPreview(version = version, counts = counts, json = json)
        }.getOrNull()
    }

    suspend fun restoreFromPreview(context: Context, preview: BackupPreview): Boolean {
        return runCatching {
            val db = VmDatabase.getInstance(context)
            db.clearAllTables()
            val j = preview.json

            j.optJSONArray("charge_alarms")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.batteryDao().upsertAlarm(
                        ChargeAlarmEntity(
                            kind = o.optString("kind", "CHARGE_LEVEL"),
                            label = o.optString("label", "Alarm"),
                            threshold = o.optInt("threshold", 80),
                            enabled = o.optBoolean("enabled", true),
                            soundUri = o.optString("sound_uri").ifBlank { null },
                            vibrate = o.optBoolean("vibrate", true),
                            ringMode = o.optString("ring_mode", "UNTIL_STOP"),
                            snoozeMin = o.optInt("snooze_min", 5),
                            stopOnUnplug = o.optBoolean("stop_on_unplug", true),
                            fireIfAlreadyAbove = o.optBoolean("fire_if_already_above", false)
                        )
                    )
                }
            }

            j.optJSONArray("charge_sessions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.batteryDao().insertSession(
                        ChargeSessionEntity(
                            startTs = o.optLong("start_ts"),
                            endTs = if (o.isNull("end_ts")) null else o.optLong("end_ts"),
                            startLevel = o.optInt("start_level"),
                            endLevel = o.optInt("end_level"),
                            plugType = o.optString("plug_type", "AC"),
                            maxTempC10 = o.optInt("max_temp_c10"),
                            avgCurrentMa = if (o.isNull("avg_current_ma")) null else o.optInt("avg_current_ma"),
                            label = o.optString("label").ifBlank { null }
                        )
                    )
                }
            }

            j.optJSONArray("qr_scans")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.qrDao().insertScan(
                        QrScanEntity(
                            ts = o.optLong("ts"),
                            raw = o.optString("raw"),
                            type = o.optString("type", "TEXT")
                        )
                    )
                }
            }

            j.optJSONArray("water_logs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    db.reminderDao().insertWaterLog(
                        WaterLogEntity(
                            date = o.optString("date"),
                            ts = o.optLong("ts"),
                            ml = o.optInt("ml")
                        )
                    )
                }
            }

            j.optJSONArray("wallet_items")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val enc = CryptoManager.encrypt(o.optString("payload", ""))
                    db.qrDao().upsertWalletItem(
                        WalletItemEntity(
                            title = o.optString("title", "QR"),
                            type = o.optString("type", "TEXT"),
                            payloadEnc = enc,
                            note = o.optString("note").ifBlank { null },
                            pinned = o.optBoolean("pinned", false),
                            sortOrder = o.optInt("sort_order", i),
                            createdTs = o.optLong("created_ts", System.currentTimeMillis()),
                            updatedTs = o.optLong("updated_ts", System.currentTimeMillis())
                        )
                    )
                }
            }

            val cardPlain = j.optString("emergency_card", "")
            if (cardPlain.isNotEmpty()) {
                db.infoDao().upsertEmergencyCard(
                    EmergencyCardEntity(id = 1, payloadEnc = CryptoManager.encrypt(cardPlain))
                )
            }
            true
        }.getOrDefault(false)
    }

    suspend fun eraseAll(context: Context) {
        VmDatabase.getInstance(context).clearAllTables()
        UserPreferencesRepository(context).clearAll()
    }
}
