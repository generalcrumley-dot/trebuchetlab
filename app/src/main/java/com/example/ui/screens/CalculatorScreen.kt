package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.calculator.TrebuchetCalculator
import com.example.domain.model.ParamGroup
import com.example.domain.model.TrebuchetParam
import com.example.domain.model.TrebuchetRatioProfile
import com.example.domain.model.TrebuchetSpec
import com.example.ui.TrebuchetUiState
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun CalculatorScreen(
    uiState: TrebuchetUiState,
    onToggleSync: (Boolean) -> Unit,
    onSelectProfile: (TrebuchetRatioProfile) -> Unit,
    onUpdateParam: (TrebuchetParam, Double) -> Unit,
    onOptimizePinAngle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = uiState.spec
    val units = uiState.unitSystem
    val sim = uiState.simulation

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 740.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Proportional Lock & Ratio Profile Sheet
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (spec.syncProportions) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = if (spec.syncProportions) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (spec.syncProportions) Icons.Filled.Link else Icons.Filled.LinkOff,
                                        contentDescription = null,
                                        tint = if (spec.syncProportions) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Sync All Proportions",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (spec.syncProportions) {
                                            "Edit any value — all lengths & weights rescale together"
                                        } else {
                                            "Custom ratio mode — test off-ratio builds in simulator"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = spec.syncProportions,
                                onCheckedChange = onToggleSync,
                                modifier = Modifier.testTag("sync_proportions_switch")
                            )
                        }

                        // Visual Arm Ratio Split Bar
                        val shortFraction = (spec.shortArmM / spec.totalArmM.coerceAtLeast(1e-6)).toFloat().coerceIn(0.1f, 0.5f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "ARM LEVERAGE RATIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${String.format("%.2f", spec.armRatio)}:1  (${TrebuchetCalculator.formatLength(spec.shortArmM, units)} : ${TrebuchetCalculator.formatLength(spec.longArmM, units)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(shortFraction)
                                        .height(8.dp)
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f - shortFraction)
                                        .height(8.dp)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }

                        // Segmented Ratio Profile Picker
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                TrebuchetRatioProfile.entries.forEach { profile ->
                                    val selected = spec.profile == profile
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onSelectProfile(profile) }
                                            .testTag("profile_${profile.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = profile.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier
                                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                                .align(Alignment.CenterVertically),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = spec.profile.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Parameter Groups with Engineering Spec Headers
                ParamGroup.entries.forEach { group ->
                    val params = TrebuchetParam.entries.filter { it.group == group }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 2.dp)
                    ) {
                        Text(
                            text = group.title.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    params.forEach { param ->
                        val ratioFormula = ratioHintFor(param, spec)
                        val isDriver = uiState.lastDriverParam == param
                        LinkedParameterCard(
                            param = param,
                            displayValue = TrebuchetCalculator.toDisplayNumber(
                                param = param,
                                spec = spec,
                                units = units,
                                currentRangeM = sim.rangeM
                            ),
                            unitSuffix = TrebuchetCalculator.displayUnitSuffix(param, units),
                            ratioFormula = ratioFormula,
                            isDriver = isDriver,
                            isSynced = spec.syncProportions,
                            onCommitValue = { newVal -> onUpdateParam(param, newVal) }
                        )

                        if (param == TrebuchetParam.RELEASE_PIN_ANGLE) {
                            FilledTonalButton(
                                onClick = onOptimizePinAngle,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("optimize_pin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoFixHigh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Auto-Optimize Pin Angle (Best: ${sim.optimalPinAngleDeg.toInt()}°)")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LinkedParameterCard(
    param: TrebuchetParam,
    displayValue: Double,
    unitSuffix: String,
    ratioFormula: String,
    isDriver: Boolean,
    isSynced: Boolean,
    onCommitValue: (Double) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val formattedValue = remember(displayValue, param) {
        when {
            param == TrebuchetParam.RELEASE_PIN_ANGLE -> String.format("%.0f", displayValue)
            displayValue >= 100.0 -> String.format("%.1f", displayValue)
            displayValue >= 10.0 -> String.format("%.1f", displayValue)
            else -> String.format("%.2f", displayValue)
        }
    }

    var textValue by remember { mutableStateOf(formattedValue) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(formattedValue, isFocused) {
        if (!isFocused) {
            textValue = formattedValue
        }
    }

    fun commitText() {
        val parsed = textValue.replace(",", ".").toDoubleOrNull()
        if (parsed != null && parsed > 0.0) {
            onCommitValue(parsed)
        } else {
            textValue = formattedValue
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isDriver) 1.5.dp else 1.dp,
            color = if (isDriver) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("param_card_${param.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Text(
                            text = param.symbol,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Column {
                        Text(
                            text = param.label,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = ratioFormula,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isDriver) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "DRIVER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else if (isSynced && param != TrebuchetParam.RELEASE_PIN_ANGLE) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "SYNCED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalIconButton(
                    onClick = {
                        val step = if (param == TrebuchetParam.RELEASE_PIN_ANGLE) {
                            (displayValue - 2.0).coerceAtLeast(15.0)
                        } else {
                            (displayValue * 0.92).coerceAtLeast(0.1)
                        }
                        onCommitValue(step)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("step_down_${param.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Decrease ${param.label}"
                    )
                }

                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    singleLine = true,
                    suffix = {
                        Text(
                            text = unitSuffix,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    trailingIcon = if (isFocused) {
                        {
                            IconButton(
                                onClick = {
                                    commitText()
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier.testTag("apply_${param.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Apply ${param.label}"
                                )
                            }
                        }
                    } else null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            commitText()
                            focusManager.clearFocus()
                        }
                    ),
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { focusState ->
                            if (isFocused && !focusState.isFocused) {
                                commitText()
                            }
                            isFocused = focusState.isFocused
                        }
                        .testTag("input_${param.name.lowercase()}")
                )

                FilledTonalIconButton(
                    onClick = {
                        val step = if (param == TrebuchetParam.RELEASE_PIN_ANGLE) {
                            (displayValue + 2.0).coerceAtMost(65.0)
                        } else {
                            displayValue * 1.08
                        }
                        onCommitValue(step)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("step_up_${param.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Increase ${param.label}"
                    )
                }
            }
        }
    }
}

private fun ratioHintFor(param: TrebuchetParam, spec: TrebuchetSpec): String {
    val p = spec.profile
    return when (param) {
        TrebuchetParam.TOTAL_ARM -> "L₁ + L₂ (${String.format("%.2f", 1.0 + p.longToShort)} × L₁)"
        TrebuchetParam.SHORT_ARM -> "Base scale unit (1.00 × L₁)"
        TrebuchetParam.LONG_ARM -> "Optimal whip = ${p.longToShort} × L₁"
        TrebuchetParam.PIVOT_HEIGHT -> "Clearance height = ${p.pivotHeightRatio} × L₁"
        TrebuchetParam.SLING_LENGTH -> "${(p.slingToLongRatio * 100).toInt()}% of Long Arm (L₂)"
        TrebuchetParam.COUNTERWEIGHT_HANGER -> "Hinge drop = ${p.hangerToShortRatio} × L₁"
        TrebuchetParam.BASE_LENGTH -> "Stability base = ${p.baseLengthToShortRatio} × L₁"
        TrebuchetParam.BASE_WIDTH -> "Lateral stance = ${p.baseWidthToShortRatio} × L₁"
        TrebuchetParam.COUNTERWEIGHT_MASS -> "Cube-law structural load (${p.cwToProjectileRatio.toInt()}:1)"
        TrebuchetParam.PROJECTILE_MASS -> "1 / ${p.cwToProjectileRatio.toInt()} of Counterweight"
        TrebuchetParam.RELEASE_PIN_ANGLE -> "Tip pin forward hook angle"
        TrebuchetParam.TARGET_RANGE -> "Simulated aerodynamic range"
    }
}
