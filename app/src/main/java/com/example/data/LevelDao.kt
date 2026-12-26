package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LevelDao {
    @Query("SELECT * FROM saved_levels ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<LevelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LevelEntity): Long

    @Query("DELETE FROM saved_levels WHERE id = :id")
    suspend fun deleteById(id: Long)
}
