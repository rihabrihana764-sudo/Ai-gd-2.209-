package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.gd.GD_22_BINARY_VERSION
import com.example.gd.GdFileExporter
import com.example.gd.GdLevel
import com.example.gd.GdOfficialSong
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonLime
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianContainer
import com.example.ui.theme.ObsidianContainerHigh
import com.example.ui.theme.PlasmaPink
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun PreviewExportScreen(
    level: GdLevel,
    state: StudioUiState,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier,
) {
    BackHandler { viewModel.dismissPreview() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var scrollX by remember(level.maxX) {
        mutableFloatStateOf(level.originalMaxX?.minus(180f)?.coerceAtLeast(0f) ?: 0f)
    }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var isPlaying by remember { mutableStateOf(false) }
    var guideExpanded by remember { mutableStateOf(true) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showXmlDialog by remember { mutableStateOf(false) }

    val safeFileName = remember(level.name) { GdFileExporter.buildSafeFileName(level.name) }
    val saveAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) viewModel.exportActiveLevelToUri(uri)
    }

    // Smooth 60fps auto-scroll simulation when playing blueprint preview
    LaunchedEffect(isPlaying, level.maxX) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        val maxScroll = (level.maxX + 180f).coerceAtLeast(600f)
        while (isPlaying) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    scrollX = (scrollX + dt * level.startSpeed.unitsPerSec * 0.72f)
                        .let { if (it >= maxScroll) 0f else it }
                }
                lastNanos = now
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top bar with Back, Level Name, Edit & XML Inspector
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = viewModel::dismissPreview,
                    modifier = Modifier.testTag("preview_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = level.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = SpaceGroteskFontFamily,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${GdOfficialSong.fromIndex(level.songIndex).title} • k50=$GD_22_BINARY_VERSION (GD 2.2)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                    )
                }
                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.testTag("edit_metadata_button"),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل الاسم والوصف", tint = TextPrimary)
                }
                IconButton(
                    onClick = { showXmlDialog = true },
                    modifier = Modifier.testTag("inspect_xml_button"),
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = "فحص ملف GMD", tint = ElectricCyan)
                }
            }

            // Interactive Geometry Dash 2.2 Blueprint Preview
            Surface(
                color = ObsidianBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
                    ) {
                        GdBlueprintCanvas(
                            level = level,
                            scrollX = scrollX,
                            zoom = zoom,
                            isPlaying = isPlaying,
                            onDragScroll = { dx ->
                                isPlaying = false
                                scrollX = (scrollX + dx).coerceIn(0f, (level.maxX + 180f).coerceAtLeast(300f))
                            },
                        )

                        // Floating legend badge
                        if (level.originalMaxX != null) {
                            Surface(
                                color = NeonLime.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(1.dp, NeonLime),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp),
                            ) {
                                Text(
                                    text = "الخط الأخضر = بداية إكمال AI",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonLime,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    // Playback & Zoom controls bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ObsidianContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier.testTag("play_pause_preview_button"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    if (isPlaying) R.string.cd_pause_preview else R.string.cd_play_preview
                                ),
                                tint = NeonLime,
                            )
                        }
                        Slider(
                            value = scrollX.coerceIn(0f, level.maxX.coerceAtLeast(100f)),
                            onValueChange = {
                                isPlaying = false
                                scrollX = it
                            },
                            valueRange = 0f..level.maxX.coerceAtLeast(100f),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricCyan,
                                activeTrackColor = ElectricCyan,
                                inactiveTrackColor = ObsidianBorder,
                            ),
                        )
                        IconButton(
                            onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.55f) },
                        ) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = stringResource(R.string.cd_zoom_out), tint = TextSecondary)
                        }
                        IconButton(
                            onClick = { zoom = (zoom + 0.15f).coerceAtMost(1.8f) },
                        ) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = stringResource(R.string.cd_zoom_in), tint = TextSecondary)
                        }
                    }
                }
            }

            // Telemetry Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatChip("الكائنات", "${level.objects.size}", ElectricCyan, Modifier.weight(1f))
                StatChip("المدة", "${level.estimatedSeconds}ث", NeonLime, Modifier.weight(1f))
                StatChip("العملات", "${level.coinCount}/3", SolarGold, Modifier.weight(1f))
                StatChip("الحجم", "${(state.previewGmdSizeBytes / 1024f).let { String.format("%.1f", it) }} KB", PlasmaPink, Modifier.weight(1f))
            }

            // PRIMARY HERO DOWNLOAD BUTTON (User's core request!)
            Surface(
                color = ObsidianContainer,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, NeonLime.copy(alpha = 0.65f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = viewModel::downloadActiveLevel,
                        enabled = !state.isExporting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .testTag("download_gmd_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonLime,
                            contentColor = ObsidianBg,
                        ),
                    ) {
                        if (state.isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = ObsidianBg,
                            )
                        } else {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.btn_download_gmd),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { saveAsLauncher.launch(safeFileName) },
                            border = BorderStroke(1.dp, ElectricCyan),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("save_as_button"),
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_save_as), color = ElectricCyan)
                        }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    viewModel.buildShareIntent(level).onSuccess { intent ->
                                        context.startActivity(Intent.createChooser(intent, "مشاركة ملف .gmd"))
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, ObsidianBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("share_gmd_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_share), color = TextPrimary)
                        }
                    }

                    // Success / Error Feedback Banner
                    AnimatedVisibility(visible = state.exportMessage != null) {
                        Surface(
                            color = NeonLime.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeonLime.copy(alpha = 0.6f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NeonLime)
                                Text(
                                    text = state.exportMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                )
                            }
                        }
                    }

                    state.exportError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = PlasmaPink,
                        )
                    }
                }
            }

            // Extend level further with AI
            val isGenerating = state.generationState is GenerationUiState.Generating
            OutlinedButton(
                onClick = { viewModel.generateOrCompleteLevel(overrideBaseLevel = level) },
                enabled = !isGenerating,
                border = BorderStroke(1.dp, ElectricCyan),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("extend_level_button"),
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ElectricCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = (state.generationState as GenerationUiState.Generating).statusMessage,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_extend),
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan,
                    )
                }
            }

            // How to play in Geometry Dash 2.2 Guide Card
            Surface(
                color = ObsidianContainer,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { guideExpanded = !guideExpanded }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                            Text(
                                text = "طريقة تشغيل الملف في Geometry Dash 2.2",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                        }
                        Icon(
                            imageVector = if (guideExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = TextSecondary,
                        )
                    }
                    AnimatedVisibility(visible = guideExpanded) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            GuideStep("1", "اضغط زر التحميل بالأعلى لحفظ الملف بصيغة .gmd داخل Downloads/DashForgeAI.")
                            GuideStep("2", "افتح Geometry Dash 2.2 (مع Geode وإضافة GDShare أو BetterEdit على الهاتف أو الكمبيوتر).")
                            GuideStep("3", "ادخل إلى Create ثم اضغط Import واختر الملف المحمّل — سيفتح مباشرة جاهزاً للعب والتعديل!")
                            Text(
                                text = "تم التصدير بتوافق كامل: XML Plist + GZIP + Base64 URL-Safe + k50=42",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonLime.copy(alpha = 0.85f),
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            // Section Timeline Breakdown
            if (level.sections.isNotEmpty()) {
                Text(
                    text = "خريطة مقاطع المرحلة (${level.sections.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    level.sections.forEachIndexed { idx, sec ->
                        Surface(
                            color = ObsidianContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (sec.isAiGenerated) sec.mode.accentColor.copy(alpha = 0.35f) else ObsidianBorder,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        isPlaying = false
                                        scrollX = sec.startX.coerceAtLeast(0f)
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(sec.mode.accentColor.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = sec.mode.accentColor,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sec.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "${sec.mode.labelAr} • ${sec.speed.label} • ${sec.pattern}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(sec.intensity.coerceIn(1, 5)) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = sec.mode.accentColor,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(level.name) }
        var creatorInput by remember { mutableStateOf(level.creator) }
        var descInput by remember { mutableStateOf(level.description) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = ObsidianContainerHigh,
            title = { Text("تعديل بيانات ملف .gmd", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(20) },
                        label = { Text("اسم المرحلة") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = creatorInput,
                        onValueChange = { creatorInput = it.take(20) },
                        label = { Text("اسم المصمم") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = descInput,
                        onValueChange = { descInput = it.take(120) },
                        label = { Text("الوصف") },
                        maxLines = 3,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateActiveLevelMetadata(nameInput, creatorInput, descInput)
                        showEditDialog = false
                    }
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("إلغاء", color = TextSecondary) }
            },
        )
    }

    if (showXmlDialog) {
        AlertDialog(
            onDismissRequest = { showXmlDialog = false },
            containerColor = ObsidianContainerHigh,
            title = { Text("معاينة كود Geometry Dash (.gmd)", color = ElectricCyan) },
            text = {
                Surface(
                    color = ObsidianBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                ) {
                    Text(
                        text = state.previewGmdXmlSnippet + if (state.previewGmdSizeBytes > 1800) "\n... (تم اختصار المعاينة)" else "",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonLime,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showXmlDialog = false }) { Text("إغلاق", color = ElectricCyan) }
            },
        )
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ObsidianContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun GuideStep(number: String, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            color = ElectricCyan.copy(alpha = 0.2f),
            shape = CircleShape,
            modifier = Modifier.size(22.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = SpaceGroteskFontFamily,
                    color = ElectricCyan,
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
    }
}
