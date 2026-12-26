package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_levels")
data class LevelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val difficultyName: String,
    val songIndex: Int,
    val startModeName: String,
    val startSpeedName: String,
    val themeName: String,
    val objectCount: Int,
    val durationSeconds: Int,
    val coinCount: Int,
    val isCompletedLevel: Boolean,
    val gmdXml: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)
