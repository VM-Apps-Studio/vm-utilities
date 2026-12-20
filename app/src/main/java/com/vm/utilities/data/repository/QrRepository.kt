package com.vm.utilities.data.repository

import com.vm.utilities.core.crypto.CryptoManager
import com.vm.utilities.data.db.QrDao
import com.vm.utilities.data.db.QrScanEntity
import com.vm.utilities.data.db.WalletItemEntity
import com.vm.utilities.data.db.WhatsAppRecentEntity
import kotlinx.coroutines.flow.Flow

data class WalletItemModel(
    val id: Long,
    val title: String,
    val type: String,
    val payload: String,
    val note: String?,
    val pinned: Boolean,
    val sortOrder: Int,
    val createdTs: Long,
    val updatedTs: Long
)

class QrRepository(private val dao: QrDao) {
    val scans: Flow<List<QrScanEntity>> = dao.observeScans()
    val walletEntities: Flow<List<WalletItemEntity>> = dao.observeWalletItems()
    val waRecents: Flow<List<WhatsAppRecentEntity>> = dao.observeWaRecents()

    suspend fun insertScan(raw: String, type: String) {
        dao.insertScan(QrScanEntity(ts = System.currentTimeMillis(), raw = raw, type = type))
    }

    suspend fun deleteScan(scan: QrScanEntity) = dao.deleteScan(scan)
    suspend fun clearScans() = dao.clearScans()

    suspend fun saveWalletItem(
        id: Long = 0,
        title: String,
        type: String,
        payload: String,
        note: String? = null,
        pinned: Boolean = false,
        sortOrder: Int = 0
    ): Long {
        val now = System.currentTimeMillis()
        val enc = CryptoManager.encrypt(payload)
        return dao.upsertWalletItem(
            WalletItemEntity(
                id = id,
                title = title.trim(),
                type = type,
                payloadEnc = enc,
                note = note?.trim()?.ifBlank { null },
                pinned = pinned,
                sortOrder = sortOrder,
                createdTs = now,
                updatedTs = now
            )
        )
    }

    fun decryptWallet(entity: WalletItemEntity): WalletItemModel {
        val plain = runCatching { CryptoManager.decrypt(entity.payloadEnc) }.getOrDefault("")
        return WalletItemModel(
            id = entity.id,
            title = entity.title,
            type = entity.type,
            payload = plain,
            note = entity.note,
            pinned = entity.pinned,
            sortOrder = entity.sortOrder,
            createdTs = entity.createdTs,
            updatedTs = entity.updatedTs
        )
    }

    suspend fun deleteWalletEntity(entity: WalletItemEntity) = dao.deleteWalletItem(entity)
    suspend fun updateWalletEntity(entity: WalletItemEntity) = dao.upsertWalletItem(entity)

    suspend fun addWaRecent(countryCode: String, number: String) {
        dao.insertWaRecent(WhatsAppRecentEntity(countryCode = countryCode, number = number, ts = System.currentTimeMillis()))
    }

    suspend fun clearWaRecents() = dao.clearWaRecents()
}
