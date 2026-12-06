package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.calculator.TrebuchetCalculator
import com.example.domain.model.SimulationFrame
import com.example.domain.model.SimulationResult
import com.example.domain.model.TrebuchetSpec
import com.example.domain.model.UnitSystem
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

enum class BlueprintViewMode(val label: String) {
    MACHINE("Machine"),
    TRAJECTORY("Flight Arc")
}

@Composable
fun TrebuchetBlueprintCanvas(
    spec: TrebuchetSpec,
    simulation: SimulationResult,
    frameIndex: Int,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier
) {
    var viewMode by remember { mutableStateOf(BlueprintViewMode.MACHINE) }
    val textMeasurer = rememberTextMeasurer()

    val currentFrame: SimulationFrame? = simulation.frames.getOrNull(
        frameIndex.coerceIn(0, (simulation.frames.size - 1).coerceAtLeast(0))
    )

    val gridBg = MaterialTheme.colorScheme.surface
    val minorGrid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val majorGrid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    val frameWood = MaterialTheme.colorScheme.primary
    val frameFill = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
    val armWood = MaterialTheme.colorScheme.secondary
    val armFill = MaterialTheme.colorScheme.secondaryContainer
    val slingColor = MaterialTheme.colorScheme.tertiary
    val projectileColor = MaterialTheme.colorScheme.error
    val labelInk = MaterialTheme.colorScheme.onSurface
    val mutedInk = MaterialTheme.colorScheme.onSurfaceVariant
    val cwFill = MaterialTheme.colorScheme.secondaryContainer
    val cwStroke = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(gridBg)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("trebuchet_blueprint_canvas")
        ) {
            drawDraftingSheet(minorGrid, majorGrid, mutedInk)

            if (viewMode == BlueprintViewMode.MACHINE) {
                drawMachineView(
                    spec = spec,
                    simulation = simulation,
                    frame = currentFrame,
                    unitSystem = unitSystem,
                    textMeasurer = textMeasurer,
                    frameStroke = frameWood,
                    frameFill = frameFill,
                    armStroke = armWood,
                    armFill = armFill,
                    cwFill = cwFill,
                    cwStroke = cwStroke,
                    slingColor = slingColor,
                    projectileColor = projectileColor,
                    labelColor = labelInk,
                    mutedColor = mutedInk,
                    surfaceBg = gridBg
                )
            } else {
                drawTrajectoryView(
                    spec = spec,
                    simulation = simulation,
                    frame = currentFrame,
                    unitSystem = unitSystem,
                    textMeasurer = textMeasurer,
                    frameStroke = frameWood,
                    armStroke = armWood,
                    slingColor = slingColor,
                    projectileColor = projectileColor,
                    labelColor = labelInk,
                    mutedColor = mutedInk,
                    surfaceBg = gridBg
                )
            }
        }

        // Ratio & profile badge at top-left
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            Text(
                text = "${String.format("%.2f", spec.armRatio)}:1 ARM  •  ${String.format("%.0f", spec.massRatio)}:1 MASS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        // Precision segmented view mode switcher at top-right
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                BlueprintViewMode.entries.forEach { mode ->
                    val selected = viewMode == mode
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .clickable { viewMode = mode }
                            .testTag("blueprint_mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawDraftingSheet(
    minorGrid: Color,
    majorGrid: Color,
    mutedInk: Color
) {
    val minorStep = 14.dp.toPx()
    var ix = 0
    var x = minorStep
    while (x < size.width) {
        ix++
        val isMajor = ix % 4 == 0
        drawLine(
            color = if (isMajor) majorGrid else minorGrid,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = if (isMajor) 1.2f else 0.75f
        )
        x += minorStep
    }
    var iy = 0
    var y = minorStep
    while (y < size.height) {
        iy++
        val isMajor = iy % 4 == 0
        drawLine(
            color = if (isMajor) majorGrid else minorGrid,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = if (isMajor) 1.2f else 0.75f
        )
        y += minorStep
    }

    // Subtle CAD sheet inner border & corner ticks
    val inset = 7.dp.toPx()
    drawRoundRect(
        color = mutedInk.copy(alpha = 0.25f),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2f, size.height - inset * 2f),
        cornerRadius = CornerRadius(12.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )
}

private fun DrawScope.drawMachineView(
    spec: TrebuchetSpec,
    simulation: SimulationResult,
    frame: SimulationFrame?,
    unitSystem: UnitSystem,
    textMeasurer: TextMeasurer,
    frameStroke: Color,
    frameFill: Color,
    armStroke: Color,
    armFill: Color,
    cwFill: Color,
    cwStroke: Color,
    slingColor: Color,
    projectileColor: Color,
    labelColor: Color,
    mutedColor: Color,
    surfaceBg: Color
) {
    val l1 = spec.shortArmM
    val l2 = spec.longArmM
    val h = spec.pivotHeightM
    val ls = spec.slingLengthM
    val lcw = spec.cwHangerM
    val baseL = spec.baseLengthM

    val worldWidth = max(baseL * 1.38, (l2 + ls * 0.65) * 1.48)
    val worldHeight = max(h + l2 * 0.95, h + l1 + lcw * 0.4) * 1.20

    val padX = 28.dp.toPx()
    val padTop = 50.dp.toPx()
    val padBottom = 34.dp.toPx()

    val usableW = size.width - padX * 2f
    val usableH = size.height - padTop - padBottom
    val scale = minOf(usableW / worldWidth.toFloat(), usableH / worldHeight.toFloat())

    val originX = size.width * 0.46f
    val groundY = size.height - padBottom

    fun toScreen(wx: Double, wy: Double): Offset = Offset(
        x = originX + (wx * scale).toFloat(),
        y = groundY - (wy * scale).toFloat()
    )

    // Ground datum line + subtle earth hatch ticks
    val gLeft = 14.dp.toPx()
    val gRight = size.width - 14.dp.toPx()
    drawLine(
        color = mutedColor.copy(alpha = 0.65f),
        start = Offset(gLeft, groundY),
        end = Offset(gRight, groundY),
        strokeWidth = 1.6.dp.toPx()
    )
    var hx = gLeft + 8.dp.toPx()
    while (hx < gRight - 6.dp.toPx()) {
        drawLine(
            color = mutedColor.copy(alpha = 0.30f),
            start = Offset(hx, groundY),
            end = Offset(hx - 4.dp.toPx(), groundY + 5.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
        hx += 12.dp.toPx()
    }

    // Structural sizing
    val baseLeft = -baseL * 0.56
    val baseRight = baseL * 0.44
    val baseBeamH = max(spec.beamDepthM * 0.85, h * 0.045)
    val beamPx = (baseBeamH * scale).toFloat().coerceIn(6.dp.toPx(), 13.dp.toPx())
    val uprightPx = (spec.beamThicknessM * scale).toFloat().coerceIn(5.dp.toPx(), 10.dp.toPx())

    val splay = baseL * 0.19
    val pivotScreen = toScreen(0.0, h)
    val leftFoot = toScreen(-splay, baseBeamH * 0.45)
    val rightFoot = toScreen(splay, baseBeamH * 0.45)

    // Mid-height horizontal collar beam (behind uprights)
    val braceLeft = toScreen(-splay * 0.56, h * 0.44)
    val braceRight = toScreen(splay * 0.56, h * 0.44)
    drawBeamSegment(
        start = braceLeft,
        end = braceRight,
        thicknessPx = uprightPx * 0.8f,
        fillColor = frameFill,
        strokeColor = frameStroke
    )

    // A-Frame angled timber uprights
    drawBeamSegment(
        start = leftFoot,
        end = pivotScreen,
        thicknessPx = uprightPx,
        fillColor = frameFill,
        strokeColor = frameStroke
    )
    drawBeamSegment(
        start = rightFoot,
        end = pivotScreen,
        thicknessPx = uprightPx,
        fillColor = frameFill,
        strokeColor = frameStroke
    )

    // Base rail timber sill
    val baseStart = toScreen(baseLeft, baseBeamH * 0.45)
    val baseEnd = toScreen(baseRight, baseBeamH * 0.45)
    drawBeamSegment(
        start = baseStart,
        end = baseEnd,
        thicknessPx = beamPx,
        fillColor = frameFill,
        strokeColor = frameStroke
    )

    // Center sling trough guide rail resting on base
    val troughStart = toScreen(-baseL * 0.46, baseBeamH * 1.05)
    val troughEnd = toScreen(baseL * 0.30, baseBeamH * 1.05)
    drawLine(
        color = frameStroke.copy(alpha = 0.85f),
        start = troughStart,
        end = troughEnd,
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Gusset joinery rivets at A-frame feet
    drawCircle(color = frameStroke, radius = 2.2.dp.toPx(), center = leftFoot)
    drawCircle(color = frameStroke, radius = 2.2.dp.toPx(), center = rightFoot)
    drawCircle(color = frameStroke, radius = 1.8.dp.toPx(), center = braceLeft)
    drawCircle(color = frameStroke, radius = 1.8.dp.toPx(), center = braceRight)

    // Pose from simulation frame (or cocked default)
    val theta = frame?.thetaRad ?: Math.toRadians(48.0)
    val psi = frame?.psiRad ?: 0.0
    val alpha = frame?.alphaRad ?: Math.toRadians(-82.0)
    val isReleased = frame?.isReleased ?: false

    val tipWx = -l2 * sin(theta)
    val tipWy = h - l2 * cos(theta)
    val cwPinWx = l1 * sin(theta)
    val cwPinWy = h + l1 * cos(theta)

    val tipScreen = toScreen(tipWx, tipWy)
    val cwPinScreen = toScreen(cwPinWx, cwPinWy)

    // Tapered throwing arm beam (thicker at CW/axle end, gracefully tapered to tip)
    val armThickBase = (spec.beamDepthM * scale).toFloat().coerceIn(7.dp.toPx(), 14.dp.toPx())
    val armThickTip = (armThickBase * 0.56f).coerceAtLeast(3.5.dp.toPx())
    drawTaperedBeam(
        start = cwPinScreen,
        end = tipScreen,
        startThicknessPx = armThickBase,
        endThicknessPx = armThickTip,
        fillColor = armFill,
        strokeColor = armStroke
    )

    // Release pin protruding from throwing arm tip
    val armDir = Offset(tipScreen.x - cwPinScreen.x, tipScreen.y - cwPinScreen.y)
    val armLen = hypot(armDir.x, armDir.y).coerceAtLeast(1f)
    val ux = armDir.x / armLen
    val uy = armDir.y / armLen
    val pinAngle = Math.toRadians(spec.releasePinAngleDeg - 90.0)
    val pinDirX = (ux * cos(pinAngle) - uy * sin(pinAngle)).toFloat()
    val pinDirY = (ux * sin(pinAngle) + uy * cos(pinAngle)).toFloat()
    val pinLenPx = 8.dp.toPx()
    drawLine(
        color = labelColor,
        start = tipScreen,
        end = Offset(tipScreen.x + pinDirX * pinLenPx, tipScreen.y + pinDirY * pinLenPx),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Hinged counterweight V-hanger & trapezoidal ballast hopper
    val cwCenterWx = cwPinWx + lcw * sin(psi)
    val cwCenterWy = cwPinWy - lcw * cos(psi)
    val cwCenterScreen = toScreen(cwCenterWx, cwCenterWy)

    val boxTopW = (l1 * 0.58 * scale).toFloat().coerceIn(16.dp.toPx(), 38.dp.toPx())
    val boxBotW = (l1 * 0.84 * scale).toFloat().coerceIn(22.dp.toPx(), 54.dp.toPx())
    val boxH = (l1 * 0.68 * scale).toFloat().coerceIn(18.dp.toPx(), 44.dp.toPx())

    rotate(
        degrees = (-Math.toDegrees(psi)).toFloat(),
        pivot = cwPinScreen
    ) {
        val hangerDropPx = hypot(cwCenterScreen.x - cwPinScreen.x, cwCenterScreen.y - cwPinScreen.y)
        val topY = cwPinScreen.y + hangerDropPx - boxH * 0.32f
        val botY = topY + boxH

        // Dual hanger struts from CW hinge pin to basket shoulders
        drawLine(
            color = cwStroke,
            start = cwPinScreen,
            end = Offset(cwPinScreen.x - boxTopW * 0.40f, topY + 2.dp.toPx()),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = cwStroke,
            start = cwPinScreen,
            end = Offset(cwPinScreen.x + boxTopW * 0.40f, topY + 2.dp.toPx()),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Trapezoidal hopper path
        val hopperPath = Path().apply {
            moveTo(cwPinScreen.x - boxTopW * 0.5f, topY)
            lineTo(cwPinScreen.x + boxTopW * 0.5f, topY)
            lineTo(cwPinScreen.x + boxBotW * 0.5f, botY)
            lineTo(cwPinScreen.x - boxBotW * 0.5f, botY)
            close()
        }
        drawPath(path = hopperPath, color = cwFill)
        drawPath(
            path = hopperPath,
            color = cwStroke,
            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
        )
        // Steel ballast band across hopper
        val midY = (topY + botY) * 0.52f
        val midHalfW = (boxTopW + boxBotW) * 0.25f
        drawLine(
            color = cwStroke.copy(alpha = 0.6f),
            start = Offset(cwPinScreen.x - midHalfW, midY),
            end = Offset(cwPinScreen.x + midHalfW, midY),
            strokeWidth = 1.6.dp.toPx()
        )
    }

    // Sling & spherical projectile
    if (!isReleased) {
        val projWx = frame?.projectileX ?: (tipWx - ls * sin(alpha))
        val projWy = frame?.projectileY ?: (tipWy - ls * cos(alpha))
        val projScreen = toScreen(projWx, projWy)

        drawLine(
            color = slingColor,
            start = tipScreen,
            end = projScreen,
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawProjectileSphere(projScreen, 6.2.dp.toPx(), projectileColor)
    } else if (frame != null) {
        val whipWx = tipWx - ls * 0.85 * sin(alpha)
        val whipWy = tipWy - ls * 0.85 * cos(alpha)
        drawLine(
            color = slingColor.copy(alpha = 0.65f),
            start = tipScreen,
            end = toScreen(whipWx, whipWy),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )
        val projScreen = toScreen(frame.projectileX, frame.projectileY)
        if (projScreen.x in 0f..size.width && projScreen.y in 0f..size.height) {
            drawProjectileSphere(projScreen, 6.5.dp.toPx(), projectileColor)
        }
    }

    // Brass axle bearing collar & CW hinge pin
    drawCircle(color = armStroke, radius = 6.2.dp.toPx(), center = pivotScreen)
    drawCircle(color = labelColor, radius = 3.8.dp.toPx(), center = pivotScreen)
    drawCircle(color = surfaceBg, radius = 1.6.dp.toPx(), center = pivotScreen)
    drawCircle(color = labelColor, radius = 3.4.dp.toPx(), center = cwPinScreen)
    drawCircle(color = surfaceBg, radius = 1.2.dp.toPx(), center = cwPinScreen)

    // Launch trajectory preview dashed line
    if (simulation.trajectoryPoints.size > 1) {
        val trajPath = Path()
        simulation.trajectoryPoints.forEachIndexed { idx, (tx, ty) ->
            val pt = toScreen(tx, ty)
            if (idx == 0) trajPath.moveTo(pt.x, pt.y) else trajPath.lineTo(pt.x, pt.y)
        }
        drawPath(
            path = trajPath,
            color = projectileColor.copy(alpha = 0.42f),
            style = Stroke(
                width = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                cap = StrokeCap.Round
            )
        )
    }

    // CAD Dimension lines & callout badges when cocked at frame 0
    if (frame == null || frame.timeSec < 0.01) {
        val textStyle = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor
        )
        // Vertical Pivot Height H dimension line with top/bottom ticks
        val dimX = toScreen(splay + baseL * 0.17, 0.0).x
        val dimTop = pivotScreen.y
        drawCadDimensionLine(
            start = Offset(dimX, groundY),
            end = Offset(dimX, dimTop),
            tickPerp = Offset(4.dp.toPx(), 0f),
            color = mutedColor.copy(alpha = 0.8f)
        )
        // Extension lines from pivot & ground
        drawLine(
            color = mutedColor.copy(alpha = 0.35f),
            start = Offset(pivotScreen.x + 8.dp.toPx(), dimTop),
            end = Offset(dimX + 4.dp.toPx(), dimTop),
            strokeWidth = 0.8.dp.toPx()
        )
        drawDimensionBadge(
            textMeasurer = textMeasurer,
            text = "H ${TrebuchetCalculator.formatLength(h, unitSystem)}",
            center = Offset(dimX + 6.dp.toPx(), (groundY + dimTop) * 0.5f),
            style = textStyle,
            bgColor = surfaceBg.copy(alpha = 0.92f),
            borderColor = mutedColor.copy(alpha = 0.35f),
            alignLeft = true
        )

        // Base length dimension line below ground
        val baseDimY = groundY + 14.dp.toPx()
        drawCadDimensionLine(
            start = Offset(baseStart.x, baseDimY),
            end = Offset(baseEnd.x, baseDimY),
            tickPerp = Offset(0f, 3.5.dp.toPx()),
            color = mutedColor.copy(alpha = 0.8f)
        )
        drawDimensionBadge(
            textMeasurer = textMeasurer,
            text = "Base ${TrebuchetCalculator.formatLength(baseL, unitSystem)}",
            center = Offset((baseStart.x + baseEnd.x) * 0.5f, baseDimY),
            style = textStyle,
            bgColor = surfaceBg.copy(alpha = 0.95f),
            borderColor = mutedColor.copy(alpha = 0.3f),
            alignLeft = false
        )

        // Long Arm L2 badge
        val armMid = Offset(
            (pivotScreen.x + tipScreen.x) * 0.5f - 10.dp.toPx(),
            (pivotScreen.y + tipScreen.y) * 0.5f - 18.dp.toPx()
        )
        drawDimensionBadge(
            textMeasurer = textMeasurer,
            text = "L₂ ${TrebuchetCalculator.formatLength(l2, unitSystem)}",
            center = armMid,
            style = textStyle,
            bgColor = surfaceBg.copy(alpha = 0.92f),
            borderColor = armStroke.copy(alpha = 0.45f),
            alignLeft = false
        )

        // Short Arm L1 badge
        val shortMid = Offset(
            (pivotScreen.x + cwPinScreen.x) * 0.5f + 12.dp.toPx(),
            (pivotScreen.y + cwPinScreen.y) * 0.5f - 14.dp.toPx()
        )
        drawDimensionBadge(
            textMeasurer = textMeasurer,
            text = "L₁ ${TrebuchetCalculator.formatLength(l1, unitSystem)}",
            center = shortMid,
            style = textStyle,
            bgColor = surfaceBg.copy(alpha = 0.92f),
            borderColor = armStroke.copy(alpha = 0.45f),
            alignLeft = true
        )
    }
}

private fun DrawScope.drawTrajectoryView(
    spec: TrebuchetSpec,
    simulation: SimulationResult,
    frame: SimulationFrame?,
    unitSystem: UnitSystem,
    textMeasurer: TextMeasurer,
    frameStroke: Color,
    armStroke: Color,
    slingColor: Color,
    projectileColor: Color,
    labelColor: Color,
    mutedColor: Color,
    surfaceBg: Color
) {
    val maxX = max(simulation.rangeM * 1.14, spec.baseLengthM * 2.5)
    val maxY = max(simulation.maxHeightM * 1.28, spec.pivotHeightM * 1.85)

    val padLeft = 28.dp.toPx()
    val padRight = 24.dp.toPx()
    val padTop = 54.dp.toPx()
    val padBottom = 34.dp.toPx()

    val usableW = size.width - padLeft - padRight
    val usableH = size.height - padTop - padBottom
    val scale = minOf(usableW / maxX.toFloat(), usableH / maxY.toFloat())

    val originX = padLeft + (spec.baseLengthM * 0.65 * scale).toFloat()
    val groundY = size.height - padBottom

    fun toScreen(wx: Double, wy: Double): Offset = Offset(
        x = originX + (wx * scale).toFloat(),
        y = groundY - (wy * scale).toFloat()
    )

    // Ground datum + range ruler ticks
    drawLine(
        color = mutedColor.copy(alpha = 0.65f),
        start = Offset(12.dp.toPx(), groundY),
        end = Offset(size.width - 12.dp.toPx(), groundY),
        strokeWidth = 1.6.dp.toPx()
    )
    if (simulation.rangeM > 0.5) {
        val quarter = simulation.rangeM * 0.25
        for (i in 1..4) {
            val tickX = toScreen(quarter * i, 0.0).x
            if (tickX < size.width - 14.dp.toPx()) {
                drawLine(
                    color = mutedColor.copy(alpha = 0.55f),
                    start = Offset(tickX, groundY - 3.dp.toPx()),
                    end = Offset(tickX, groundY + 4.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
        }
    }

    // Miniature trebuchet at origin
    val pivotScreen = toScreen(0.0, spec.pivotHeightM)
    val splay = spec.baseLengthM * 0.2
    drawLine(frameStroke, toScreen(-splay, 0.0), pivotScreen, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
    drawLine(frameStroke, toScreen(splay, 0.0), pivotScreen, strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
    drawLine(frameStroke, toScreen(-spec.baseLengthM * 0.5, 0.0), toScreen(spec.baseLengthM * 0.5, 0.0), strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)

    val theta = frame?.thetaRad ?: Math.toRadians(48.0)
    val tipScreen = toScreen(-spec.longArmM * sin(theta), spec.pivotHeightM - spec.longArmM * cos(theta))
    val cwScreen = toScreen(spec.shortArmM * sin(theta), spec.pivotHeightM + spec.shortArmM * cos(theta))
    drawLine(armStroke, cwScreen, tipScreen, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(color = labelColor, radius = 2.5.dp.toPx(), center = pivotScreen)

    // Ballistic trajectory arc with subtle fill-under-curve wash
    if (simulation.trajectoryPoints.size > 1) {
        val path = Path()
        val fillPath = Path()
        simulation.trajectoryPoints.forEachIndexed { idx, (tx, ty) ->
            val p = toScreen(tx, ty)
            if (idx == 0) {
                path.moveTo(p.x, p.y)
                fillPath.moveTo(p.x, groundY)
                fillPath.lineTo(p.x, p.y)
            } else {
                path.lineTo(p.x, p.y)
                fillPath.lineTo(p.x, p.y)
            }
        }
        val lastPt = toScreen(simulation.trajectoryPoints.last().first, 0.0)
        fillPath.lineTo(lastPt.x, groundY)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(slingColor.copy(alpha = 0.16f), Color.Transparent),
                startY = padTop,
                endY = groundY
            )
        )
        drawPath(
            path = path,
            color = slingColor,
            style = Stroke(
                width = 2.6.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Apex marker
        val apexPoint = simulation.trajectoryPoints.maxByOrNull { it.second }
        if (apexPoint != null) {
            val apexScreen = toScreen(apexPoint.first, apexPoint.second)
            drawLine(
                color = mutedColor.copy(alpha = 0.55f),
                start = Offset(apexScreen.x, groundY),
                end = apexScreen,
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
            )
            drawCircle(color = slingColor, radius = 3.dp.toPx(), center = apexScreen)
            val style = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = labelColor
            )
            drawDimensionBadge(
                textMeasurer = textMeasurer,
                text = "Apex ${TrebuchetCalculator.formatRange(simulation.maxHeightM, unitSystem)}",
                center = Offset(apexScreen.x, apexScreen.y - 14.dp.toPx()),
                style = style,
                bgColor = surfaceBg.copy(alpha = 0.90f),
                borderColor = mutedColor.copy(alpha = 0.35f),
                alignLeft = false
            )
        }

        // Landing impact marker
        val landPt = toScreen(simulation.rangeM, 0.0)
        drawCircle(color = projectileColor.copy(alpha = 0.25f), radius = 9.dp.toPx(), center = landPt)
        drawCircle(color = projectileColor, radius = 4.5.dp.toPx(), center = landPt)
        val rangeStyle = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = projectileColor
        )
        drawDimensionBadge(
            textMeasurer = textMeasurer,
            text = TrebuchetCalculator.formatRange(simulation.rangeM, unitSystem),
            center = Offset(landPt.x - 10.dp.toPx(), groundY + 16.dp.toPx()),
            style = rangeStyle,
            bgColor = surfaceBg.copy(alpha = 0.92f),
            borderColor = projectileColor.copy(alpha = 0.4f),
            alignLeft = false
        )
    }

    // Current animated projectile dot
    if (frame != null) {
        val pScreen = toScreen(frame.projectileX, frame.projectileY)
        drawProjectileSphere(pScreen, 6.dp.toPx(), projectileColor)
    }
}

private fun DrawScope.drawBeamSegment(
    start: Offset,
    end: Offset,
    thicknessPx: Float,
    fillColor: Color,
    strokeColor: Color
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = (-dy / len) * (thicknessPx * 0.5f)
    val ny = (dx / len) * (thicknessPx * 0.5f)

    val path = Path().apply {
        moveTo(start.x + nx, start.y + ny)
        lineTo(end.x + nx, end.y + ny)
        lineTo(end.x - nx, end.y - ny)
        lineTo(start.x - nx, start.y - ny)
        close()
    }
    drawPath(path = path, color = fillColor)
    drawPath(
        path = path,
        color = strokeColor,
        style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawTaperedBeam(
    start: Offset,
    end: Offset,
    startThicknessPx: Float,
    endThicknessPx: Float,
    fillColor: Color,
    strokeColor: Color
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val ux = -dy / len
    val uy = dx / len
    val sHalf = startThicknessPx * 0.5f
    val eHalf = endThicknessPx * 0.5f

    val path = Path().apply {
        moveTo(start.x + ux * sHalf, start.y + uy * sHalf)
        lineTo(end.x + ux * eHalf, end.y + uy * eHalf)
        lineTo(end.x - ux * eHalf, end.y - uy * eHalf)
        lineTo(start.x - ux * sHalf, start.y - uy * sHalf)
        close()
    }
    drawPath(path = path, color = fillColor)
    drawPath(
        path = path,
        color = strokeColor,
        style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round)
    )
    // Subtle centerline grain
    drawLine(
        color = strokeColor.copy(alpha = 0.25f),
        start = start,
        end = end,
        strokeWidth = 1.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
    )
}

private fun DrawScope.drawProjectileSphere(
    center: Offset,
    radiusPx: Float,
    baseColor: Color
) {
    drawCircle(
        color = baseColor.copy(alpha = 0.22f),
        radius = radiusPx * 1.45f,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.9f), baseColor),
            center = Offset(center.x - radiusPx * 0.3f, center.y - radiusPx * 0.3f),
            radius = radiusPx * 1.3f
        ),
        radius = radiusPx,
        center = center
    )
}

private fun DrawScope.drawCadDimensionLine(
    start: Offset,
    end: Offset,
    tickPerp: Offset,
    color: Color
) {
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = 1.dp.toPx()
    )
    drawLine(
        color = color,
        start = Offset(start.x - tickPerp.x, start.y - tickPerp.y),
        end = Offset(start.x + tickPerp.x, start.y + tickPerp.y),
        strokeWidth = 1.2.dp.toPx()
    )
    drawLine(
        color = color,
        start = Offset(end.x - tickPerp.x, end.y - tickPerp.y),
        end = Offset(end.x + tickPerp.x, end.y + tickPerp.y),
        strokeWidth = 1.2.dp.toPx()
    )
}

private fun DrawScope.drawDimensionBadge(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    style: TextStyle,
    bgColor: Color,
    borderColor: Color = Color.Transparent,
    alignLeft: Boolean
) {
    val result = textMeasurer.measure(text = text, style = style)
    val w = result.size.width.toFloat()
    val h = result.size.height.toFloat()
    val topLeft = if (alignLeft) {
        Offset(center.x.coerceIn(6f, size.width - w - 10f), (center.y - h / 2f).coerceIn(6f, size.height - h - 6f))
    } else {
        Offset((center.x - w / 2f).coerceIn(6f, size.width - w - 6f), (center.y - h / 2f).coerceIn(6f, size.height - h - 6f))
    }
    if (bgColor != Color.Transparent) {
        val rectTopLeft = Offset(topLeft.x - 5.dp.toPx(), topLeft.y - 2.dp.toPx())
        val rectSize = Size(w + 10.dp.toPx(), h + 4.dp.toPx())
        drawRoundRect(
            color = bgColor,
            topLeft = rectTopLeft,
            size = rectSize,
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        if (borderColor != Color.Transparent) {
            drawRoundRect(
                color = borderColor,
                topLeft = rectTopLeft,
                size = rectSize,
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = 0.8.dp.toPx())
            )
        }
    }
    drawText(textLayoutResult = result, topLeft = topLeft)
}
