package com.example.data

import com.example.gd.GdDifficulty
import com.example.gd.GdGameMode
import com.example.gd.GdLevel
import com.example.gd.GdLevelCodec
import com.example.gd.GdSpeed
import com.example.gd.GdThemePreset
import kotlinx.coroutines.flow.Flow

class LevelRepository(private val dao: LevelDao) {

    val savedLevels: Flow<List<LevelEntity>> = dao.observeAll()

    suspend fun saveLevel(level: GdLevel): Long {
        val gmdXml = GdLevelCodec.encodeToGmdXml(level)
        val entity = LevelEntity(
            id = level.localId,
            name = level.name,
            description = level.description,
            difficultyName = level.difficulty.name,
            songIndex = level.songIndex,
            startModeName = level.startMode.name,
            startSpeedName = level.startSpeed.name,
            themeName = level.theme.name,
            objectCount = level.objects.size,
            durationSeconds = level.estimatedSeconds,
            coinCount = level.coinCount,
            isCompletedLevel = level.originalMaxX != null,
            gmdXml = gmdXml,
            createdAtMs = level.createdAtMs,
        )
        return dao.insert(entity)
    }

    suspend fun deleteLevel(id: Long) {
        dao.deleteById(id)
    }

    fun decodeEntityToLevel(entity: LevelEntity): Result<GdLevel> {
        return GdLevelCodec.decodeFromInput(entity.gmdXml).map { info ->
            info.level.copy(
                difficulty = runCatching { GdDifficulty.valueOf(entity.difficultyName) }
                    .getOrDefault(GdDifficulty.HARD),
                theme = runCatching { GdThemePreset.valueOf(entity.themeName) }
                    .getOrDefault(GdThemePreset.NEON_CYBER),
                startMode = runCatching { GdGameMode.valueOf(entity.startModeName) }
                    .getOrDefault(info.level.startMode),
                startSpeed = runCatching { GdSpeed.valueOf(entity.startSpeedName) }
                    .getOrDefault(info.level.startSpeed),
                createdAtMs = entity.createdAtMs,
                localId = entity.id,
            )
        }
    }
}
