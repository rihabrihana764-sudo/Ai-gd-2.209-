package com.example.ai

import android.util.Log
import com.example.gd.AiLevelBlueprint
import com.example.gd.AiSectionBlueprint
import com.example.gd.GdGameMode
import com.example.gd.GdSpeed
import com.example.gd.LevelGenerationRequest
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GdAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Generates structured Geometry Dash 2.2 level blueprints using Firebase AI Logic
 * (gemini-4-hydrogen primary with gemini-3.5-flash-lite automatic failover).
 */
class GdAiService {

    private val levelBlueprintSchema = Schema.obj(
        properties = mapOf(
            "levelName" to Schema.string(description = "Short punchy Geometry Dash level name, max 20 chars, ASCII letters/numbers/spaces"),
            "description" to Schema.string(description = "Short evocative level description"),
            "sections" to Schema.array(
                description = "Ordered playable gameplay sections",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short Arabic or bilingual section title like مقدمة المكعب or الدروب الناري"),
                        "mode" to Schema.enumeration(
                            values = listOf("CUBE", "SHIP", "BALL", "UFO", "WAVE", "ROBOT", "SPIDER", "SWING"),
                            description = "Geometry Dash 2.2 gamemode for this section"
                        ),
                        "speed" to Schema.enumeration(
                            values = listOf("SLOW", "NORMAL", "FAST", "VERY_FAST", "HYPER"),
                            description = "Speed portal setting for this section"
                        ),
                        "durationSeconds" to Schema.integer(description = "Section duration in seconds, between 6 and 16"),
                        "intensity" to Schema.integer(description = "Gameplay intensity from 1 (calm) to 5 (extreme drop)"),
                        "pattern" to Schema.string(description = "Short English rhythm pattern label like spike_steps, orb_chain, wave_corridor, dash_drop"),
                        "colorR" to Schema.integer(description = "Background RGB red 10..120"),
                        "colorG" to Schema.integer(description = "Background RGB green 10..120"),
                        "colorB" to Schema.integer(description = "Background RGB blue 10..140"),
                        "beats" to Schema.array(
                            items = Schema.integer(),
                            description = "6 to 12 obstacle rhythm codes: 0=open/deco, 1=single spike, 2=double spike, 3=pad+platform, 4=orb jump, 5=block/saw obstacle, 6=dash orb sequence"
                        ),
                    )
                )
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are an expert Geometry Dash 2.2 level designer and layout architect.
            Design cohesive, musical, fun, sight-readable Geometry Dash 2.2 level blueprints in strict JSON format.
            Rules:
            - Follow an authentic musical structure: Intro -> Build-up -> Pre-drop -> Drop -> Bridge/Dual vibe -> Climax/Outro.
            - Keep levelName under 20 ASCII characters (Geometry Dash only reliably displays ASCII titles in creator menus).
            - Section titles should be short, exciting Arabic names (e.g., "مقدمة النيون", "نفق السفينة", "دروب الويف", "الخاتمة").
            - Use rich, smooth dark atmospheric background RGB values (low brightness so bright neon obstacles pop!).
            - Vary the beat arrays creatively so every section feels handcrafted and rhythmic.
            - When completing an existing level, continue naturally from its last gamemode and speed before introducing smooth transitions.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = levelBlueprintSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateBlueprint(
        request: LevelGenerationRequest,
        onProgress: (String) -> Unit,
    ): AiLevelBlueprint {
        val prompt = buildUserPrompt(request)
        onProgress("جاري الاتصال بمحرك الذكاء الاصطناعي...")

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            var lastReportedChars = 0
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    if (buffer.length - lastReportedChars >= 120) {
                        lastReportedChars = buffer.length
                        onProgress("جاري تصميم المقاطع والإيقاع... (${buffer.length} حرف)")
                    }
                }
            }
            buffer.toString()
        }

        require(jsonText.isNotBlank()) { "أعاد النموذج استجابة فارغة، حاول مرة أخرى." }
        onProgress("جاري تحويل المخطط إلى ملف Geometry Dash 2.2...")
        return parseBlueprintJson(jsonText)
    }

    private fun buildUserPrompt(request: LevelGenerationRequest): String {
        val allowed = request.allowedModes.ifEmpty { setOf(request.startMode) }
            .joinToString(", ") { it.name }
        val base = request.baseLevel
        return if (base != null) {
            val lastMode = base.usedModes.lastOrNull() ?: base.startMode
            """
            TASK: COMPLETE / CONTINUE an existing Geometry Dash 2.2 level.
            Existing level name: "${base.name}"
            Existing objects count: ${base.objects.size}
            Existing end X coordinate: ${base.maxX.toInt()} GD units
            Existing last active gamemode: ${lastMode.name}
            Existing starting speed: ${base.startSpeed.name}
            Target difficulty: ${request.difficulty.labelEn} (${request.difficulty.stars} stars)
            Number of NEW continuation sections to add: ${request.length.sectionCount}
            Allowed gamemodes: $allowed
            Visual mood / theme: ${request.theme.labelEn} (BG rgb ${request.theme.bg.r},${request.theme.bg.g},${request.theme.bg.b})
            Song: ${request.song.title} (${request.song.bpm} BPM)
            User creative instruction: "${request.prompt.ifBlank { "Complete the level with an exciting drop and satisfying climax outro" }}"
            Start the FIRST new section in ${lastMode.name} mode so the transition feels seamless!
            """.trimIndent()
        } else {
            """
            TASK: CREATE a brand-new Geometry Dash 2.2 level from scratch.
            Requested title (if provided): "${request.levelName}"
            Target difficulty: ${request.difficulty.labelEn} (${request.difficulty.stars} stars)
            Target length: ${request.length.sectionCount} sections (~${request.length.targetSeconds} seconds)
            Starting gamemode: ${request.startMode.name}
            Starting speed: ${request.startSpeed.name}
            Allowed gamemodes: $allowed
            Platformer mode: ${request.isPlatformer}
            Visual theme: ${request.theme.labelEn} (base BG rgb ${request.theme.bg.r},${request.theme.bg.g},${request.theme.bg.b})
            Official GD song: ${request.song.title} (${request.song.bpm} BPM)
            User creative instruction: "${request.prompt.ifBlank { "Modern neon cyber Geometry Dash level with rhythmic cube, flowing ship, and exciting wave drop" }}"
            """.trimIndent()
        }
    }

    private fun parseBlueprintJson(jsonString: String): AiLevelBlueprint {
        val root = JSONObject(jsonString)
        val levelName = root.optString("levelName", "DashForge AI").trim().take(20)
        val description = root.optString("description", "Created with DashForge AI").trim()
        val sectionsJson = root.getJSONArray("sections")
        val sections = mutableListOf<AiSectionBlueprint>()

        for (i in 0 until sectionsJson.length()) {
            val obj = sectionsJson.getJSONObject(i)
            val beatsArr = obj.optJSONArray("beats")
            val beats = buildList {
                if (beatsArr != null) {
                    for (j in 0 until beatsArr.length()) {
                        add(beatsArr.optInt(j, 1).coerceIn(0, 6))
                    }
                }
            }
            sections.add(
                AiSectionBlueprint(
                    title = obj.optString("title", "مقطع ${i + 1}"),
                    mode = GdGameMode.fromName(obj.optString("mode", "CUBE")),
                    speed = GdSpeed.fromName(obj.optString("speed", "NORMAL")),
                    durationSeconds = obj.optInt("durationSeconds", 10).coerceIn(5, 18),
                    intensity = obj.optInt("intensity", 3).coerceIn(1, 5),
                    pattern = obj.optString("pattern", "rhythmic_flow"),
                    colorR = obj.optInt("colorR", 14).coerceIn(10, 160),
                    colorG = obj.optInt("colorG", 22).coerceIn(10, 160),
                    colorB = obj.optInt("colorB", 46).coerceIn(10, 180),
                    beats = beats.ifEmpty { listOf(1, 0, 3, 2, 4, 1) },
                )
            )
        }
        require(sections.isNotEmpty()) { "لم يُولّد أي مقطع قابل للعب." }
        return AiLevelBlueprint(
            levelName = levelName.ifBlank { "DashForge AI" },
            description = description,
            sections = sections,
        )
    }
}
