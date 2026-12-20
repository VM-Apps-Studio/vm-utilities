package com.vm.utilities.data.repository

import com.vm.utilities.core.crypto.CryptoManager
import com.vm.utilities.data.db.EmergencyCardEntity
import com.vm.utilities.data.db.InfoDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class EmergencyContact(
    val name: String = "",
    val relation: String = "",
    val phone: String = ""
)

data class EmergencyCardModel(
    val fullName: String = "",
    val bloodGroup: String = "Unknown",
    val contacts: List<EmergencyContact> = listOf(EmergencyContact(), EmergencyContact(), EmergencyContact()),
    val allergies: String = "",
    val conditions: String = "",
    val medicinesNote: String = "",
    val doctorInfo: String = "",
    val address: String = "",
    val notes: String = ""
)

class InfoRepository(private val dao: InfoDao) {
    val emergencyCard: Flow<EmergencyCardModel?> = dao.observeEmergencyCard().map { entity ->
        if (entity == null) null else deserialize(runCatching { CryptoManager.decrypt(entity.payloadEnc) }.getOrDefault(""))
    }

    suspend fun saveEmergencyCard(model: EmergencyCardModel) {
        val enc = CryptoManager.encrypt(serialize(model))
        dao.upsertEmergencyCard(EmergencyCardEntity(id = 1, payloadEnc = enc))
    }

    private fun serialize(m: EmergencyCardModel): String {
        val o = JSONObject()
        o.put("fullName", m.fullName)
        o.put("bloodGroup", m.bloodGroup)
        o.put("allergies", m.allergies)
        o.put("conditions", m.conditions)
        o.put("medicinesNote", m.medicinesNote)
        o.put("doctorInfo", m.doctorInfo)
        o.put("address", m.address)
        o.put("notes", m.notes)
        val arr = JSONArray()
        m.contacts.take(3).forEach { c ->
            arr.put(JSONObject().apply {
                put("name", c.name)
                put("relation", c.relation)
                put("phone", c.phone)
            })
        }
        o.put("contacts", arr)
        return o.toString()
    }

    private fun deserialize(raw: String): EmergencyCardModel? {
        if (raw.isBlank()) return null
        return runCatching {
            val o = JSONObject(raw)
            val contacts = mutableListOf<EmergencyContact>()
            o.optJSONArray("contacts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val c = arr.getJSONObject(i)
                    contacts.add(EmergencyContact(c.optString("name"), c.optString("relation"), c.optString("phone")))
                }
            }
            while (contacts.size < 3) contacts.add(EmergencyContact())
            EmergencyCardModel(
                fullName = o.optString("fullName"),
                bloodGroup = o.optString("bloodGroup", "Unknown"),
                contacts = contacts.take(3),
                allergies = o.optString("allergies"),
                conditions = o.optString("conditions"),
                medicinesNote = o.optString("medicinesNote"),
                doctorInfo = o.optString("doctorInfo"),
                address = o.optString("address"),
                notes = o.optString("notes")
            )
        }.getOrNull()
    }
}
