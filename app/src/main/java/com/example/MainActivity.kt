package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.calculator.TrebuchetCalculator
import com.example.domain.model.TrebuchetParam
import com.example.domain.model.UnitSystem
import com.example.ui.AppTab
import com.example.ui.TrebuchetViewModel
import com.example.ui.screens.BuildGuideScreen
import com.example.ui.screens.BlueprintScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.theme.TrebuchetLabTheme
import com.example.util.BlueprintSharer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            TrebuchetLabTheme {
                TrebuchetLabApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrebuchetLabApp(
    viewModel: TrebuchetViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val shareBlueprintAction = {
        BlueprintSharer.shareBlueprint(
            context = context,
            spec = uiState.spec,
            simulation = uiState.simulation,
            cutList = uiState.cutList,
            units = uiState.unitSystem
        )
    }

    if (uiState.selectedTab != AppTab.BLUEPRINT) {
        BackHandler {
            viewModel.selectTab(AppTab.BLUEPRINT)
        }
    }

    val navItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    val railItemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "Trebuchet Lab",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "${TrebuchetCalculator.formatLength(uiState.spec.totalArmM, uiState.unitSystem)} • ${uiState.spec.profile.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            // Sync badge button
                            Surface(
                                onClick = { viewModel.setSyncProportions(!uiState.spec.syncProportions) },
                                color = if (uiState.spec.syncProportions) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .testTag("topbar_sync_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (uiState.spec.syncProportions) Icons.Filled.Link else Icons.Filled.LinkOff,
                                        contentDescription = "Toggle proportion sync",
                                        modifier = Modifier.size(14.dp),
                                        tint = if (uiState.spec.syncProportions) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = if (uiState.spec.syncProportions) "Synced" else "Custom",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (uiState.spec.syncProportions) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            // Unit toggle pill
                            Surface(
                                onClick = { viewModel.toggleUnitSystem() },
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .padding(end = 2.dp)
                                    .testTag("unit_toggle_button")
                            ) {
                                Text(
                                    text = if (uiState.unitSystem == UnitSystem.METRIC) "cm / kg" else "in / lb",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }

                            IconButton(
                                onClick = shareBlueprintAction,
                                modifier = Modifier.testTag("topbar_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share blueprint",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    HorizontalDivider(
                        thickness = 1.5.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.5.dp,
                            color = MaterialTheme.colorScheme.outline
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { TabIcon(tab, selected) },
                                    label = { Text(tab.label) },
                                    colors = navItemColors,
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.weight(1f))
                        AppTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tab.label) },
                                colors = railItemColors,
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .drawBehind {
                            val step = 24.dp.toPx()
                            val minor = Color.White.copy(alpha = 0.05f)
                            val major = Color.White.copy(alpha = 0.11f)
                            var ix = 0
                            var x = step
                            while (x < size.width) {
                                ix++
                                drawLine(
                                    color = if (ix % 4 == 0) major else minor,
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = 1f
                                )
                                x += step
                            }
                            var iy = 0
                            var y = step
                            while (y < size.height) {
                                iy++
                                drawLine(
                                    color = if (iy % 4 == 0) major else minor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                                y += step
                            }
                        }
                ) {
                    when (uiState.selectedTab) {
                        AppTab.BLUEPRINT -> BlueprintScreen(
                            uiState = uiState,
                            onSelectPreset = viewModel::applyScalePreset,
                            onScaleArmM = { armM ->
                                viewModel.updateParamFromSi(TrebuchetParam.TOTAL_ARM, armM)
                            },
                            onScaleTargetRangeM = { rangeM ->
                                viewModel.updateParamFromSi(TrebuchetParam.TARGET_RANGE, rangeM)
                            },
                            onTogglePlay = viewModel::togglePlaySimulation,
                            onResetPlayback = viewModel::resetSimulationPlayback,
                            onScrubFrame = viewModel::scrubToFrame,
                            onOpenCalculator = { viewModel.selectTab(AppTab.CALCULATOR) },
                            onShareBlueprint = shareBlueprintAction
                        )

                        AppTab.CALCULATOR -> CalculatorScreen(
                            uiState = uiState,
                            onToggleSync = viewModel::setSyncProportions,
                            onSelectProfile = viewModel::selectProfile,
                            onUpdateParam = viewModel::updateParamFromDisplay,
                            onOptimizePinAngle = viewModel::optimizePinAngle
                        )

                        AppTab.BUILD_GUIDE -> BuildGuideScreen(
                            uiState = uiState,
                            onToggleCutChecked = viewModel::toggleCutPartChecked,
                            onToggleStepChecked = viewModel::toggleStepChecked
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
    val icon = when (tab) {
        AppTab.BLUEPRINT -> if (selected) Icons.Filled.Architecture else Icons.Outlined.Architecture
        AppTab.CALCULATOR -> if (selected) Icons.Filled.Calculate else Icons.Outlined.Calculate
        AppTab.BUILD_GUIDE -> if (selected) Icons.Filled.Construction else Icons.Outlined.Construction
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}
