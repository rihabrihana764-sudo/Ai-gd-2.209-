package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import com.example.gd.GD_TILE
import com.example.gd.GdGameMode
import com.example.gd.GdLevel
import com.example.gd.GdObjectIds
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.PlasmaPink
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SolarOrange
import kotlin.math.abs
import kotlin.math.sin

/**
 * Real-time interactive Geometry Dash 2.2 Blueprint Canvas.
 * Draws blocks, spikes, sawblades, jump pads, orbs, portals, user coins,
 * the AI-continuation seam line, and a live animated player cube marker.
 */
@Composable
fun GdBlueprintCanvas(
    level: GdLevel,
    scrollX: Float,
    zoom: Float,
    isPlaying: Boolean,
    onDragScroll: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgTop = level.theme.bg.toComposeColor()
    val groundColor = level.theme.ground.toComposeColor()
    val lineColor = level.theme.line.toComposeColor()
    val objColor = level.theme.obj.toComposeColor()
    val accentColor = level.theme.accent.toComposeColor()
    val hazardColor = level.theme.hazard.toComposeColor()

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(zoom) {
                detectHorizontalDragGestures { _, dragAmount ->
                    onDragScroll(-dragAmount / zoom)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val groundScreenY = h * 0.80f
        val unitPx = (h / 390f) * zoom
        val tilePx = GD_TILE * unitPx

        // Sky atmospheric gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF060910),
                    bgTop,
                    bgTop.copy(alpha = 0.85f),
                ),
                startY = 0f,
                endY = groundScreenY,
            ),
            size = Size(w, groundScreenY),
        )

        // Blueprint scrolling grid lines
        val gridAlpha = 0.10f
        val firstGridX = -(scrollX * unitPx) % tilePx
        var gx = firstGridX
        while (gx < w) {
            drawLine(
                color = lineColor.copy(alpha = gridAlpha),
                start = Offset(gx, 0f),
                end = Offset(gx, groundScreenY),
                strokeWidth = 1f,
            )
            gx += tilePx
        }
        var gy = groundScreenY
        while (gy > 0f) {
            drawLine(
                color = lineColor.copy(alpha = gridAlpha),
                start = Offset(0f, gy),
                end = Offset(w, gy),
                strokeWidth = 1f,
            )
            gy -= tilePx
        }

        // Visible world bounds for crisp performance on large imported .gmd levels
        val minWorldX = scrollX - 120f
        val maxWorldX = scrollX + (w / unitPx) + 120f

        // Render AI continuation seam marker if this level completed an existing file
        level.originalMaxX?.let { seamX ->
            if (seamX in minWorldX..maxWorldX) {
                val sx = (seamX - scrollX) * unitPx
                drawRect(
                    color = NeonLime.copy(alpha = 0.08f),
                    topLeft = Offset(sx, 0f),
                    size = Size((w - sx).coerceAtLeast(0f), groundScreenY),
                )
                drawLine(
                    color = NeonLime,
                    start = Offset(sx, 0f),
                    end = Offset(sx, groundScreenY),
                    strokeWidth = 3f,
                )
            }
        }

        // Render objects in depth order: deco -> blocks -> hazards -> interactive/portals
        val visible = level.objects.filter { it.x in minWorldX..maxWorldX }
        for (obj in visible) {
            val sx = (obj.x - scrollX) * unitPx
            val sy = groundScreenY - (obj.y * unitPx)
            val s = tilePx * obj.scale.coerceIn(0.4f, 2.5f)

            when (obj.id) {
                in GdObjectIds.decoIds -> {
                    if (obj.id == GdObjectIds.DECO_GLOW_PILLAR) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(accentColor.copy(alpha = 0.28f), Color.Transparent)
                            ),
                            topLeft = Offset(sx - s * 0.25f, sy - s * 3f),
                            size = Size(s * 0.5f, s * 3f),
                        )
                    } else if (obj.id == GdObjectIds.DECO_NEON_LINE) {
                        drawLine(
                            color = accentColor.copy(alpha = 0.7f),
                            start = Offset(sx - s * 0.5f, sy),
                            end = Offset(sx + s * 0.5f, sy),
                            strokeWidth = 3f,
                        )
                    } else {
                        drawCircle(
                            color = accentColor.copy(alpha = 0.55f),
                            radius = s * 0.22f,
                            center = Offset(sx, sy),
                        )
                    }
                }

                in GdObjectIds.solidBlockIds -> {
                    rotate(degrees = obj.rotation, pivot = Offset(sx, sy)) {
                        drawRoundRect(
                            color = objColor,
                            topLeft = Offset(sx - s * 0.5f, sy - s * 0.5f),
                            size = Size(s, s),
                            cornerRadius = CornerRadius(3f, 3f),
                        )
                        drawRoundRect(
                            color = lineColor,
                            topLeft = Offset(sx - s * 0.5f, sy - s * 0.5f),
                            size = Size(s, s),
                            cornerRadius = CornerRadius(3f, 3f),
                            style = Stroke(width = 2.2f),
                        )
                        // Inner GD beveled highlight
                        drawRect(
                            color = Color.White.copy(alpha = 0.14f),
                            topLeft = Offset(sx - s * 0.30f, sy - s * 0.30f),
                            size = Size(s * 0.60f, s * 0.60f),
                        )
                    }
                }

                in GdObjectIds.slabIds -> {
                    drawRoundRect(
                        color = objColor,
                        topLeft = Offset(sx - s * 0.5f, sy - s * 0.22f),
                        size = Size(s, s * 0.44f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                    drawRoundRect(
                        color = lineColor,
                        topLeft = Offset(sx - s * 0.5f, sy - s * 0.22f),
                        size = Size(s, s * 0.44f),
                        cornerRadius = CornerRadius(2f, 2f),
                        style = Stroke(width = 2f),
                    )
                }

                in GdObjectIds.spikeIds, in GdObjectIds.halfSpikeIds -> {
                    val spikeH = if (obj.id in GdObjectIds.halfSpikeIds) s * 0.55f else s * 0.96f
                    val path = Path().apply {
                        if (obj.flipY) {
                            moveTo(sx - s * 0.46f, sy - spikeH * 0.5f)
                            lineTo(sx + s * 0.46f, sy - spikeH * 0.5f)
                            lineTo(sx, sy + spikeH * 0.5f)
                            close()
                        } else {
                            moveTo(sx - s * 0.46f, sy + spikeH * 0.5f)
                            lineTo(sx + s * 0.46f, sy + spikeH * 0.5f)
                            lineTo(sx, sy - spikeH * 0.5f)
                            close()
                        }
                    }
                    drawPath(path, color = Color(0xFF140B16))
                    drawPath(path, color = hazardColor, style = Stroke(width = 2.4f))
                }

                in GdObjectIds.sawIds -> {
                    val r = if (obj.id == GdObjectIds.SAW_LARGE) s * 0.9f else s * 0.58f
                    drawCircle(color = hazardColor.copy(alpha = 0.20f), radius = r * 1.12f, center = Offset(sx, sy))
                    drawCircle(color = Color(0xFF1D0D1A), radius = r, center = Offset(sx, sy))
                    drawCircle(color = hazardColor, radius = r, center = Offset(sx, sy), style = Stroke(width = 2.6f))
                    drawCircle(color = Color.White, radius = r * 0.25f, center = Offset(sx, sy))
                }

                in GdObjectIds.padIds -> {
                    val padColor = when (obj.id) {
                        GdObjectIds.PAD_PINK -> PlasmaPink
                        GdObjectIds.PAD_BLUE -> ElectricCyan
                        GdObjectIds.PAD_RED -> Color(0xFFFF3D00)
                        GdObjectIds.PAD_SPIDER -> Color(0xFFB388FF)
                        else -> SolarGold
                    }
                    drawRoundRect(
                        color = padColor,
                        topLeft = Offset(sx - s * 0.42f, sy - s * 0.16f),
                        size = Size(s * 0.84f, s * 0.30f),
                        cornerRadius = CornerRadius(s * 0.15f, s * 0.15f),
                    )
                    drawRoundRect(
                        color = padColor.copy(alpha = 0.3f),
                        topLeft = Offset(sx - s * 0.52f, sy - s * 0.30f),
                        size = Size(s * 1.04f, s * 0.45f),
                        cornerRadius = CornerRadius(s * 0.2f, s * 0.2f),
                    )
                }

                in GdObjectIds.orbIds -> {
                    val orbColor = when (obj.id) {
                        GdObjectIds.ORB_PINK, GdObjectIds.ORB_DASH_PINK -> PlasmaPink
                        GdObjectIds.ORB_BLUE -> ElectricCyan
                        GdObjectIds.ORB_GREEN, GdObjectIds.ORB_DASH_GREEN -> NeonLime
                        GdObjectIds.ORB_RED -> SolarOrange
                        GdObjectIds.ORB_SPIDER -> Color(0xFFB388FF)
                        else -> SolarGold
                    }
                    drawCircle(color = orbColor.copy(alpha = 0.28f), radius = s * 0.56f, center = Offset(sx, sy))
                    drawCircle(color = orbColor, radius = s * 0.34f, center = Offset(sx, sy))
                    drawCircle(
                        color = Color.White,
                        radius = s * 0.44f,
                        center = Offset(sx, sy),
                        style = Stroke(width = 1.8f),
                    )
                }

                in GdObjectIds.modePortalIds -> {
                    val modeColor = GdGameMode.fromPortalId(obj.id)?.accentColor ?: ElectricCyan
                    drawOval(
                        color = modeColor.copy(alpha = 0.22f),
                        topLeft = Offset(sx - s * 0.52f, sy - s * 1.45f),
                        size = Size(s * 1.04f, s * 2.9f),
                    )
                    drawOval(
                        color = modeColor,
                        topLeft = Offset(sx - s * 0.40f, sy - s * 1.35f),
                        size = Size(s * 0.80f, s * 2.7f),
                        style = Stroke(width = 3.6f),
                    )
                }

                in GdObjectIds.speedPortalIds -> {
                    val arrowColor = when (obj.id) {
                        GdObjectIds.SPEED_05X -> SolarOrange
                        GdObjectIds.SPEED_1X -> ElectricCyan
                        GdObjectIds.SPEED_2X -> NeonLime
                        GdObjectIds.SPEED_3X -> PlasmaPink
                        else -> Color(0xFFFF1744)
                    }
                    val p = Path().apply {
                        moveTo(sx - s * 0.30f, sy - s * 0.65f)
                        lineTo(sx + s * 0.35f, sy)
                        lineTo(sx - s * 0.30f, sy + s * 0.65f)
                    }
                    drawPath(p, color = arrowColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
                }

                GdObjectIds.USER_COIN -> {
                    drawCircle(color = SolarGold.copy(alpha = 0.28f), radius = s * 0.68f, center = Offset(sx, sy))
                    drawCircle(color = SolarGold, radius = s * 0.45f, center = Offset(sx, sy))
                    drawCircle(
                        color = Color.White,
                        radius = s * 0.28f,
                        center = Offset(sx, sy),
                        style = Stroke(width = 2f),
                    )
                }

                in GdObjectIds.triggerIds -> {
                    // Subtle top-rail trigger badge
                    val badgeY = 18f
                    drawCircle(color = ElectricCyan.copy(alpha = 0.5f), radius = 6f, center = Offset(sx, badgeY))
                }
            }
        }

        // Animated neon player cube preview cursor
        val playerScreenX = w * 0.20f
        val bob = if (isPlaying) abs(sin(scrollX * 0.035f)) * tilePx * 1.1f else 0f
        val playerY = groundScreenY - tilePx * 0.5f - bob
        val cubeSize = tilePx * 0.92f
        val spin = if (isPlaying) (scrollX * 0.9f) % 360f else 0f
        rotate(degrees = spin, pivot = Offset(playerScreenX, playerY)) {
            drawRoundRect(
                color = NeonLime,
                topLeft = Offset(playerScreenX - cubeSize * 0.5f, playerY - cubeSize * 0.5f),
                size = Size(cubeSize, cubeSize),
                cornerRadius = CornerRadius(4f, 4f),
            )
            drawRoundRect(
                color = Color(0xFF0A0D14),
                topLeft = Offset(playerScreenX - cubeSize * 0.24f, playerY - cubeSize * 0.24f),
                size = Size(cubeSize * 0.48f, cubeSize * 0.48f),
                cornerRadius = CornerRadius(2f, 2f),
            )
            drawRoundRect(
                color = ElectricCyan,
                topLeft = Offset(playerScreenX - cubeSize * 0.5f, playerY - cubeSize * 0.5f),
                size = Size(cubeSize, cubeSize),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 2.4f),
            )
        }

        // Solid GD Ground floor
        drawRect(
            color = groundColor,
            topLeft = Offset(0f, groundScreenY),
            size = Size(w, h - groundScreenY),
        )
        drawLine(
            color = lineColor,
            start = Offset(0f, groundScreenY),
            end = Offset(w, groundScreenY),
            strokeWidth = 3.5f,
        )
    }
}
