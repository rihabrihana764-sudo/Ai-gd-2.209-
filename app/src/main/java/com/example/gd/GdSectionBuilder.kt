package com.example.gd

import kotlin.math.sin

data class AiSectionBlueprint(
    val title: String,
    val mode: GdGameMode,
    val speed: GdSpeed,
    val durationSeconds: Int,
    val intensity: Int, // 1..5
    val pattern: String, // e.g. "spike_steps", "orb_chain", "corridor_wave", "saw_weave", "pad_stairs", "dash_drop"
    val colorR: Int,
    val colorG: Int,
    val colorB: Int,
    val beats: List<Int>, // 0=open, 1=single spike/low, 2=double spike/high, 3=platform+pad, 4=orb jump, 5=pillar/saw, 6=dash/coin path
)

data class AiLevelBlueprint(
    val levelName: String,
    val description: String,
    val sections: List<AiSectionBlueprint>,
)

/**
 * Converts a structured AI Level Blueprint into playable, grid-aligned
 * Geometry Dash 2.2 objects with guaranteed clearances, portal transitions,
 * optional auto-decoration, color triggers, and reachable user coins.
 */
object GdSectionBuilder {

    fun buildLevel(
        request: LevelGenerationRequest,
        blueprint: AiLevelBlueprint,
    ): GdLevel {
        val base = request.baseLevel
        val objects = mutableListOf<GdObject>()
        val summaries = mutableListOf<GdSectionSummary>()

        var cursorX: Float
        var activeMode: GdGameMode
        var activeSpeed: GdSpeed

        if (base != null) {
            objects.addAll(base.objects)
            summaries.addAll(base.sections)
            val baseEnd = (base.maxX).coerceAtLeast(150f)
            cursorX = ((baseEnd / GD_TILE).toInt() + 6) * GD_TILE
            activeMode = base.usedModes.lastOrNull() ?: base.startMode
            activeSpeed = base.startSpeed
            // Find exact last portal state by X
            base.objects.sortedBy { it.x }.forEach { obj ->
                GdGameMode.fromPortalId(obj.id)?.let { activeMode = it }
                GdSpeed.fromPortalId(obj.id)?.let { activeSpeed = it }
            }
        } else {
            cursorX = 360f // Clean runway at start of level
            activeMode = blueprint.sections.firstOrNull()?.mode ?: request.startMode
            activeSpeed = blueprint.sections.firstOrNull()?.speed ?: request.startSpeed
            if (request.includeDeco) {
                addIntroDeco(objects, request.theme)
            }
        }

        val totalSections = blueprint.sections.size.coerceAtLeast(1)
        val coinSectionIndices = if (request.includeCoins) {
            val remaining = (3 - (base?.coinCount ?: 0)).coerceAtLeast(0)
            pickCoinSections(totalSections, remaining)
        } else emptySet()

        val initialStartX = cursorX

        blueprint.sections.forEachIndexed { sectionIndex, section ->
            val sectionStartX = cursorX
            val sectionColor = GdRgb(
                section.colorR.coerceIn(20, 255),
                section.colorG.coerceIn(20, 255),
                section.colorB.coerceIn(20, 255),
            )

            // Transition portals & color trigger
            if (sectionIndex > 0 || base != null) {
                if (section.mode != activeMode) {
                    objects.add(
                        GdObject(
                            id = section.mode.portalId,
                            x = cursorX,
                            y = portalYForMode(section.mode),
                            zLayer = 3,
                        )
                    )
                    activeMode = section.mode
                }
                if (section.speed != activeSpeed) {
                    objects.add(
                        GdObject(
                            id = section.speed.portalId,
                            x = cursorX + 45f,
                            y = 75f,
                            zLayer = 3,
                        )
                    )
                    activeSpeed = section.speed
                }
            }

            if (request.includeDeco) {
                // Real GD 2.2 Color Trigger targeting BG (1000) and Line (1002)
                objects.add(colorTrigger(x = cursorX, y = 375f, channel = 1000, rgb = sectionColor, duration = 0.6f))
                objects.add(
                    colorTrigger(
                        x = cursorX + 15f, y = 405f, channel = 1002,
                        rgb = brighten(sectionColor), duration = 0.4f,
                    )
                )
            }

            // Safety landing runway after portal
            cursorX += GD_TILE * 5f

            val beats = if (section.beats.isNotEmpty()) section.beats else defaultBeats(section.intensity)
            val spacingTiles = spacingTilesForDifficulty(request.difficulty, section.mode, section.speed)
            val placeCoinHere = sectionIndex in coinSectionIndices
            val coinBeat = beats.size / 2
            var coinPlaced = false

            val targetBeatsCount = computeTargetBeatCount(section, spacingTiles, request.length)
            for (b in 0 until targetBeatsCount) {
                val beatType = beats[b % beats.size].coerceIn(0, 6)
                val shouldPlaceCoin = placeCoinHere && !coinPlaced && b == coinBeat
                if (shouldPlaceCoin) coinPlaced = true

                cursorX = emitBeat(
                    objects = objects,
                    mode = section.mode,
                    beatType = beatType,
                    beatIndex = b,
                    cursorX = cursorX,
                    spacingTiles = spacingTiles,
                    difficulty = request.difficulty,
                    includeDeco = request.includeDeco,
                    placeCoin = shouldPlaceCoin,
                )
            }

            // Clean breathing space before next section
            cursorX += GD_TILE * 4f

            summaries.add(
                GdSectionSummary(
                    title = section.title,
                    mode = section.mode,
                    speed = section.speed,
                    startX = sectionStartX,
                    endX = cursorX,
                    pattern = section.pattern,
                    intensity = section.intensity.coerceIn(1, 5),
                    accentColor = sectionColor,
                    isAiGenerated = true,
                )
            )
        }

        // Celebratory finish gate at end
        addFinishGate(objects, cursorX + GD_TILE * 4f, request.includeDeco)

        val finalName = when {
            base != null && request.levelName.isNotBlank() -> request.levelName.trim()
            base != null -> base.name
            request.levelName.isNotBlank() -> request.levelName.trim()
            else -> blueprint.levelName.ifBlank { "DashForge AI" }
        }.take(20)

        val finalDesc = if (base != null) {
            (base.description.takeIf { it.isNotBlank() }?.let { "$it | " } ?: "") +
                "Completed with DashForge AI"
        } else {
            blueprint.description.ifBlank { "Generated with DashForge AI for GD 2.2" }
        }

        val estimatedTotalSec = ((cursorX / request.startSpeed.unitsPerSec).toInt())
        val lengthCode = when {
            estimatedTotalSec < 15 -> 0
            estimatedTotalSec < 40 -> 1
            estimatedTotalSec < 75 -> 2
            estimatedTotalSec < 120 -> 3
            else -> 4
        }

        return GdLevel(
            name = finalName,
            description = finalDesc,
            creator = base?.creator ?: "DashForge AI",
            songIndex = base?.songIndex ?: request.song.index,
            customSongId = base?.customSongId ?: 0,
            difficulty = request.difficulty,
            lengthCode = lengthCode,
            startMode = base?.startMode ?: (blueprint.sections.firstOrNull()?.mode ?: request.startMode),
            startSpeed = base?.startSpeed ?: (blueprint.sections.firstOrNull()?.speed ?: request.startSpeed),
            isPlatformer = base?.isPlatformer ?: request.isPlatformer,
            theme = base?.theme ?: request.theme,
            headerExtra = base?.headerExtra ?: emptyMap(),
            objects = objects.sortedBy { it.x },
            sections = summaries,
            originalMaxX = base?.maxX ?: if (base != null) initialStartX else null,
        )
    }

    private fun emitBeat(
        objects: MutableList<GdObject>,
        mode: GdGameMode,
        beatType: Int,
        beatIndex: Int,
        cursorX: Float,
        spacingTiles: Int,
        difficulty: GdDifficulty,
        includeDeco: Boolean,
        placeCoin: Boolean,
    ): Float {
        val step = GD_TILE * spacingTiles
        return when (mode) {
            GdGameMode.CUBE, GdGameMode.ROBOT -> emitGroundBeat(
                objects, beatType, beatIndex, cursorX, step, difficulty, includeDeco, placeCoin
            )
            GdGameMode.SHIP, GdGameMode.UFO, GdGameMode.SWING -> emitAerialBeat(
                objects, mode, beatType, beatIndex, cursorX, step, difficulty, includeDeco, placeCoin
            )
            GdGameMode.WAVE -> emitWaveBeat(
                objects, beatType, beatIndex, cursorX, step, difficulty, includeDeco, placeCoin
            )
            GdGameMode.BALL, GdGameMode.SPIDER -> emitGravitySwitchBeat(
                objects, mode, beatType, beatIndex, cursorX, step, difficulty, includeDeco, placeCoin
            )
        }
    }

    private fun emitGroundBeat(
        objects: MutableList<GdObject>,
        beatType: Int,
        beatIndex: Int,
        x: Float,
        step: Float,
        difficulty: GdDifficulty,
        includeDeco: Boolean,
        placeCoin: Boolean,
    ): Float {
        when (beatType) {
            0 -> {
                if (includeDeco && beatIndex % 2 == 0) {
                    objects.add(GdObject(GdObjectIds.DECO_STAR, x + 30f, 165f, colorChannel = 2, zLayer = -3))
                }
                if (placeCoin) {
                    objects.add(GdObject(GdObjectIds.USER_COIN, x + 30f, 135f, zLayer = 3))
                }
            }
            1 -> {
                // Single spike with optional deco pillar
                objects.add(GdObject(GdObjectIds.SPIKE, x, 15f, colorChannel = 3))
                if (includeDeco) {
                    objects.add(GdObject(GdObjectIds.DECO_GLOW_PILLAR, x, 135f, colorChannel = 2, zLayer = -3))
                }
                if (placeCoin) {
                    objects.add(GdObject(GdObjectIds.USER_COIN, x, 135f, zLayer = 3))
                }
            }
            2 -> {
                // Double spike (triple only on Insane/Demon)
                objects.add(GdObject(GdObjectIds.SPIKE, x, 15f, colorChannel = 3))
                objects.add(GdObject(GdObjectIds.SPIKE, x + GD_TILE, 15f, colorChannel = 3))
                if (difficulty == GdDifficulty.DEMON || (difficulty == GdDifficulty.INSANE && beatIndex % 3 == 0)) {
                    objects.add(GdObject(GdObjectIds.SPIKE_HALF, x + GD_TILE * 2f, 15f, colorChannel = 3))
                }
                if (placeCoin) {
                    objects.add(GdObject(GdObjectIds.USER_COIN, x + GD_TILE * 0.5f, 150f, zLayer = 3))
                }
            }
            3 -> {
                // Stepped platform with jump pad
                objects.add(GdObject(GdObjectIds.PAD_YELLOW, x, 4f, colorChannel = 4))
                val platX = x + GD_TILE * 2f
                for (i in 0..2) {
                    objects.add(GdObject(GdObjectIds.BLOCK_BASIC, platX + i * GD_TILE, 45f, colorChannel = 1))
                    if (includeDeco) {
                        objects.add(GdObject(GdObjectIds.DECO_NEON_LINE, platX + i * GD_TILE, 62f, colorChannel = 2))
                    }
                }
                objects.add(GdObject(GdObjectIds.SPIKE, platX + GD_TILE * 2f, 75f, colorChannel = 3))
                if (placeCoin) {
                    objects.add(GdObject(GdObjectIds.USER_COIN, platX + GD_TILE, 165f, zLayer = 3))
                }
                return platX + step + GD_TILE * 2f
            }
            4 -> {
                // Pit spike bridge with jump orb
                objects.add(GdObject(GdObjectIds.SPIKE, x, 15f, colorChannel = 3))
                objects.add(GdObject(GdObjectIds.SPIKE, x + GD_TILE, 15f, colorChannel = 3))
                objects.add(GdObject(GdObjectIds.SPIKE, x + GD_TILE * 2f, 15f, colorChannel = 3))
                val orbId = if (beatIndex % 3 == 0) GdObjectIds.ORB_PINK else GdObjectIds.ORB_YELLOW
                objects.add(GdObject(orbId, x + GD_TILE, 75f, colorChannel = 4, zLayer = 3))
                if (placeCoin) {
                    objects.add(GdObject(GdObjectIds.USER_COIN, x + GD_TILE, 165f, zLayer = 3))
                }
                return x + step + GD_TILE * 2f
            }
            5 -> {
                // Block tower jump
                objects.add(GdObject(GdObjectIds.BLOCK_BASIC, x, 15f, colorChannel = 1))
                objects.add(GdObject(GdObjectIds.BLOCK_BEVEL, x + GD_TILE, 45f, colorChannel = 1))
                objects.add(GdObject(GdObjectIds.BLOCK_BEVEL, x + GD_TILE * 2f, 45f, colorChannel = 1))
                objects.add(GdObject(GdObjectIds.SPIKE, x + GD_TILE * 3f, 15f, colorChannel = 3))
                if (placeCoin) {
                    objects.add(GdObject(GdObjectIds.USER_COIN, x + GD_TILE * 1.5f, 135f, zLayer = 3))
                }
                return x + step + GD_TILE * 2f
            }
            else -> {
                // High-energy dash orb + safe spikes underneath
                objects.add(GdObject(GdObjectIds.ORB_DASH_GREEN, x, 60f, zLayer = 3))
                for (i in 1..3) {
                    objects.add(GdObject(GdObjectIds.SPIKE, x + i * GD_TILE, 15f, colorChannel = 3))
                }
                if (placeCoin) {
                    objects.add(GdObject(GdObjectIds.USER_COIN, x + GD_TILE * 2f, 105f, zLayer = 3))
                }
                return x + step + GD_TILE * 3f
            }
        }
        return x + step
    }

    private fun emitAerialBeat(
        objects: MutableList<GdObject>,
        mode: GdGameMode,
        beatType: Int,
        beatIndex: Int,
        x: Float,
        step: Float,
        difficulty: GdDifficulty,
        includeDeco: Boolean,
        placeCoin: Boolean,
    ): Float {
        // Compute flowing sine height for natural ship/UFO/swing flight
        val waveHeight = 75f + (sin(beatIndex * 0.85) * 60f).toFloat()
        val gapTiles = when (difficulty) {
            GdDifficulty.EASY, GdDifficulty.NORMAL -> 5f
            GdDifficulty.HARD, GdDifficulty.HARDER -> 4f
            else -> 3.5f
        }
        val centerY = waveHeight.coerceIn(105f, 225f)
        val halfGap = gapTiles * GD_TILE * 0.5f

        when (beatType % 4) {
            0, 1 -> {
                // Gate pillar top & bottom
                val bottomTopY = (centerY - halfGap).coerceAtLeast(30f)
                val topBottomY = (centerY + halfGap).coerceAtMost(315f)
                objects.add(GdObject(GdObjectIds.BLOCK_BASIC, x, bottomTopY - 15f, colorChannel = 1))
                objects.add(GdObject(GdObjectIds.SPIKE, x, bottomTopY + 15f, colorChannel = 3))
                objects.add(GdObject(GdObjectIds.BLOCK_BASIC, x, topBottomY + 15f, colorChannel = 1))
                objects.add(GdObject(GdObjectIds.SPIKE, x, topBottomY - 15f, flipY = true, colorChannel = 3))
            }
            2 -> {
                // Floating sawblade weave
                val sawId = if (mode == GdGameMode.SWING) GdObjectIds.SAW_LARGE else GdObjectIds.SAW_SMALL
                objects.add(GdObject(sawId, x, centerY, colorChannel = 3))
                if (includeDeco) {
                    objects.add(GdObject(GdObjectIds.DECO_STAR, x, centerY + 90f, colorChannel = 2, zLayer = -3))
                }
            }
            else -> {
                // Gravity/jump orb incentive inside aerial tunnel
                val orbId = if (mode == GdGameMode.SWING) GdObjectIds.ORB_BLUE else GdObjectIds.ORB_YELLOW
                objects.add(GdObject(orbId, x, centerY, zLayer = 3))
                objects.add(GdObject(GdObjectIds.BLOCK_SLAB, x, (centerY - halfGap).coerceAtLeast(25f), colorChannel = 1))
            }
        }
        if (placeCoin) {
            objects.add(GdObject(GdObjectIds.USER_COIN, x + 30f, centerY, zLayer = 3))
        }
        return x + step.coerceAtLeast(GD_TILE * 5f)
    }

    private fun emitWaveBeat(
        objects: MutableList<GdObject>,
        beatType: Int,
        beatIndex: Int,
        x: Float,
        step: Float,
        difficulty: GdDifficulty,
        includeDeco: Boolean,
        placeCoin: Boolean,
    ): Float {
        // Diagonal neon wave corridor
        val yLow = 45f + (beatIndex % 3) * 30f
        val corridorGap = when (difficulty) {
            GdDifficulty.EASY, GdDifficulty.NORMAL -> 150f
            GdDifficulty.HARD, GdDifficulty.HARDER -> 120f
            else -> 105f
        }
        val yHigh = (yLow + corridorGap).coerceAtMost(315f)
        val segStep = step.coerceAtLeast(GD_TILE * 4f)

        objects.add(GdObject(GdObjectIds.BLOCK_BEVEL, x, yLow, rotation = if (beatIndex % 2 == 0) 45f else -45f, colorChannel = 1))
        objects.add(GdObject(GdObjectIds.BLOCK_BEVEL, x, yHigh, rotation = if (beatIndex % 2 == 0) 45f else -45f, colorChannel = 1))
        if (beatType >= 4) {
            objects.add(GdObject(GdObjectIds.SAW_SMALL, x + segStep * 0.5f, (yLow + yHigh) * 0.5f, colorChannel = 3))
        }
        if (includeDeco) {
            objects.add(GdObject(GdObjectIds.DECO_NEON_LINE, x, yLow + 18f, colorChannel = 2, zLayer = -1))
            objects.add(GdObject(GdObjectIds.DECO_NEON_LINE, x, yHigh - 18f, colorChannel = 2, zLayer = -1))
        }
        if (placeCoin) {
            objects.add(GdObject(GdObjectIds.USER_COIN, x + 30f, (yLow + yHigh) * 0.5f, zLayer = 3))
        }
        return x + segStep
    }

    private fun emitGravitySwitchBeat(
        objects: MutableList<GdObject>,
        mode: GdGameMode,
        beatType: Int,
        beatIndex: Int,
        x: Float,
        step: Float,
        difficulty: GdDifficulty,
        includeDeco: Boolean,
        placeCoin: Boolean,
    ): Float {
        val segStep = step.coerceAtLeast(GD_TILE * 5f)
        val ceilingY = 225f
        // Place solid ceiling bar for Ball / Spider
        for (i in 0..3) {
            objects.add(GdObject(GdObjectIds.BLOCK_BASIC, x + i * GD_TILE, ceilingY, colorChannel = 1))
        }
        if (beatIndex % 2 == 0) {
            // Obstacle on floor → flip up
            objects.add(GdObject(GdObjectIds.SPIKE, x + GD_TILE, 15f, colorChannel = 3))
            if (beatType >= 3) {
                objects.add(GdObject(GdObjectIds.SPIKE, x + GD_TILE * 2f, 15f, colorChannel = 3))
            }
            if (mode == GdGameMode.SPIDER && difficulty.stars >= 6) {
                objects.add(GdObject(GdObjectIds.PAD_SPIDER, x, 12f, zLayer = 3))
            }
        } else {
            // Obstacle on ceiling → flip down
            objects.add(GdObject(GdObjectIds.SPIKE, x + GD_TILE, ceilingY - GD_TILE, flipY = true, colorChannel = 3))
            if (beatType >= 3) {
                objects.add(GdObject(GdObjectIds.SPIKE, x + GD_TILE * 2f, ceilingY - GD_TILE, flipY = true, colorChannel = 3))
            }
        }
        if (includeDeco) {
            objects.add(GdObject(GdObjectIds.DECO_GLOW_PILLAR, x + GD_TILE * 1.5f, 120f, colorChannel = 2, zLayer = -3))
        }
        if (placeCoin) {
            objects.add(GdObject(GdObjectIds.USER_COIN, x + GD_TILE * 2f, 120f, zLayer = 3))
        }
        return x + segStep
    }

    private fun addIntroDeco(objects: MutableList<GdObject>, theme: GdThemePreset) {
        for (i in 0..3) {
            objects.add(GdObject(GdObjectIds.DECO_GLOW_PILLAR, 120f + i * 60f, 150f, colorChannel = 2, zLayer = -3))
            objects.add(GdObject(GdObjectIds.DECO_STAR, 150f + i * 60f, 210f, colorChannel = 4, zLayer = -3))
        }
        objects.add(colorTrigger(60f, 375f, 1000, theme.bg, 0.2f))
    }

    private fun addFinishGate(objects: MutableList<GdObject>, x: Float, includeDeco: Boolean) {
        for (row in 0..5) {
            objects.add(GdObject(GdObjectIds.BLOCK_BEVEL, x, 15f + row * GD_TILE, colorChannel = 2, zLayer = -1))
        }
        if (includeDeco) {
            objects.add(GdObject(GdObjectIds.DECO_STAR, x, 225f, colorChannel = 4, zLayer = 3))
            objects.add(GdObject(GdObjectIds.DECO_STAR, x + 45f, 180f, colorChannel = 4, zLayer = 3))
        }
    }

    private fun colorTrigger(x: Float, y: Float, channel: Int, rgb: GdRgb, duration: Float): GdObject {
        val raw = "1,${GdObjectIds.TRIGGER_COLOR},2,${x.toInt()},3,${y.toInt()},7,${rgb.r},8,${rgb.g},9,${rgb.b},10,$duration,23,$channel,35,1"
        return GdObject(id = GdObjectIds.TRIGGER_COLOR, x = x, y = y, rawProps = raw)
    }

    private fun portalYForMode(mode: GdGameMode): Float = when (mode) {
        GdGameMode.SHIP, GdGameMode.UFO, GdGameMode.WAVE, GdGameMode.SWING -> 105f
        GdGameMode.BALL, GdGameMode.SPIDER -> 90f
        else -> 60f
    }

    private fun spacingTilesForDifficulty(
        difficulty: GdDifficulty,
        mode: GdGameMode,
        speed: GdSpeed,
    ): Int {
        val base = when (difficulty) {
            GdDifficulty.EASY -> 7
            GdDifficulty.NORMAL -> 6
            GdDifficulty.HARD -> 5
            GdDifficulty.HARDER -> 5
            GdDifficulty.INSANE -> 4
            GdDifficulty.DEMON -> 4
        }
        val speedBoost = when (speed) {
            GdSpeed.SLOW -> -1
            GdSpeed.NORMAL -> 0
            GdSpeed.FAST -> 1
            GdSpeed.VERY_FAST -> 1
            GdSpeed.HYPER -> 2
        }
        val modeBoost = if (mode == GdGameMode.WAVE || mode == GdGameMode.SHIP) 0 else 0
        return (base + speedBoost + modeBoost).coerceIn(4, 9)
    }

    private fun computeTargetBeatCount(
        section: AiSectionBlueprint,
        spacingTiles: Int,
        length: GdLength,
    ): Int {
        val secs = section.durationSeconds.coerceIn(5, 18)
        val rawBeats = ((secs * section.speed.unitsPerSec) / (spacingTiles * GD_TILE)).toInt()
        val cap = when (length) {
            GdLength.SHORT -> 10
            GdLength.MEDIUM -> 14
            GdLength.LONG -> 18
        }
        return rawBeats.coerceIn(5, cap)
    }

    private fun defaultBeats(intensity: Int): List<Int> = when (intensity.coerceIn(1, 5)) {
        1 -> listOf(0, 1, 0, 1, 3, 0)
        2 -> listOf(1, 0, 3, 1, 4, 1)
        3 -> listOf(1, 2, 3, 4, 1, 5)
        4 -> listOf(2, 4, 5, 6, 2, 3)
        else -> listOf(2, 6, 4, 2, 5, 6)
    }

    private fun pickCoinSections(total: Int, needed: Int): Set<Int> {
        if (needed <= 0 || total <= 0) return emptySet()
        val picked = linkedSetOf<Int>()
        for (i in 0 until needed.coerceAtMost(total)) {
            val idx = ((i + 1) * total) / (needed + 1)
            picked.add(idx.coerceIn(0, total - 1))
        }
        return picked
    }

    private fun brighten(rgb: GdRgb): GdRgb = GdRgb(
        (rgb.r + 75).coerceAtMost(255),
        (rgb.g + 75).coerceAtMost(255),
        (rgb.b + 75).coerceAtMost(255),
    )
}
