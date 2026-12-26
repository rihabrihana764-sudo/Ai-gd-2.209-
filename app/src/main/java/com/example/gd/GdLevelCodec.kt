package com.example.gd

import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.roundToInt

/**
 * Authentic Geometry Dash 2.207 (.gmd) plist XML encoder & decoder.
 * Encodes level data (k4) with GZIP + URL-safe Base64 (H4sI...),
 * encodes description (k3) with URL-safe Base64, and writes binary version k50=42.
 */
object GdLevelCodec {

    fun encodeToGmdXml(level: GdLevel): String {
        val innerLevelString = buildInnerLevelString(level)
        val encodedLevelData = gzipAndBase64Url(innerLevelString)
        val encodedDescription = base64UrlEncode(level.description.toByteArray(StandardCharsets.UTF_8))

        val escapedName = escapeXml(level.name.ifBlank { "DashForge Level" }.take(20))
        val escapedCreator = escapeXml(level.creator.ifBlank { "DashForge AI" })

        val sb = StringBuilder(encodedLevelData.length + 1024)
        sb.append("<?xml version=\"1.0\"?>\n")
        sb.append("<plist version=\"1.0\" gjver=\"2.0\">\n")
        sb.append("<dict>\n")
        appendInt(sb, "kCEK", 4)
        appendString(sb, "k2", escapedName)
        appendString(sb, "k3", encodedDescription)
        appendString(sb, "k4", encodedLevelData)
        appendString(sb, "k5", escapedCreator)
        if (level.customSongId > 0) {
            appendInt(sb, "k45", level.customSongId)
        } else {
            appendInt(sb, "k8", level.songIndex)
        }
        appendInt(sb, "k9", level.difficulty.ratingCode)
        appendInt(sb, "k10", level.difficulty.stars)
        appendTrue(sb, "k13")
        appendInt(sb, "k16", 1)
        appendInt(sb, "k21", 2)
        appendInt(sb, "k23", if (level.isPlatformer) 5 else level.lengthCode.coerceIn(0, 4))
        if (level.coinCount > 0) {
            appendInt(sb, "k64", level.coinCount.coerceAtMost(3))
        }
        appendInt(sb, "k50", GD_22_BINARY_VERSION)
        appendInt(sb, "k48", level.objects.size)
        appendReal(sb, "kI1", 0.0)
        appendReal(sb, "kI2", 120.0)
        appendReal(sb, "kI3", 0.6)
        sb.append("</dict>\n")
        sb.append("</plist>\n")
        return sb.toString()
    }

    fun buildInnerLevelString(level: GdLevel): String {
        val sb = StringBuilder(level.objects.size * 32 + 512)
        if (level.headerExtra.isNotEmpty() && level.headerExtra.containsKey("kS38")) {
            // Preserve imported level's exact header when completing existing levels
            val headerMap = level.headerExtra.toMutableMap()
            headerMap["kA2"] = level.startMode.headerId.toString()
            headerMap["kA4"] = level.startSpeed.headerId.toString()
            headerMap["kA22"] = if (level.isPlatformer) "1" else "0"
            sb.append(headerMap.entries.joinToString(",") { "${it.key},${it.value}" })
        } else {
            val t = level.theme
            val colors = buildColorTable(t)
            sb.append("kS38,").append(colors)
            sb.append(",kA13,0,kA15,0,kA16,0,kA14,,kA6,").append(t.bgId)
            sb.append(",kA7,").append(t.groundId)
            sb.append(",kA17,1,kA18,0,kS39,0")
            sb.append(",kA2,").append(level.startMode.headerId)
            sb.append(",kA3,0")
            sb.append(",kA8,0")
            sb.append(",kA4,").append(level.startSpeed.headerId)
            sb.append(",kA9,0,kA10,0,kA22,").append(if (level.isPlatformer) 1 else 0)
            sb.append(",kA23,0,kA24,0,kA27,1,kA40,1,kA41,1,kA42,1,kA43,0,kA44,0,kA45,1")
            sb.append(",kA36,0,kA37,1,kA38,1,kA39,1,kA25,0,kA11,0")
        }

        sb.append(';')
        for (obj in level.objects) {
            if (!obj.rawProps.isNullOrBlank()) {
                sb.append(obj.rawProps).append(';')
            } else {
                sb.append("1,").append(obj.id)
                    .append(",2,").append(formatCoord(obj.x))
                    .append(",3,").append(formatCoord(obj.y))
                if (obj.flipX) sb.append(",4,1")
                if (obj.flipY) sb.append(",5,1")
                if (obj.rotation != 0f) sb.append(",6,").append(formatCoord(obj.rotation))
                if (obj.colorChannel > 0) sb.append(",21,").append(obj.colorChannel)
                if (obj.zLayer != 1) sb.append(",24,").append(obj.zLayer)
                if (obj.zOrder != 0) sb.append(",25,").append(obj.zOrder)
                if (obj.scale != 1f) sb.append(",32,").append(formatCoord(obj.scale))
                sb.append(';')
            }
        }
        return sb.toString()
    }

    private fun buildColorTable(theme: GdThemePreset): String {
        val entries = listOf(
            colorChannel(1000, theme.bg),
            colorChannel(1001, theme.ground),
            colorChannel(1002, theme.line),
            colorChannel(1003, theme.bg),
            colorChannel(1004, GdRgb(255, 255, 255)),
            colorChannel(1005, theme.accent),
            colorChannel(1006, theme.hazard),
            colorChannel(1007, theme.obj),
            colorChannel(1009, theme.obj),
            colorChannel(1010, GdRgb(0, 0, 0)),
            colorChannel(1011, GdRgb(255, 255, 255)),
            colorChannel(1013, theme.bg),
            colorChannel(1014, theme.accent),
            colorChannel(1, theme.obj),
            colorChannel(2, theme.accent, blending = true),
            colorChannel(3, theme.hazard),
            colorChannel(4, theme.line, blending = true),
        )
        return entries.joinToString("|", postfix = "|")
    }

    private fun colorChannel(id: Int, rgb: GdRgb, blending: Boolean = false): String {
        val blendFlag = if (blending) 1 else 0
        return "1_${rgb.r}_2_${rgb.g}_3_${rgb.b}_11_255_12_255_13_255_4_-1_6_${id}_7_1_15_1_18_0_8_${blendFlag}"
    }

    fun decodeFromInput(rawInput: String): Result<ImportedLevelInfo> = runCatching {
        val trimmed = rawInput.trim()
        require(trimmed.isNotEmpty()) { "الملف أو النص فارغ." }

        val isPlist = "<dict>" in trimmed || "<plist" in trimmed
        val name: String
        val creator: String
        val description: String
        val songIndex: Int
        val customSongId: Int
        val binaryVersion: Int
        val rawK4: String

        if (isPlist) {
            name = extractPlistString(trimmed, "k2") ?: "Imported Level"
            creator = extractPlistString(trimmed, "k5") ?: "Player"
            val encDesc = extractPlistString(trimmed, "k3").orEmpty()
            description = if (encDesc.isNotBlank()) {
                runCatching {
                    String(base64UrlDecode(encDesc), StandardCharsets.UTF_8)
                }.getOrDefault(encDesc)
            } else ""
            songIndex = extractPlistInt(trimmed, "k8") ?: 0
            customSongId = extractPlistInt(trimmed, "k45") ?: 0
            binaryVersion = extractPlistInt(trimmed, "k50") ?: GD_22_BINARY_VERSION
            rawK4 = extractPlistString(trimmed, "k4")
                ?: error("لم يتم العثور على بيانات المرحلة (k4) داخل ملف .gmd")
        } else {
            name = "Imported Level"
            creator = "Player"
            description = ""
            songIndex = 0
            customSongId = 0
            binaryVersion = GD_22_BINARY_VERSION
            rawK4 = trimmed
        }

        val innerString = decodeLevelString(rawK4)
        require(innerString.isNotBlank()) { "تعذّر فك ضغط بيانات المرحلة." }

        val parts = innerString.split(';')
        val headerSegment = parts.firstOrNull().orEmpty()
        val headerMap = parseKvPairs(headerSegment)

        val startMode = GdGameMode.fromHeaderId(headerMap["kA2"]?.toIntOrNull() ?: 0)
        val startSpeed = GdSpeed.fromHeaderId(headerMap["kA4"]?.toIntOrNull() ?: 0)
        val isPlatformer = headerMap["kA22"] == "1"

        val objects = mutableListOf<GdObject>()
        var currentMode = startMode
        var currentSpeed = startSpeed
        var maxX = 0f

        for (i in 1 until parts.size) {
            val seg = parts[i].trim()
            if (seg.isEmpty()) continue
            val map = parseKvPairs(seg)
            val id = map["1"]?.toIntOrNull() ?: continue
            val x = map["2"]?.toFloatOrNull() ?: 0f
            val y = map["3"]?.toFloatOrNull() ?: 0f
            val flipX = map["4"] == "1"
            val flipY = map["5"] == "1"
            val rotation = map["6"]?.toFloatOrNull() ?: 0f
            val colorChannel = map["21"]?.toIntOrNull() ?: 0
            val zLayer = map["24"]?.toIntOrNull() ?: 1
            val zOrder = map["25"]?.toIntOrNull() ?: 0
            val scale = map["32"]?.toFloatOrNull() ?: 1f

            objects.add(
                GdObject(
                    id = id,
                    x = x,
                    y = y,
                    flipX = flipX,
                    flipY = flipY,
                    rotation = rotation,
                    colorChannel = colorChannel,
                    zLayer = zLayer,
                    zOrder = zOrder,
                    scale = scale,
                    rawProps = seg,
                )
            )
            if (x > maxX) maxX = x
            GdGameMode.fromPortalId(id)?.let { currentMode = it }
            GdSpeed.fromPortalId(id)?.let { currentSpeed = it }
        }

        // Track last active mode/speed ordered by X position
        val sortedPortals = objects.sortedBy { it.x }
        currentMode = startMode
        currentSpeed = startSpeed
        sortedPortals.forEach { obj ->
            GdGameMode.fromPortalId(obj.id)?.let { currentMode = it }
            GdSpeed.fromPortalId(obj.id)?.let { currentSpeed = it }
        }

        val sections = listOf(
            GdSectionSummary(
                title = "الجزء الأصلي",
                mode = startMode,
                speed = startSpeed,
                startX = 0f,
                endX = maxX.coerceAtLeast(300f),
                pattern = "Imported (${objects.size} obj)",
                intensity = 3,
                accentColor = GdRgb(0, 229, 255),
                isAiGenerated = false,
            )
        )

        val level = GdLevel(
            name = unescapeXml(name),
            description = description,
            creator = unescapeXml(creator),
            songIndex = songIndex,
            customSongId = customSongId,
            startMode = startMode,
            startSpeed = startSpeed,
            isPlatformer = isPlatformer,
            headerExtra = headerMap,
            objects = objects,
            sections = sections,
            originalMaxX = maxX,
            sourceBinaryVersion = binaryVersion,
        )

        ImportedLevelInfo(
            name = level.name,
            creator = level.creator,
            objectCount = objects.size,
            maxX = maxX,
            lastMode = currentMode,
            lastSpeed = currentSpeed,
            songIndex = songIndex,
            binaryVersion = binaryVersion,
            level = level,
        )
    }

    private fun decodeLevelString(rawK4: String): String {
        val cleaned = rawK4.trim().replace("\n", "").replace("\r", "").replace(" ", "")
        if (cleaned.startsWith("kS") || cleaned.startsWith("kA") || (cleaned.contains(';') && cleaned.contains(",1,"))) {
            return cleaned
        }
        val bytes = base64UrlDecode(cleaned)
        return if (bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()) {
            GZIPInputStream(ByteArrayInputStream(bytes)).use { gis ->
                String(gis.readBytes(), StandardCharsets.UTF_8)
            }
        } else {
            String(bytes, StandardCharsets.UTF_8)
        }
    }

    private fun gzipAndBase64Url(input: String): String {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { gzip ->
            gzip.write(input.toByteArray(StandardCharsets.UTF_8))
        }
        return base64UrlEncode(bos.toByteArray())
    }

    private fun base64UrlEncode(bytes: ByteArray): String {
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP)
    }

    private fun base64UrlDecode(raw: String): ByteArray {
        val normalized = raw
            .replace('-', '+')
            .replace('_', '/')
            .let { s ->
                val rem = s.length % 4
                if (rem == 0) s else s + "=".repeat(4 - rem)
            }
        return Base64.decode(normalized, Base64.DEFAULT)
    }

    private fun parseKvPairs(segment: String): LinkedHashMap<String, String> {
        val map = LinkedHashMap<String, String>()
        if (segment.isBlank()) return map
        val tokens = segment.split(',')
        var i = 0
        while (i + 1 < tokens.size) {
            map[tokens[i]] = tokens[i + 1]
            i += 2
        }
        return map
    }

    private fun extractPlistString(xml: String, key: String): String? {
        val regex = Regex("<k>${Regex.escape(key)}</k>\\s*<s>(.*?)</s>", RegexOption.DOT_MATCHES_ALL)
        return regex.find(xml)?.groupValues?.getOrNull(1)
    }

    private fun extractPlistInt(xml: String, key: String): Int? {
        val regex = Regex("<k>${Regex.escape(key)}</k>\\s*<i>(-?\\d+)</i>")
        return regex.find(xml)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun appendString(sb: StringBuilder, key: String, value: String) {
        sb.append("<k>").append(key).append("</k><s>").append(value).append("</s>\n")
    }

    private fun appendInt(sb: StringBuilder, key: String, value: Int) {
        sb.append("<k>").append(key).append("</k><i>").append(value).append("</i>\n")
    }

    private fun appendReal(sb: StringBuilder, key: String, value: Double) {
        sb.append("<k>").append(key).append("</k><r>").append(value).append("</r>\n")
    }

    private fun appendTrue(sb: StringBuilder, key: String) {
        sb.append("<k>").append(key).append("</k><t/>\n")
    }

    private fun formatCoord(v: Float): String {
        val rounded = (v * 10f).roundToInt() / 10f
        return if (rounded == rounded.toInt().toFloat()) rounded.toInt().toString() else rounded.toString()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun unescapeXml(s: String): String = s
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
}
