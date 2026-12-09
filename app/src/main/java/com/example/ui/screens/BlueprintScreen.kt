package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.calculator.TrebuchetCalculator
import com.example.domain.model.LaunchStatus
import com.example.domain.model.ScalePreset
import com.example.ui.TrebuchetUiState
import com.example.ui.components.SketchSheet
import com.example.ui.components.TrebuchetBlueprintCanvas
import com.example.ui.theme.LoraSerifFamily
import kotlin.math.roundToInt

@Composable
fun BlueprintScreen(
    uiState: TrebuchetUiState,
    onSelectPreset: (ScalePreset) -> Unit,
    onScaleArmM: (Double) -> Unit,
    onScaleTargetRangeM: (Double) -> Unit,
    onTogglePlay: () -> Unit,
    onResetPlayback: () -> Unit,
    onScrubFrame: (Int) -> Unit,
    onOpenCalculator: () -> Unit,
    onShareBlueprint: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = uiState.spec
    val sim = uiState.simulation
    val units = uiState.unitSystem
    val currentFrame = sim.frames.getOrNull(
        uiState.playbackFrameIndex.coerceIn(0, (sim.frames.size - 1).coerceAtLeast(0))
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 740.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live hand-inked parchment sketch canvas
                TrebuchetBlueprintCanvas(
                    spec = spec,
                    simulation = sim,
                    frameIndex = uiState.playbackFrameIndex,
                    unitSystem = units
                )

                // Simulation Controller Deck
                SketchSheet(
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onTogglePlay,
                                enabled = sim.frames.isNotEmpty(),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("fire_simulation_button")
                            ) {
                                Icon(
                                    imageVector = if (uiState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (uiState.isPlaying) "Pause simulation" else "Fire simulation",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.isPlaying) "Pause" else "Fire Launch",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            FilledTonalButton(
                                onClick = onResetPlayback,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("reset_simulation_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay,
                                    contentDescription = "Cock arm back to start",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Cock")
                            }
                        }

                        if (sim.frames.size > 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                val curTime = currentFrame?.timeSec ?: 0.0
                                val curDeg = Math.toDegrees(currentFrame?.thetaRad ?: Math.toRadians(48.0))
                                Text(
                                    text = String.format("t %.2fs", curTime),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = uiState.playbackFrameIndex.toFloat(),
                                    onValueChange = { onScrubFrame(it.roundToInt()) },
                                    valueRange = 0f..(sim.frames.lastIndex.toFloat()),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("playback_scrubber")
                                )
                                Text(
                                    text = String.format("θ %.0f°", curDeg),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Unified Telemetry Instrumentation Panel
                val canLaunch = sim.status == LaunchStatus.SUCCESS || sim.status == LaunchStatus.GEOMETRY_COLLISION
                SketchSheet(
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        TelemetryCell(
                            label = "EST. THROW RANGE",
                            value = if (canLaunch) TrebuchetCalculator.formatRange(sim.rangeM, units) else "—",
                            subLabel = if (canLaunch) "Apex ${TrebuchetCalculator.formatRange(sim.maxHeightM, units)}" else "No launch",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            thickness = 1.2.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        TelemetryCell(
                            label = "LAUNCH VELOCITY",
                            value = if (sim.launchSpeedMps > 0.0) TrebuchetCalculator.formatSpeed(sim.launchSpeedMps, units) else "—",
                            subLabel = if (sim.peakArmRpm > 0.0) "${String.format("%.0f", sim.peakArmRpm)} RPM peak" else "—",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(
                        thickness = 1.2.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        TelemetryCell(
                            label = "RELEASE ANGLE",
                            value = if (sim.launchSpeedMps > 0.0) String.format("%.1f°", sim.launchAngleDeg) else "—",
                            subLabel = "Pin ${spec.releasePinAngleDeg.toInt()}° (Opt ${sim.optimalPinAngleDeg.toInt()}°)",
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            thickness = 1.2.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        TelemetryCell(
                            label = "ENERGY TRANSFER",
                            value = if (sim.efficiencyPercent > 0.0) String.format("%.0f%%", sim.efficiencyPercent) else "—",
                            subLabel = if (sim.flightTimeSec > 0.0) String.format("%.2fs hang time", sim.flightTimeSec) else "—",
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Quick Master Scaler Card
                SketchSheet(
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Model Scale & Proportional Sync",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Choose a scale or drag the arm length — every part & mass updates",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Segmented Scale Preset Selector
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ScalePreset.entries.forEach { preset ->
                                    val isCurrent = kotlin.math.abs(spec.totalArmM - preset.totalArmM) < 0.02
                                    Surface(
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(7.dp),
                                        border = if (isCurrent) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(7.dp))
                                            .clickable { onSelectPreset(preset) }
                                            .testTag("preset_${preset.name.lowercase()}")
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                        ) {
                                            Text(
                                                text = preset.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isCurrent) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            Text(
                                                text = TrebuchetCalculator.formatLength(preset.totalArmM, units),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isCurrent) {
                                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Total Arm Length live slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total Arm Length",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = TrebuchetCalculator.formatLength(spec.totalArmM, units),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = LoraSerifFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Slider(
                                value = spec.totalArmM.toFloat().coerceIn(0.20f, 2.20f),
                                onValueChange = { onScaleArmM(it.toDouble()) },
                                valueRange = 0.20f..2.20f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.secondary,
                                    activeTrackColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier.testTag("quick_arm_slider")
                            )
                        }

                        // Live derived key specs strip
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MiniSpecReadout(
                                    "Pivot H",
                                    TrebuchetCalculator.formatLength(spec.pivotHeightM, units),
                                    Modifier.weight(1f)
                                )
                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                MiniSpecReadout(
                                    "Sling",
                                    TrebuchetCalculator.formatLength(spec.slingLengthM, units),
                                    Modifier.weight(1f)
                                )
                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                MiniSpecReadout(
                                    "CW Mass",
                                    TrebuchetCalculator.formatMass(spec.cwMassKg, units),
                                    Modifier.weight(1f)
                                )
                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                MiniSpecReadout(
                                    "Ammo",
                                    TrebuchetCalculator.formatMass(spec.projectileMassKg, units),
                                    Modifier.weight(1f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenCalculator,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_full_calculator_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Values")
                            }

                            FilledTonalButton(
                                onClick = onShareBlueprint,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_blueprint_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Share Plans")
                            }
                        }
                    }
                }

                // Diagnostics banner
                if (sim.warnings.isEmpty() && sim.status == LaunchStatus.SUCCESS) {
                    SketchSheet(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        borderColor = MaterialTheme.colorScheme.tertiary,
                        cornerRadius = 11.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Design balanced",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Balanced Geometry: ${TrebuchetCalculator.formatLength(spec.cwGroundClearanceM, units)} clearance beneath counterweight basket.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                } else {
                    sim.warnings.forEach { warning ->
                        SketchSheet(
                            containerColor = if (warning.isCritical) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            borderColor = if (warning.isCritical) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                            cornerRadius = 11.dp,
                            shadowOffset = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = warning.title,
                                    tint = if (warning.isCritical) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    }
                                )
                                Column {
                                    Text(
                                        text = warning.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (warning.isCritical) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        }
                                    )
                                    Text(
                                        text = warning.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (warning.isCritical) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun TelemetryCell(
    label: String,
    value: String,
    subLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = LoraSerifFamily,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = accentColor
        )
        Text(
            text = subLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MiniSpecReadout(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(vertical = 10.dp, horizontal = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = LoraSerifFamily,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
