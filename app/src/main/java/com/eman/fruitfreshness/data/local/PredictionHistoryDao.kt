package com.eman.fruitfreshness.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PredictionHistoryDao {
    @Insert
    suspend fun insert(item: PredictionHistoryEntity): Long

    @Query("SELECT * FROM prediction_history WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeForUser(userId: String): Flow<List<PredictionHistoryEntity>>

    @Query("SELECT * FROM prediction_history WHERE id = :id")
    suspend fun getById(id: Long): PredictionHistoryEntity?

    @Delete
    suspend fun delete(item: PredictionHistoryEntity)

    @Query("UPDATE prediction_history SET fruit = :fruit WHERE id = :id")
    suspend fun updateFruit(id: Long, fruit: String)

    @Query("SELECT COUNT(*) FROM prediction_history WHERE userId = :userId")
    fun observeCount(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM prediction_history WHERE userId = :userId AND category = :category")
    fun observeCategoryCount(userId: String, category: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM prediction_history WHERE userId = :userId AND isDemo = 1")
    fun observeDemoCount(userId: String): Flow<Int>

    @Query("SELECT * FROM prediction_history WHERE synced = 0 ORDER BY createdAt ASC")
    suspend fun getUnsynced(): List<PredictionHistoryEntity>

    @Query("UPDATE prediction_history SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)
}
