package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.LibraryScreen
import com.example.ui.PreviewExportScreen
import com.example.ui.StudioScreen
import com.example.ui.StudioViewModel
import com.example.ui.theme.DashForgeTheme
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianContainer
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Edge-to-edge layout
        enableEdgeToEdge()

        setContent {
            DashForgeTheme {
                DashForgeApp()
            }
        }
    }
}

@Composable
private fun DashForgeApp(
    viewModel: StudioViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedLevels by viewModel.savedLevels.collectAsStateWithLifecycle()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        val useRail = maxWidth >= 600.dp
        val activeLevel = state.activeLevel

        val contentBlock: @Composable (Modifier) -> Unit = { mod ->
            AnimatedContent(
                targetState = Pair(activeLevel != null, state.activeTab),
                label = "main_nav_transition",
                modifier = mod,
            ) { (showingPreview, tab) ->
                if (showingPreview && activeLevel != null) {
                    PreviewExportScreen(
                        level = activeLevel,
                        state = state,
                        viewModel = viewModel,
                    )
                } else {
                    when (tab) {
                        AppTab.STUDIO -> StudioScreen(
                            state = state,
                            viewModel = viewModel,
                        )
                        AppTab.LIBRARY -> LibraryScreen(
                            levels = savedLevels,
                            onOpenLevel = viewModel::openSavedEntity,
                            onDownloadLevel = viewModel::downloadSavedEntity,
                            onDeleteLevel = viewModel::deleteSavedEntity,
                            onCreateFirst = { viewModel.selectTab(AppTab.STUDIO) },
                            exportMessage = state.exportMessage,
                        )
                    }
                }
            }
        }

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    contentColor = TextPrimary,
                ) {
                    NavigationRailItem(
                        selected = state.activeTab == AppTab.STUDIO && activeLevel == null,
                        onClick = { viewModel.selectTab(AppTab.STUDIO) },
                        icon = {
                            Icon(
                                imageVector = if (state.activeTab == AppTab.STUDIO) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                contentDescription = stringResource(R.string.nav_studio),
                            )
                        },
                        label = { Text(stringResource(R.string.nav_studio)) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = ObsidianBg,
                            selectedTextColor = ElectricCyan,
                            indicatorColor = ElectricCyan,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                        ),
                        modifier = Modifier.testTag("nav_studio"),
                    )
                    NavigationRailItem(
                        selected = state.activeTab == AppTab.LIBRARY && activeLevel == null,
                        onClick = { viewModel.selectTab(AppTab.LIBRARY) },
                        icon = {
                            Icon(
                                imageVector = if (state.activeTab == AppTab.LIBRARY) Icons.Rounded.Folder else Icons.Outlined.Folder,
                                contentDescription = stringResource(R.string.nav_library),
                            )
                        },
                        label = { Text(stringResource(R.string.nav_library)) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = ObsidianBg,
                            selectedTextColor = ElectricCyan,
                            indicatorColor = ElectricCyan,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                        ),
                        modifier = Modifier.testTag("nav_library"),
                    )
                }
                contentBlock(Modifier.weight(1f).fillMaxSize())
            }
        } else {
            Scaffold(
                containerColor = ObsidianBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (activeLevel == null) {
                        NavigationBar(
                            containerColor = ObsidianContainer,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            NavigationBarItem(
                                selected = state.activeTab == AppTab.STUDIO,
                                onClick = { viewModel.selectTab(AppTab.STUDIO) },
                                icon = {
                                    Icon(
                                        imageVector = if (state.activeTab == AppTab.STUDIO) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                        contentDescription = stringResource(R.string.nav_studio),
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_studio)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBg,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                                modifier = Modifier.testTag("nav_studio"),
                            )
                            NavigationBarItem(
                                selected = state.activeTab == AppTab.LIBRARY,
                                onClick = { viewModel.selectTab(AppTab.LIBRARY) },
                                icon = {
                                    Icon(
                                        imageVector = if (state.activeTab == AppTab.LIBRARY) Icons.Rounded.Folder else Icons.Outlined.Folder,
                                        contentDescription = stringResource(R.string.nav_library),
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_library)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBg,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                                modifier = Modifier.testTag("nav_library"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                contentBlock(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }
    }
}
