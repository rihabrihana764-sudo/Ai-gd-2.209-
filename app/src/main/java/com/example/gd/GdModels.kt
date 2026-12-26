package com.example.gd

import androidx.compose.ui.graphics.Color

enum class GdGameMode(
    val headerId: Int,
    val portalId: Int,
    val labelAr: String,
    val labelEn: String,
    val accentHex: Long,
) {
    CUBE(0, GdObjectIds.PORTAL_CUBE, "مكعب", "Cube", 0xFF00E5FF),
    SHIP(1, GdObjectIds.PORTAL_SHIP, "سفينة", "Ship", 0xFFFF4D8D),
    BALL(2, GdObjectIds.PORTAL_BALL, "كرة", "Ball", 0xFFFF6D00),
    UFO(3, GdObjectIds.PORTAL_UFO, "صحن طائر", "UFO", 0xFFFFD600),
    WAVE(4, GdObjectIds.PORTAL_WAVE, "ويف", "Wave", 0xFF38F9D7),
    ROBOT(5, GdObjectIds.PORTAL_ROBOT, "روبوت", "Robot", 0xFFCBD5E1),
    SPIDER(6, GdObjectIds.PORTAL_SPIDER, "عنكبوت", "Spider", 0xFFB388FF),
    SWING(7, GdObjectIds.PORTAL_SWING, "سوينج 2.2", "Swing", 0xFFA3FF12);

    val accentColor: Color get() = Color(accentHex)

    companion object {
        fun fromHeaderId(id: Int): GdGameMode = entries.firstOrNull { it.headerId == id } ?: CUBE
        fun fromPortalId(portalId: Int): GdGameMode? = entries.firstOrNull { it.portalId == portalId }
        fun fromName(raw: String): GdGameMode {
            val normalized = raw.trim().lowercase()
            return entries.firstOrNull {
                it.name.lowercase() == normalized || it.labelEn.lowercase() == normalized
            } ?: CUBE
        }
    }
}

enum class GdSpeed(
    val headerId: Int,
    val portalId: Int,
    val label: String,
    val labelAr: String,
    val unitsPerSec: Float,
) {
    SLOW(1, GdObjectIds.SPEED_05X, "0.5x", "بطيء", 251.16f),
    NORMAL(0, GdObjectIds.SPEED_1X, "1x", "عادي", 311.58f),
    FAST(2, GdObjectIds.SPEED_2X, "2x", "سريع", 387.42f),
    VERY_FAST(3, GdObjectIds.SPEED_3X, "3x", "سريع جداً", 468.0f),
    HYPER(4, GdObjectIds.SPEED_4X, "4x", "خارق", 576.0f);

    companion object {
        fun fromHeaderId(id: Int): GdSpeed = entries.firstOrNull { it.headerId == id } ?: NORMAL
        fun fromPortalId(portalId: Int): GdSpeed? = entries.firstOrNull { it.portalId == portalId }
        fun fromName(raw: String): GdSpeed {
            val n = raw.trim().lowercase()
            return when {
                "0.5" in n || "slow" in n -> SLOW
                "2" in n || "fast" in n && "very" !in n -> FAST
                "3" in n || "very" in n -> VERY_FAST
                "4" in n || "hyper" in n -> HYPER
                else -> NORMAL
            }
        }
    }
}

enum class GdDifficulty(
    val stars: Int,
    val labelAr: String,
    val labelEn: String,
    val ratingCode: Int,
    val accentHex: Long,
) {
    EASY(2, "سهل", "Easy", 10, 0xFF00E5FF),
    NORMAL(3, "عادي", "Normal", 20, 0xFFA3FF12),
    HARD(4, "صعب", "Hard", 30, 0xFFFFD600),
    HARDER(6, "أصعب", "Harder", 40, 0xFFFF8A00),
    INSANE(8, "جنوني", "Insane", 50, 0xFFFF4D8D),
    DEMON(10, "ديمون", "Demon", 50, 0xFFFF1744);

    val accentColor: Color get() = Color(accentHex)
}

enum class GdLength(
    val code: Int,
    val labelAr: String,
    val targetSeconds: Int,
    val sectionCount: Int,
) {
    SHORT(1, "قصيرة ~30ث", 30, 4),
    MEDIUM(2, "متوسطة ~60ث", 58, 6),
    LONG(3, "طويلة ~90ث", 88, 9),
}

data class GdRgb(val r: Int, val g: Int, val b: Int) {
    fun toComposeColor(): Color = Color(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
}

enum class GdThemePreset(
    val labelAr: String,
    val labelEn: String,
    val bgId: Int,
    val groundId: Int,
    val bg: GdRgb,
    val ground: GdRgb,
    val line: GdRgb,
    val obj: GdRgb,
    val accent: GdRgb,
    val hazard: GdRgb,
) {
    NEON_CYBER(
        "نيون سايبر", "Neon Cyber", 13, 17,
        bg = GdRgb(10, 18, 42),
        ground = GdRgb(8, 12, 28),
        line = GdRgb(0, 229, 255),
        obj = GdRgb(24, 38, 68),
        accent = GdRgb(0, 229, 255),
        hazard = GdRgb(255, 77, 141),
    ),
    SOLAR_LIME(
        "طاقة لايم", "Neon Lime", 15, 19,
        bg = GdRgb(12, 26, 22),
        ground = GdRgb(8, 18, 14),
        line = GdRgb(163, 255, 18),
        obj = GdRgb(18, 44, 34),
        accent = GdRgb(163, 255, 18),
        hazard = GdRgb(255, 214, 0),
    ),
    CRIMSON_DEMON(
        "ديمون قرمزي", "Crimson Hell", 22, 18,
        bg = GdRgb(34, 8, 16),
        ground = GdRgb(20, 4, 10),
        line = GdRgb(255, 56, 96),
        obj = GdRgb(48, 14, 24),
        accent = GdRgb(255, 77, 109),
        hazard = GdRgb(255, 138, 0),
    ),
    ARCTIC_PULSE(
        "نبض قطبي", "Arctic Pulse", 17, 14,
        bg = GdRgb(12, 28, 56),
        ground = GdRgb(8, 18, 38),
        line = GdRgb(128, 232, 255),
        obj = GdRgb(22, 48, 86),
        accent = GdRgb(100, 255, 218),
        hazard = GdRgb(255, 255, 255),
    ),
    SOLAR_FLARE(
        "وهج شمسي", "Solar Flare", 19, 15,
        bg = GdRgb(38, 16, 8),
        ground = GdRgb(24, 10, 6),
        line = GdRgb(255, 196, 0),
        obj = GdRgb(56, 26, 12),
        accent = GdRgb(255, 145, 0),
        hazard = GdRgb(255, 61, 113),
    ),
    VOID_MATRIX(
        "مصفوفة الظلام", "Void Matrix", 28, 21,
        bg = GdRgb(18, 10, 36),
        ground = GdRgb(10, 6, 22),
        line = GdRgb(180, 120, 255),
        obj = GdRgb(30, 18, 56),
        accent = GdRgb(180, 120, 255),
        hazard = GdRgb(0, 229, 255),
    ),
}

enum class GdOfficialSong(val index: Int, val title: String, val bpm: Int) {
    STEREO_MADNESS(0, "Stereo Madness", 160),
    BACK_ON_TRACK(1, "Back On Track", 142),
    POLARGEIST(2, "Polargeist", 163),
    DRY_OUT(3, "Dry Out", 140),
    BASE_AFTER_BASE(4, "Base After Base", 142),
    CANT_LET_GO(5, "Can't Let Go", 128),
    JUMPER(6, "Jumper", 140),
    TIME_MACHINE(7, "Time Machine", 140),
    CYCLES(8, "Cycles", 142),
    XSTEP(9, "xStep", 130),
    CLUTTERFUNK(10, "Clutterfunk", 140),
    THEORY_OF_EVERYTHING(11, "Theory of Everything", 135),
    ELECTROMAN_ADVENTURES(12, "Electroman Adventures", 140),
    CLUBSTEP(13, "Clubstep", 128),
    ELECTRODYNAMIX(14, "Electrodynamix", 128),
    HEXAGON_FORCE(15, "Hexagon Force", 128),
    BLAST_PROCESSING(16, "Blast Processing", 128),
    TOE_2(17, "Theory of Everything 2", 130),
    GEOMETRICAL_DOMINATOR(18, "Geometrical Dominator", 138),
    DEADLOCKED(19, "Deadlocked", 137),
    FINGERDASH(20, "Fingerdash", 124),
    DASH(21, "Dash (2.2)", 128);

    companion object {
        fun fromIndex(idx: Int): GdOfficialSong = entries.firstOrNull { it.index == idx } ?: DASH
    }
}

data class GdObject(
    val id: Int,
    val x: Float,
    val y: Float,
    val flipX: Boolean = false,
    val flipY: Boolean = false,
    val rotation: Float = 0f,
    val colorChannel: Int = 0,
    val zLayer: Int = 1,
    val zOrder: Int = 0,
    val scale: Float = 1f,
    val rawProps: String? = null,
)

data class GdSectionSummary(
    val title: String,
    val mode: GdGameMode,
    val speed: GdSpeed,
    val startX: Float,
    val endX: Float,
    val pattern: String,
    val intensity: Int,
    val accentColor: GdRgb,
    val isAiGenerated: Boolean = true,
)

data class GdLevel(
    val name: String,
    val description: String,
    val creator: String = "DashForge AI",
    val songIndex: Int = GdOfficialSong.DASH.index,
    val customSongId: Int = 0,
    val difficulty: GdDifficulty = GdDifficulty.HARD,
    val lengthCode: Int = GdLength.MEDIUM.code,
    val startMode: GdGameMode = GdGameMode.CUBE,
    val startSpeed: GdSpeed = GdSpeed.NORMAL,
    val isPlatformer: Boolean = false,
    val theme: GdThemePreset = GdThemePreset.NEON_CYBER,
    val headerExtra: Map<String, String> = emptyMap(),
    val objects: List<GdObject>,
    val sections: List<GdSectionSummary>,
    val originalMaxX: Float? = null,
    val sourceBinaryVersion: Int = GD_22_BINARY_VERSION,
    val createdAtMs: Long = System.currentTimeMillis(),
    val localId: Long = 0L,
) {
    val maxX: Float get() = objects.maxOfOrNull { it.x } ?: 0f
    val estimatedSeconds: Int
        get() {
            val unitsPerSec = startSpeed.unitsPerSec.coerceAtLeast(250f)
            return ((maxX / unitsPerSec).toInt()).coerceAtLeast(5)
        }
    val coinCount: Int get() = objects.count { it.id == GdObjectIds.USER_COIN }
    val usedModes: List<GdGameMode>
        get() {
            val set = linkedSetOf(startMode)
            objects.forEach { GdGameMode.fromPortalId(it.id)?.let { m -> set.add(m) } }
            return set.toList()
        }
}

data class ImportedLevelInfo(
    val name: String,
    val creator: String,
    val objectCount: Int,
    val maxX: Float,
    val lastMode: GdGameMode,
    val lastSpeed: GdSpeed,
    val songIndex: Int,
    val binaryVersion: Int,
    val level: GdLevel,
)

data class LevelGenerationRequest(
    val prompt: String,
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
    val baseLevel: GdLevel? = null,
)

const val GD_22_BINARY_VERSION = 42
const val GD_TILE = 30f
