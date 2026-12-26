package com.vm.utilities.feature.calculators

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "calc_history")
data class CalcHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val calcKey: String,
    val calcTitle: String,
    val inputSummary: String,
    val resultSummary: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface CalcDao {
    @Query("SELECT * FROM calc_history ORDER BY createdAt DESC LIMIT 200")
    fun observeHistory(): Flow<List<CalcHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CalcHistoryEntity): Long

    @Delete
    suspend fun delete(entry: CalcHistoryEntity)

    @Query("DELETE FROM calc_history")
    suspend fun clearAll()
}
