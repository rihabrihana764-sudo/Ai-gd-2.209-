package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.gd.GdDifficulty
import com.example.gd.GdGameMode
import com.example.gd.GdLength
import com.example.gd.GdOfficialSong
import com.example.gd.GdSpeed
import com.example.gd.GdThemePreset
import com.example.ui.theme.ElectricCyan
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

private data class QuickInspiration(
    val label: String,
    val prompt: String,
    val theme: GdThemePreset,
    val difficulty: GdDifficulty,
)

private val QUICK_INSPIRATIONS = listOf(
    QuickInspiration("نيون سايبر", "مرحلة نيون مستقبلية متناغمة بين المكعب والسفينة مع دروب ويف سريع", GdThemePreset.NEON_CYBER, GdDifficulty.HARD),
    QuickInspiration("ديمون ناري", "مرحلة ديمون حماسية بإضاءة حمراء وقفزات أوراب وتحديات سبايدر وسوينج 2.2", GdThemePreset.CRIMSON_DEMON, GdDifficulty.DEMON),
    QuickInspiration("لايم خفيفة", "مرحلة ممتعة وسلسة للمبتدئين بنبض موسيقي ومنصات قفز مضيئة", GdThemePreset.SOLAR_LIME, GdDifficulty.NORMAL),
    QuickInspiration("نبض قطبي", "مرحلة هادئة ومبهرة بألوان جليدية وأنفاق طيران ناعمة", GdThemePreset.ARCTIC_PULSE, GdDifficulty.HARDER),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    state: StudioUiState,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier,
) {
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importFromUri(uri)
    }

    var songMenuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Atmospheric Hero Banner
            HeroBanner()

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Dual-mode segmented switch (Create vs Complete)
                StudioModeSelector(
                    selected = state.studioMode,
                    onSelect = viewModel::setStudioMode,
                )

                // Complete Existing Level Import Card
                AnimatedVisibility(visible = state.studioMode == StudioMode.COMPLETE) {
                    ImportLevelSection(
                        state = state,
                        onPickFile = {
                            filePicker.launch(arrayOf("*/*"))
                        },
                        onTogglePaste = { viewModel.togglePasteRaw(!state.pasteRawVisible) },
                        onPasteChange = viewModel::updatePasteRawText,
                        onConfirmPaste = viewModel::importFromRawText,
                        onClear = viewModel::clearImportedLevel,
                    )
                }

                // Creative Prompt & Inspiration Chips
                Surface(
                    color = ObsidianContainer,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = if (state.studioMode == StudioMode.COMPLETE) {
                                    "كيف تريد أن يكمل الذكاء الاصطناعي المرحلة؟"
                                } else {
                                    "صِف المرحلة التي تحلم بها"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                        }

                        OutlinedTextField(
                            value = state.prompt,
                            onValueChange = viewModel::updatePrompt,
                            placeholder = {
                                Text(
                                    text = if (state.studioMode == StudioMode.COMPLETE) {
                                        "مثال: أكملها بدروب ويف سريع ثم خاتمة ناعمة مع عملة سرية..."
                                    } else {
                                        "مثال: مرحلة نيون سريعة تبدأ بمكعب ثم سفينة وويف 2.2 مع دروب قوي..."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary.copy(alpha = 0.7f),
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prompt_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = ObsidianBorder,
                                focusedContainerColor = ObsidianBg,
                                unfocusedContainerColor = ObsidianBg,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                            ),
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QUICK_INSPIRATIONS.forEach { idea ->
                                Surface(
                                    color = ObsidianContainerHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, idea.theme.accent.toComposeColor().copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            viewModel.applyQuickPrompt(idea.prompt, idea.theme, idea.difficulty)
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(idea.theme.accent.toComposeColor())
                                        )
                                        Text(
                                            text = idea.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.levelName,
                            onValueChange = viewModel::updateLevelName,
                            label = { Text("اسم المرحلة (اختياري - إنجليزي يظهر داخل GD)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("level_name_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = ObsidianBorder,
                                focusedContainerColor = ObsidianBg,
                                unfocusedContainerColor = ObsidianBg,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = ElectricCyan,
                                unfocusedLabelColor = TextSecondary,
                            ),
                        )
                    }
                }

                // Difficulty & Length Card
                Surface(
                    color = ObsidianContainer,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SectionTitle("الصعوبة والطول")

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GdDifficulty.entries.forEach { diff ->
                                val selected = state.difficulty == diff
                                Surface(
                                    color = if (selected) diff.accentColor.copy(alpha = 0.2f) else ObsidianBg,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) diff.accentColor else ObsidianBorder,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { viewModel.selectDifficulty(diff) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = diff.accentColor,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "${diff.labelAr} (${diff.stars})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) diff.accentColor else TextPrimary,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GdLength.entries.forEach { len ->
                                val selected = state.length == len
                                Surface(
                                    color = if (selected) ElectricCyan.copy(alpha = 0.18f) else ObsidianBg,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) ElectricCyan else ObsidianBorder,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clickable { viewModel.selectLength(len) },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = len.labelAr,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) ElectricCyan else TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Gamemodes & Speed Card
                Surface(
                    color = ObsidianContainer,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SectionTitle("الأوضاع المسموحة (GD 2.2)")

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GdGameMode.entries.forEach { mode ->
                                val active = mode in state.allowedModes
                                Surface(
                                    color = if (active) mode.accentColor.copy(alpha = 0.18f) else ObsidianBg,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        if (active) 1.5.dp else 1.dp,
                                        if (active) mode.accentColor else ObsidianBorder,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { viewModel.toggleAllowedMode(mode) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = mode.accentColor,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Text(
                                            text = mode.labelAr,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (active) mode.accentColor else TextSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        SectionTitle("السرعة")

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            GdSpeed.entries.forEach { spd ->
                                val selected = state.startSpeed == spd
                                Surface(
                                    color = if (selected) NeonLime.copy(alpha = 0.18f) else ObsidianBg,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) NeonLime else ObsidianBorder,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clickable { viewModel.selectSpeed(spd) },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = spd.label,
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) NeonLime else TextPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Visual Theme, Song & Options Card
                Surface(
                    color = ObsidianContainer,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SectionTitle("الثيم اللوني للمرحلة")

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GdThemePreset.entries.forEach { preset ->
                                val selected = state.theme == preset
                                Surface(
                                    color = ObsidianBg,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) preset.accent.toComposeColor() else ObsidianBorder,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { viewModel.selectTheme(preset) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(
                                                            preset.accent.toComposeColor(),
                                                            preset.hazard.toComposeColor(),
                                                        )
                                                    )
                                                )
                                                .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                        )
                                        Text(
                                            text = preset.labelAr,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                        )
                                    }
                                }
                            }
                        }

                        // Official GD 2.2 Song picker
                        Box {
                            Surface(
                                color = ObsidianBg,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable { songMenuExpanded = true }
                                    .testTag("song_picker"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = SolarGold,
                                        )
                                        Column {
                                            Text(
                                                text = "الأغنية الرسمية في Geometry Dash",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                            )
                                            Text(
                                                text = "${state.song.title} • ${state.song.bpm} BPM",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = SpaceGroteskFontFamily,
                                                color = TextPrimary,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "تغيير",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ElectricCyan,
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = songMenuExpanded,
                                onDismissRequest = { songMenuExpanded = false },
                                containerColor = ObsidianContainerHigh,
                            ) {
                                GdOfficialSong.entries.reversed().forEach { s ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${s.title} (${s.bpm} BPM)",
                                                fontFamily = SpaceGroteskFontFamily,
                                                color = if (s == state.song) ElectricCyan else TextPrimary,
                                            )
                                        },
                                        onClick = {
                                            viewModel.selectSong(s)
                                            songMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        // Compact toggles
                        OptionToggleRow(
                            title = "إضافة 3 عملات سرية (User Coins)",
                            checked = state.includeCoins,
                            onCheckedChange = viewModel::setIncludeCoins,
                        )
                        OptionToggleRow(
                            title = "تزيين وإضاءة وتريقرز ألوان تلقائية",
                            checked = state.includeDeco,
                            onCheckedChange = viewModel::setIncludeDeco,
                        )
                        OptionToggleRow(
                            title = "تفعيل علم Platformer (GD 2.2)",
                            checked = state.isPlatformer,
                            onCheckedChange = viewModel::setPlatformer,
                        )
                    }
                }

                // Error Banner (transparent real errors!)
                val genState = state.generationState
                if (genState is GenerationUiState.Error) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = genState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = viewModel::clearError) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = TextSecondary,
                                )
                            }
                        }
                    }
                }

                // Primary Generate / Complete CTA
                val isGenerating = genState is GenerationUiState.Generating
                Button(
                    onClick = { viewModel.generateOrCompleteLevel() },
                    enabled = !isGenerating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("generate_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.studioMode == StudioMode.COMPLETE) NeonLime else ElectricCyan,
                        contentColor = ObsidianBg,
                        disabledContainerColor = ObsidianContainerHigh,
                        disabledContentColor = TextSecondary,
                    ),
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = ElectricCyan,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = (genState as GenerationUiState.Generating).statusMessage,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Icon(
                            imageVector = if (state.studioMode == StudioMode.COMPLETE) {
                                Icons.Rounded.Extension
                            } else {
                                Icons.Rounded.AutoAwesome
                            },
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(
                                if (state.studioMode == StudioMode.COMPLETE) {
                                    R.string.btn_complete
                                } else {
                                    R.string.btn_generate
                                }
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBanner() {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_studio)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
    ) {
        AsyncImage(
            model = R.drawable.img_hero_studio,
            contentDescription = stringResource(R.string.cd_hero_banner),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.25f),
                            ObsidianBg.copy(alpha = 0.55f),
                            ObsidianBg,
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                color = ElectricCyan.copy(alpha = 0.18f),
                shape = RoundedCornerShape(99.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
            ) {
                Text(
                    text = stringResource(R.string.hero_badge),
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = SpaceGroteskFontFamily,
                    color = ElectricCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                fontFamily = SpaceGroteskFontFamily,
                color = TextPrimary,
            )
            Text(
                text = stringResource(R.string.hero_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun StudioModeSelector(
    selected: StudioMode,
    onSelect: (StudioMode) -> Unit,
) {
    Surface(
        color = ObsidianContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ModeTabButton(
                label = stringResource(R.string.mode_create),
                selected = selected == StudioMode.CREATE,
                accent = ElectricCyan,
                onClick = { onSelect(StudioMode.CREATE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mode_create_tab"),
            )
            ModeTabButton(
                label = stringResource(R.string.mode_complete),
                selected = selected == StudioMode.COMPLETE,
                accent = NeonLime,
                onClick = { onSelect(StudioMode.COMPLETE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mode_complete_tab"),
            )
        }
    }
}

@Composable
private fun ModeTabButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        border = if (selected) BorderStroke(1.5.dp, accent) else null,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) accent else TextSecondary,
            )
        }
    }
}

@Composable
private fun ImportLevelSection(
    state: StudioUiState,
    onPickFile: () -> Unit,
    onTogglePaste: () -> Unit,
    onPasteChange: (String) -> Unit,
    onConfirmPaste: () -> Unit,
    onClear: () -> Unit,
) {
    Surface(
        color = ObsidianContainer,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, NeonLime.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionTitle("ارفع ملف المرحلة لإكمالها (.gmd)")

            val imported = state.importedLevel
            if (imported != null) {
                Surface(
                    color = NeonLime.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonLime.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = imported.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = SpaceGroteskFontFamily,
                                color = NeonLime,
                            )
                            Text(
                                text = "${imported.objectCount} كائن • ينتهي عند X=${imported.maxX.toInt()} • ${imported.lastMode.labelAr} (${imported.lastSpeed.label})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                            )
                        }
                        IconButton(onClick = onClear) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_delete_level),
                                tint = TextSecondary,
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onPickFile,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonLime,
                            contentColor = ObsidianBg,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("upload_gmd_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("رفع .gmd", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onTogglePaste,
                        border = BorderStroke(1.dp, ElectricCyan),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("paste_code_button"),
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("لصق الكود", color = ElectricCyan, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            AnimatedVisibility(visible = state.pasteRawVisible && imported == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.pasteRawText,
                        onValueChange = onPasteChange,
                        placeholder = { Text("الصق محتوى .gmd أو نص H4sI... أو kS38...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedContainerColor = ObsidianBg,
                            unfocusedContainerColor = ObsidianBg,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                    )
                    Button(
                        onClick = onConfirmPaste,
                        enabled = state.pasteRawText.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("تحليل الكود وإعداده للإكمال")
                    }
                }
            }

            state.importError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = PlasmaPink,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = TextSecondary,
    )
}

@Composable
private fun OptionToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = ElectricCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = ObsidianBg,
            ),
        )
    }
}
