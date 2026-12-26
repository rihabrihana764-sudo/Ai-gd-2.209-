package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GdAiService
import com.example.data.AppDatabase
import com.example.data.LevelEntity
import com.example.data.LevelRepository
import com.example.gd.ExportResult
import com.example.gd.GdDifficulty
import com.example.gd.GdFileExporter
import com.example.gd.GdGameMode
import com.example.gd.GdLength
import com.example.gd.GdLevel
import com.example.gd.GdLevelCodec
import com.example.gd.GdOfficialSong
import com.example.gd.GdSectionBuilder
import com.example.gd.GdSpeed
import com.example.gd.GdThemePreset
import com.example.gd.ImportedLevelInfo
import com.example.gd.LevelGenerationRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "StudioViewModel"

enum class StudioMode { CREATE, COMPLETE }

enum class AppTab { STUDIO, LIBRARY }

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Generating(val statusMessage: String) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

data class StudioUiState(
    val activeTab: AppTab = AppTab.STUDIO,
    val studioMode: StudioMode = StudioMode.CREATE,
    val prompt: String = "",
    val levelName: String = "",
    val difficulty: GdDifficulty = GdDifficulty.HARD,
    val length: GdLength = GdLength.MEDIUM,
    val startMode: GdGameMode = GdGameMode.CUBE,
    val allowedModes: Set<GdGameMode> = setOf(
        GdGameMode.CUBE, GdGameMode.SHIP, GdGameMode.BALL, GdGameMode.WAVE
    ),
    val startSpeed: GdSpeed = GdSpeed.NORMAL,
    val theme: GdThemePreset = GdThemePreset.NEON_CYBER,
    val song: GdOfficialSong = GdOfficialSong.DASH,
    val includeCoins: Boolean = true,
    val includeDeco: Boolean = true,
    val isPlatformer: Boolean = false,
    val importedLevel: ImportedLevelInfo? = null,
    val importError: String? = null,
    val pasteRawVisible: Boolean = false,
    val pasteRawText: String = "",
    val generationState: GenerationUiState = GenerationUiState.Idle,
    val activeLevel: GdLevel? = null,
    val previewGmdSizeBytes: Int = 0,
    val previewGmdXmlSnippet: String = "",
    val lastExportResult: ExportResult? = null,
    val exportMessage: String? = null,
    val exportError: String? = null,
    val isExporting: Boolean = false,
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val aiService = GdAiService()
    private val repository = LevelRepository(AppDatabase.getInstance(application).levelDao())

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val savedLevels: StateFlow<List<LevelEntity>> = repository.savedLevels
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab, activeLevel = null) }
    }

    fun setStudioMode(mode: StudioMode) {
        _uiState.update {
            it.copy(
                studioMode = mode,
                generationState = GenerationUiState.Idle,
                importError = null,
            )
        }
    }

    fun updatePrompt(value: String) {
        _uiState.update { it.copy(prompt = value) }
    }

    fun applyQuickPrompt(text: String, theme: GdThemePreset? = null, difficulty: GdDifficulty? = null) {
        _uiState.update {
            it.copy(
                prompt = text,
                theme = theme ?: it.theme,
                difficulty = difficulty ?: it.difficulty,
            )
        }
    }

    fun updateLevelName(value: String) {
        _uiState.update { it.copy(levelName = value.take(20)) }
    }

    fun selectDifficulty(difficulty: GdDifficulty) {
        _uiState.update { it.copy(difficulty = difficulty) }
    }

    fun selectLength(length: GdLength) {
        _uiState.update { it.copy(length = length) }
    }

    fun selectStartMode(mode: GdGameMode) {
        _uiState.update {
            it.copy(
                startMode = mode,
                allowedModes = it.allowedModes + mode,
            )
        }
    }

    fun toggleAllowedMode(mode: GdGameMode) {
        _uiState.update { state ->
            val updated = if (mode in state.allowedModes && state.allowedModes.size > 1) {
                state.allowedModes - mode
            } else {
                state.allowedModes + mode
            }
            val newStart = if (state.startMode in updated) state.startMode else updated.first()
            state.copy(allowedModes = updated, startMode = newStart)
        }
    }

    fun selectSpeed(speed: GdSpeed) {
        _uiState.update { it.copy(startSpeed = speed) }
    }

    fun selectTheme(theme: GdThemePreset) {
        _uiState.update { it.copy(theme = theme) }
    }

    fun selectSong(song: GdOfficialSong) {
        _uiState.update { it.copy(song = song) }
    }

    fun setIncludeCoins(enabled: Boolean) {
        _uiState.update { it.copy(includeCoins = enabled) }
    }

    fun setIncludeDeco(enabled: Boolean) {
        _uiState.update { it.copy(includeDeco = enabled) }
    }

    fun setPlatformer(enabled: Boolean) {
        _uiState.update { it.copy(isPlatformer = enabled) }
    }

    fun togglePasteRaw(visible: Boolean) {
        _uiState.update { it.copy(pasteRawVisible = visible, importError = null) }
    }

    fun updatePasteRawText(value: String) {
        _uiState.update { it.copy(pasteRawText = value) }
    }

    fun clearImportedLevel() {
        _uiState.update { it.copy(importedLevel = null, importError = null, pasteRawText = "") }
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver
                        .openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("تعذّر قراءة الملف المختار.")
                    GdLevelCodec.decodeFromInput(text).getOrThrow()
                }
            }
            result.onSuccess { info ->
                _uiState.update {
                    it.copy(
                        importedLevel = info,
                        importError = null,
                        pasteRawVisible = false,
                        levelName = info.name,
                        startMode = info.lastMode,
                        startSpeed = info.lastSpeed,
                        song = GdOfficialSong.fromIndex(info.songIndex),
                    )
                }
            }.onFailure { err ->
                Log.e(TAG, "Failed to import .gmd uri", err)
                _uiState.update {
                    it.copy(importError = err.localizedMessage ?: "صيغة الملف غير مدعومة.")
                }
            }
        }
    }

    fun importFromRawText() {
        val raw = _uiState.value.pasteRawText
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                GdLevelCodec.decodeFromInput(raw)
            }
            result.onSuccess { info ->
                _uiState.update {
                    it.copy(
                        importedLevel = info,
                        importError = null,
                        pasteRawVisible = false,
                        levelName = info.name,
                        startMode = info.lastMode,
                        startSpeed = info.lastSpeed,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(importError = err.localizedMessage ?: "تعذّر قراءة كود المرحلة.")
                }
            }
        }
    }

    fun generateOrCompleteLevel(overrideBaseLevel: GdLevel? = null) {
        val state = _uiState.value
        val baseLevel = overrideBaseLevel ?: if (state.studioMode == StudioMode.COMPLETE) {
            state.importedLevel?.level
        } else null

        if (state.studioMode == StudioMode.COMPLETE && overrideBaseLevel == null && baseLevel == null) {
            _uiState.update {
                it.copy(importError = "يرجى رفع ملف .gmd أو لصق كود المرحلة أولاً لإكمالها.")
            }
            return
        }

        val request = LevelGenerationRequest(
            prompt = state.prompt.trim(),
            levelName = if (overrideBaseLevel != null) overrideBaseLevel.name else state.levelName.trim(),
            difficulty = state.difficulty,
            length = if (overrideBaseLevel != null) GdLength.SHORT else state.length,
            startMode = state.startMode,
            allowedModes = state.allowedModes,
            startSpeed = state.startSpeed,
            theme = state.theme,
            song = state.song,
            includeCoins = state.includeCoins,
            includeDeco = state.includeDeco,
            isPlatformer = state.isPlatformer,
            baseLevel = baseLevel,
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    generationState = GenerationUiState.Generating("جاري تحضير محرك Gemini..."),
                    exportMessage = null,
                    exportError = null,
                )
            }
            try {
                val blueprint = aiService.generateBlueprint(request) { status ->
                    _uiState.update {
                        it.copy(generationState = GenerationUiState.Generating(status))
                    }
                }

                val builtLevel = withContext(Dispatchers.Default) {
                    GdSectionBuilder.buildLevel(request, blueprint)
                }

                val encodedXml = withContext(Dispatchers.Default) {
                    GdLevelCodec.encodeToGmdXml(builtLevel)
                }

                val savedId = withContext(Dispatchers.IO) {
                    repository.saveLevel(builtLevel)
                }
                val persistedLevel = builtLevel.copy(localId = savedId)

                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Idle,
                        activeLevel = persistedLevel,
                        previewGmdSizeBytes = encodedXml.toByteArray().size,
                        previewGmdXmlSnippet = encodedXml.take(1800),
                        lastExportResult = null,
                        exportMessage = null,
                        exportError = null,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            "انتهت مهلة الاتصال بالذكاء الاصطناعي. تحقق من الإنترنت وحاول مجدداً."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            e.localizedMessage ?: "حدث خطأ أثناء توليد المرحلة بالذكاء الاصطناعي."
                        )
                    )
                }
            }
        }
    }

    fun dismissPreview() {
        _uiState.update {
            it.copy(
                activeLevel = null,
                exportMessage = null,
                exportError = null,
                lastExportResult = null,
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(generationState = GenerationUiState.Idle) }
    }

    fun updateActiveLevelMetadata(name: String, creator: String, description: String) {
        val current = _uiState.value.activeLevel ?: return
        viewModelScope.launch {
            val updated = current.copy(
                name = name.trim().ifBlank { "DashForge AI" }.take(20),
                creator = creator.trim().ifBlank { "DashForge AI" },
                description = description.trim(),
            )
            val xml = withContext(Dispatchers.Default) { GdLevelCodec.encodeToGmdXml(updated) }
            val savedId = withContext(Dispatchers.IO) { repository.saveLevel(updated) }
            _uiState.update {
                it.copy(
                    activeLevel = updated.copy(localId = savedId),
                    previewGmdSizeBytes = xml.toByteArray().size,
                    previewGmdXmlSnippet = xml.take(1800),
                )
            }
        }
    }

    fun downloadActiveLevel() {
        val level = _uiState.value.activeLevel ?: return
        downloadLevel(level)
    }

    fun downloadLevel(level: GdLevel) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportMessage = null, exportError = null) }
            val result = GdFileExporter.saveToDownloads(getApplication(), level)
            result.onSuccess { exported ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        lastExportResult = exported,
                        exportMessage = "تم الحفظ في ${exported.displayPath}",
                    )
                }
            }.onFailure { err ->
                Log.e(TAG, "Export to Downloads failed", err)
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportError = err.localizedMessage ?: "تعذّر حفظ الملف.",
                    )
                }
            }
        }
    }

    fun exportActiveLevelToUri(uri: Uri) {
        val level = _uiState.value.activeLevel ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportMessage = null, exportError = null) }
            val result = GdFileExporter.writeToUri(getApplication(), uri, level)
            result.onSuccess { exported ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        lastExportResult = exported,
                        exportMessage = "تم حفظ الملف بنجاح: ${exported.fileName}",
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportError = err.localizedMessage ?: "فشل حفظ الملف.",
                    )
                }
            }
        }
    }

    fun openSavedEntity(entity: LevelEntity) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.Default) {
                repository.decodeEntityToLevel(entity)
            }
            decoded.onSuccess { level ->
                _uiState.update {
                    it.copy(
                        activeLevel = level,
                        previewGmdSizeBytes = entity.gmdXml.toByteArray().size,
                        previewGmdXmlSnippet = entity.gmdXml.take(1800),
                        lastExportResult = null,
                        exportMessage = null,
                        exportError = null,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        generationState = GenerationUiState.Error(
                            err.localizedMessage ?: "تعذّر فتح المرحلة المحفوظة."
                        )
                    )
                }
            }
        }
    }

    fun downloadSavedEntity(entity: LevelEntity) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.Default) {
                repository.decodeEntityToLevel(entity)
            }
            decoded.onSuccess { level -> downloadLevel(level) }
        }
    }

    fun deleteSavedEntity(id: Long) {
        viewModelScope.launch {
            repository.deleteLevel(id)
        }
    }

    suspend fun buildShareIntent(level: GdLevel) =
        GdFileExporter.createShareIntent(getApplication(), level)
}
