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
import androidx.compose.foundation.layout.offset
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
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PlayfairSerifFamily
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

enum class BlueprintViewMode(val label: String) {
    MACHINE("Sketch"),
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

    val paperBg = MaterialTheme.colorScheme.surface
    val minorGrid = Color.White.copy(alpha = 0.08f)
    val majorGrid = Color.White.copy(alpha = 0.19f)
    val marginChalk = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
    val inkColor = MaterialTheme.colorScheme.outline
    val frameWash = Color.White.copy(alpha = 0.14f)
    val frameInk = MaterialTheme.colorScheme.secondary
    val armWash = MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f)
    val armInk = MaterialTheme.colorScheme.secondary
    val slingInk = MaterialTheme.colorScheme.tertiary
    val projectileInk = Color.White
    val labelInk = MaterialTheme.colorScheme.onSurface
    val mutedInk = MaterialTheme.colorScheme.onSurfaceVariant
    val cwWash = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)

    // Blueprint card with crisp white border and offset cyan-white shadow
    Box(
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(inkColor.copy(alpha = 0.20f))
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(306.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(paperBg)
                .border(1.5.dp, inkColor, RoundedCornerShape(14.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("trebuchet_blueprint_canvas")
            ) {
                drawSketchbookPaper(minorGrid, majorGrid, marginChalk, inkColor)

                if (viewMode == BlueprintViewMode.MACHINE) {
                    drawSketchedMachineView(
                        spec = spec,
                        simulation = simulation,
                        frame = currentFrame,
                        unitSystem = unitSystem,
                        textMeasurer = textMeasurer,
                        inkColor = inkColor,
                        frameInk = frameInk,
                        frameWash = frameWash,
                        armInk = armInk,
                        armWash = armWash,
                        cwWash = cwWash,
                        slingInk = slingInk,
                        projectileInk = projectileInk,
                        labelColor = labelInk,
                        mutedColor = mutedInk,
                        paperBg = paperBg
                    )
                } else {
                    drawSketchedTrajectoryView(
                        spec = spec,
                        simulation = simulation,
                        frame = currentFrame,
                        unitSystem = unitSystem,
                        textMeasurer = textMeasurer,
                        inkColor = inkColor,
                        frameInk = frameInk,
                        armInk = armInk,
                        slingInk = slingInk,
                        projectileInk = projectileInk,
                        labelColor = labelInk,
                        mutedColor = mutedInk,
                        paperBg = paperBg
                    )
                }
            }

            // Ratio & profile hand-inked note at top-left
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.2.dp, inkColor),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = "${String.format("%.2f", spec.armRatio)}:1 ARM • ${String.format("%.0f", spec.massRatio)}:1 MASS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }

            // Sketch / Flight Arc toggle pill at top-right
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.2.dp, inkColor),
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
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { viewMode = mode }
                                .testTag("blueprint_mode_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = PlayfairSerifFamily,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawSketchbookPaper(
    minorGrid: Color,
    majorGrid: Color,
    marginChalk: Color,
    inkColor: Color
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
            strokeWidth = if (isMajor) 1.1f else 0.7f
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
            strokeWidth = if (isMajor) 1.1f else 0.7f
        )
        y += minorStep
    }

    // Subtle notebook red-chalk vertical rule near left margin
    val marginX = 20.dp.toPx()
    drawLine(
        color = marginChalk,
        start = Offset(marginX, 10.dp.toPx()),
        end = Offset(marginX, size.height - 10.dp.toPx()),
        strokeWidth = 1.2.dp.toPx()
    )

    // Hand-inked inner sketch border (double loose stroke)
    val inset = 7.dp.toPx()
    drawRoundRect(
        color = inkColor.copy(alpha = 0.22f),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2f, size.height - inset * 2f),
        cornerRadius = CornerRadius(8.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )
}

private fun DrawScope.drawSketchedMachineView(
    spec: TrebuchetSpec,
    simulation: SimulationResult,
    frame: SimulationFrame?,
    unitSystem: UnitSystem,
    textMeasurer: TextMeasurer,
    inkColor: Color,
    frameInk: Color,
    frameWash: Color,
    armInk: Color,
    armWash: Color,
    cwWash: Color,
    slingInk: Color,
    projectileInk: Color,
    labelColor: Color,
    mutedColor: Color,
    paperBg: Color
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
    val padBottom = 36.dp.toPx()

    val usableW = size.width - padX * 2f
    val usableH = size.height - padTop - padBottom
    val scale = minOf(usableW / worldWidth.toFloat(), usableH / worldHeight.toFloat())

    val originX = size.width * 0.46f
    val groundY = size.height - padBottom

    fun toScreen(wx: Double, wy: Double): Offset = Offset(
        x = originX + (wx * scale).toFloat(),
        y = groundY - (wy * scale).toFloat()
    )

    // Hand-sketched ground line + cross-hatched earth shading
    val gLeft = 16.dp.toPx()
    val gRight = size.width - 14.dp.toPx()
    drawSketchLine(
        start = Offset(gLeft, groundY),
        end = Offset(gRight, groundY),
        inkColor = inkColor.copy(alpha = 0.78f),
        strokeWidth = 1.6.dp.toPx(),
        bowPx = 1.1f
    )
    var hx = gLeft + 8.dp.toPx()
    while (hx < gRight - 6.dp.toPx()) {
        drawLine(
            color = mutedColor.copy(alpha = 0.36f),
            start = Offset(hx, groundY + 1.dp.toPx()),
            end = Offset(hx - 5.dp.toPx(), groundY + 7.dp.toPx()),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round
        )
        hx += 10.dp.toPx()
    }

    val baseLeft = -baseL * 0.56
    val baseRight = baseL * 0.44
    val baseBeamH = max(spec.beamDepthM * 0.85, h * 0.045)
    val beamPx = (baseBeamH * scale).toFloat().coerceIn(6.dp.toPx(), 13.dp.toPx())
    val uprightPx = (spec.beamThicknessM * scale).toFloat().coerceIn(5.dp.toPx(), 10.dp.toPx())

    val splay = baseL * 0.19
    val pivotScreen = toScreen(0.0, h)
    val leftFoot = toScreen(-splay, baseBeamH * 0.45)
    val rightFoot = toScreen(splay, baseBeamH * 0.45)

    // Mid-height collar beam
    val braceLeft = toScreen(-splay * 0.56, h * 0.44)
    val braceRight = toScreen(splay * 0.56, h * 0.44)
    drawSketchedBeam(
        start = braceLeft,
        end = braceRight,
        thicknessPx = uprightPx * 0.82f,
        washColor = frameWash,
        inkColor = inkColor
    )

    // A-Frame timber uprights with subtle wood grain & double ink stroke
    drawSketchedBeam(
        start = leftFoot,
        end = pivotScreen,
        thicknessPx = uprightPx,
        washColor = frameWash,
        inkColor = inkColor
    )
    drawSketchedBeam(
        start = rightFoot,
        end = pivotScreen,
        thicknessPx = uprightPx,
        washColor = frameWash,
        inkColor = inkColor
    )

    // Base rail timber sill
    val baseStart = toScreen(baseLeft, baseBeamH * 0.45)
    val baseEnd = toScreen(baseRight, baseBeamH * 0.45)
    drawSketchedBeam(
        start = baseStart,
        end = baseEnd,
        thicknessPx = beamPx,
        washColor = frameWash,
        inkColor = inkColor
    )

    // Guide trough rail along base
    drawSketchLine(
        start = toScreen(-baseL * 0.46, baseBeamH * 1.08),
        end = toScreen(baseL * 0.30, baseBeamH * 1.08),
        inkColor = frameInk,
        strokeWidth = 1.8.dp.toPx(),
        bowPx = 0.6f
    )

    // Sketch joinery pegs
    drawCircle(color = inkColor, radius = 2.dp.toPx(), center = leftFoot)
    drawCircle(color = inkColor, radius = 2.dp.toPx(), center = rightFoot)
    drawCircle(color = inkColor, radius = 1.6.dp.toPx(), center = braceLeft)
    drawCircle(color = inkColor, radius = 1.6.dp.toPx(), center = braceRight)

    // Pose from simulation frame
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

    // Tapered hand-sketched throwing arm
    val armThickBase = (spec.beamDepthM * scale).toFloat().coerceIn(7.dp.toPx(), 14.dp.toPx())
    val armThickTip = (armThickBase * 0.54f).coerceAtLeast(3.5.dp.toPx())
    drawSketchedTaperedBeam(
        start = cwPinScreen,
        end = tipScreen,
        startThicknessPx = armThickBase,
        endThicknessPx = armThickTip,
        washColor = armWash,
        inkColor = inkColor
    )

    // Release pin at tip
    val armDir = Offset(tipScreen.x - cwPinScreen.x, tipScreen.y - cwPinScreen.y)
    val armLen = hypot(armDir.x, armDir.y).coerceAtLeast(1f)
    val ux = armDir.x / armLen
    val uy = armDir.y / armLen
    val pinAngle = Math.toRadians(spec.releasePinAngleDeg - 90.0)
    val pinDirX = (ux * cos(pinAngle) - uy * sin(pinAngle)).toFloat()
    val pinDirY = (ux * sin(pinAngle) + uy * cos(pinAngle)).toFloat()
    val pinLenPx = 8.dp.toPx()
    drawSketchLine(
        start = tipScreen,
        end = Offset(tipScreen.x + pinDirX * pinLenPx, tipScreen.y + pinDirY * pinLenPx),
        inkColor = inkColor,
        strokeWidth = 2.dp.toPx(),
        bowPx = 0.4f
    )

    // Hinged Counterweight Basket with diagonal pen cross-hatching
    val cwCenterWx = cwPinWx + lcw * sin(psi)
    val cwCenterWy = cwPinWy - lcw * cos(psi)
    val cwCenterScreen = toScreen(cwCenterWx, cwCenterWy)

    val boxTopW = (l1 * 0.58 * scale).toFloat().coerceIn(18.dp.toPx(), 40.dp.toPx())
    val boxBotW = (l1 * 0.84 * scale).toFloat().coerceIn(24.dp.toPx(), 54.dp.toPx())
    val boxH = (l1 * 0.68 * scale).toFloat().coerceIn(20.dp.toPx(), 46.dp.toPx())

    rotate(
        degrees = (-Math.toDegrees(psi)).toFloat(),
        pivot = cwPinScreen
    ) {
        val hangerDropPx = hypot(cwCenterScreen.x - cwPinScreen.x, cwCenterScreen.y - cwPinScreen.y)
        val topY = cwPinScreen.y + hangerDropPx - boxH * 0.32f
        val botY = topY + boxH

        drawSketchLine(
            start = cwPinScreen,
            end = Offset(cwPinScreen.x - boxTopW * 0.40f, topY + 2.dp.toPx()),
            inkColor = inkColor,
            strokeWidth = 2.dp.toPx(),
            bowPx = 0.7f
        )
        drawSketchLine(
            start = cwPinScreen,
            end = Offset(cwPinScreen.x + boxTopW * 0.40f, topY + 2.dp.toPx()),
            inkColor = inkColor,
            strokeWidth = 2.dp.toPx(),
            bowPx = -0.7f
        )

        val p1 = Offset(cwPinScreen.x - boxTopW * 0.5f, topY)
        val p2 = Offset(cwPinScreen.x + boxTopW * 0.5f, topY)
        val p3 = Offset(cwPinScreen.x + boxBotW * 0.5f, botY)
        val p4 = Offset(cwPinScreen.x - boxBotW * 0.5f, botY)

        val hopperPath = Path().apply {
            moveTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            lineTo(p3.x, p3.y)
            lineTo(p4.x, p4.y)
            close()
        }
        drawPath(path = hopperPath, color = cwWash)

        // Pen cross-hatching inside hopper
        val hatchSteps = 5
        for (i in 1 until hatchSteps) {
            val t = i.toFloat() / hatchSteps
            val topX = p1.x + (p2.x - p1.x) * t
            val botX = p4.x + (p3.x - p4.x) * (t - 0.14f).coerceIn(0.05f, 0.95f)
            drawLine(
                color = inkColor.copy(alpha = 0.32f),
                start = Offset(topX, topY + 2.dp.toPx()),
                end = Offset(botX, botY - 2.dp.toPx()),
                strokeWidth = 0.9.dp.toPx()
            )
        }

        // Hand-inked double outline with slight architectural corner overshoot
        drawSketchLine(p1, p2, inkColor, 1.8.dp.toPx(), bowPx = 0.6f, overshootPx = 2.dp.toPx())
        drawSketchLine(p2, p3, inkColor, 1.8.dp.toPx(), bowPx = 0.6f, overshootPx = 2.dp.toPx())
        drawSketchLine(p3, p4, inkColor, 1.8.dp.toPx(), bowPx = -0.6f, overshootPx = 2.dp.toPx())
        drawSketchLine(p4, p1, inkColor, 1.8.dp.toPx(), bowPx = -0.6f, overshootPx = 2.dp.toPx())

        val midY = (topY + botY) * 0.52f
        val midHalfW = (boxTopW + boxBotW) * 0.25f
        drawSketchLine(
            start = Offset(cwPinScreen.x - midHalfW, midY),
            end = Offset(cwPinScreen.x + midHalfW, midY),
            inkColor = inkColor.copy(alpha = 0.7f),
            strokeWidth = 1.4.dp.toPx(),
            bowPx = 0.5f
        )
    }

    // Sling cord & cross-hatched projectile
    if (!isReleased) {
        val projWx = frame?.projectileX ?: (tipWx - ls * sin(alpha))
        val projWy = frame?.projectileY ?: (tipWy - ls * cos(alpha))
        val projScreen = toScreen(projWx, projWy)

        drawSketchLine(
            start = tipScreen,
            end = projScreen,
            inkColor = slingInk,
            strokeWidth = 2.dp.toPx(),
            bowPx = 1.5f
        )
        drawSketchedProjectile(projScreen, 6.2.dp.toPx(), projectileInk, inkColor)
    } else if (frame != null) {
        val whipWx = tipWx - ls * 0.85 * sin(alpha)
        val whipWy = tipWy - ls * 0.85 * cos(alpha)
        drawLine(
            color = slingInk.copy(alpha = 0.65f),
            start = tipScreen,
            end = toScreen(whipWx, whipWy),
            strokeWidth = 1.8.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )
        val projScreen = toScreen(frame.projectileX, frame.projectileY)
        if (projScreen.x in 0f..size.width && projScreen.y in 0f..size.height) {
            drawSketchedProjectile(projScreen, 6.5.dp.toPx(), projectileInk, inkColor)
        }
    }

    // Axle collar & hinge pin circles
    drawCircle(color = armWash, radius = 6.dp.toPx(), center = pivotScreen)
    drawCircle(color = inkColor, radius = 6.dp.toPx(), center = pivotScreen, style = Stroke(width = 1.6.dp.toPx()))
    drawCircle(color = inkColor, radius = 2.8.dp.toPx(), center = pivotScreen)
    drawCircle(color = paperBg, radius = 3.2.dp.toPx(), center = cwPinScreen)
    drawCircle(color = inkColor, radius = 3.2.dp.toPx(), center = cwPinScreen, style = Stroke(width = 1.5.dp.toPx()))

    // Hand-sketched dashed trajectory arc
    if (simulation.trajectoryPoints.size > 1) {
        val trajPath = Path()
        simulation.trajectoryPoints.forEachIndexed { idx, (tx, ty) ->
            val pt = toScreen(tx, ty)
            if (idx == 0) trajPath.moveTo(pt.x, pt.y) else trajPath.lineTo(pt.x, pt.y)
        }
        drawPath(
            path = trajPath,
            color = projectileInk.copy(alpha = 0.48f),
            style = Stroke(
                width = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                cap = StrokeCap.Round
            )
        )
    }

    // Hand-lettered Sketch Dimension Callouts at rest
    if (frame == null || frame.timeSec < 0.01) {
        val textStyle = TextStyle(
            fontFamily = LoraSerifFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
            color = labelColor
        )
        val dimX = toScreen(splay + baseL * 0.17, 0.0).x
        val dimTop = pivotScreen.y
        drawSketchDimensionLine(
            start = Offset(dimX, groundY),
            end = Offset(dimX, dimTop),
            tickPerp = Offset(4.dp.toPx(), 0f),
            color = mutedColor.copy(alpha = 0.85f)
        )
        drawLine(
            color = mutedColor.copy(alpha = 0.35f),
            start = Offset(pivotScreen.x + 8.dp.toPx(), dimTop),
            end = Offset(dimX + 4.dp.toPx(), dimTop),
            strokeWidth = 0.8.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
        )
        drawSketchCalloutBadge(
            textMeasurer = textMeasurer,
            text = "H ${TrebuchetCalculator.formatLength(h, unitSystem)}",
            center = Offset(dimX + 6.dp.toPx(), (groundY + dimTop) * 0.5f),
            style = textStyle,
            bgColor = paperBg.copy(alpha = 0.92f),
            borderColor = inkColor.copy(alpha = 0.45f),
            alignLeft = true
        )

        val baseDimY = groundY + 16.dp.toPx()
        drawSketchDimensionLine(
            start = Offset(baseStart.x, baseDimY),
            end = Offset(baseEnd.x, baseDimY),
            tickPerp = Offset(0f, 3.5.dp.toPx()),
            color = mutedColor.copy(alpha = 0.85f)
        )
        drawSketchCalloutBadge(
            textMeasurer = textMeasurer,
            text = "Base ${TrebuchetCalculator.formatLength(baseL, unitSystem)}",
            center = Offset((baseStart.x + baseEnd.x) * 0.5f, baseDimY),
            style = textStyle,
            bgColor = paperBg.copy(alpha = 0.96f),
            borderColor = inkColor.copy(alpha = 0.4f),
            alignLeft = false
        )

        val armMid = Offset(
            (pivotScreen.x + tipScreen.x) * 0.5f - 10.dp.toPx(),
            (pivotScreen.y + tipScreen.y) * 0.5f - 18.dp.toPx()
        )
        drawSketchCalloutBadge(
            textMeasurer = textMeasurer,
            text = "L₂ ${TrebuchetCalculator.formatLength(l2, unitSystem)}",
            center = armMid,
            style = textStyle,
            bgColor = paperBg.copy(alpha = 0.94f),
            borderColor = armInk.copy(alpha = 0.65f),
            alignLeft = false
        )

        val shortMid = Offset(
            (pivotScreen.x + cwPinScreen.x) * 0.5f + 12.dp.toPx(),
            (pivotScreen.y + cwPinScreen.y) * 0.5f - 14.dp.toPx()
        )
        drawSketchCalloutBadge(
            textMeasurer = textMeasurer,
            text = "L₁ ${TrebuchetCalculator.formatLength(l1, unitSystem)}",
            center = shortMid,
            style = textStyle,
            bgColor = paperBg.copy(alpha = 0.94f),
            borderColor = armInk.copy(alpha = 0.65f),
            alignLeft = true
        )
    }
}

private fun DrawScope.drawSketchedTrajectoryView(
    spec: TrebuchetSpec,
    simulation: SimulationResult,
    frame: SimulationFrame?,
    unitSystem: UnitSystem,
    textMeasurer: TextMeasurer,
    inkColor: Color,
    frameInk: Color,
    armInk: Color,
    slingInk: Color,
    projectileInk: Color,
    labelColor: Color,
    mutedColor: Color,
    paperBg: Color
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

    // Hand-sketched ground datum
    drawSketchLine(
        start = Offset(14.dp.toPx(), groundY),
        end = Offset(size.width - 12.dp.toPx(), groundY),
        inkColor = inkColor.copy(alpha = 0.78f),
        strokeWidth = 1.5.dp.toPx(),
        bowPx = 0.9f
    )

    // Miniature sketched trebuchet
    val pivotScreen = toScreen(0.0, spec.pivotHeightM)
    val splay = spec.baseLengthM * 0.2
    drawSketchLine(toScreen(-splay, 0.0), pivotScreen, inkColor, 2.2.dp.toPx(), 0.5f)
    drawSketchLine(toScreen(splay, 0.0), pivotScreen, inkColor, 2.2.dp.toPx(), -0.5f)
    drawSketchLine(toScreen(-spec.baseLengthM * 0.5, 0.0), toScreen(spec.baseLengthM * 0.5, 0.0), frameInk, 2.8.dp.toPx(), 0.4f)

    val theta = frame?.thetaRad ?: Math.toRadians(48.0)
    val tipScreen = toScreen(-spec.longArmM * sin(theta), spec.pivotHeightM - spec.longArmM * cos(theta))
    val cwScreen = toScreen(spec.shortArmM * sin(theta), spec.pivotHeightM + spec.shortArmM * cos(theta))
    drawSketchLine(cwScreen, tipScreen, armInk, 2.8.dp.toPx(), 0.6f)
    drawCircle(color = inkColor, radius = 2.5.dp.toPx(), center = pivotScreen)

    // Sketched trajectory arc + subtle watercolor wash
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
                colors = listOf(slingInk.copy(alpha = 0.14f), Color.Transparent),
                startY = padTop,
                endY = groundY
            )
        )
        drawPath(
            path = path,
            color = slingInk,
            style = Stroke(
                width = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 6f))
            )
        )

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
            drawCircle(color = slingInk, radius = 3.dp.toPx(), center = apexScreen)
            val style = TextStyle(
                fontFamily = LoraSerifFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                color = labelColor
            )
            drawSketchCalloutBadge(
                textMeasurer = textMeasurer,
                text = "Apex ${TrebuchetCalculator.formatRange(simulation.maxHeightM, unitSystem)}",
                center = Offset(apexScreen.x, apexScreen.y - 14.dp.toPx()),
                style = style,
                bgColor = paperBg.copy(alpha = 0.92f),
                borderColor = inkColor.copy(alpha = 0.4f),
                alignLeft = false
            )
        }

        val landPt = toScreen(simulation.rangeM, 0.0)
        drawCircle(color = projectileInk.copy(alpha = 0.2f), radius = 9.dp.toPx(), center = landPt)
        drawCircle(color = projectileInk, radius = 4.5.dp.toPx(), center = landPt)
        val rangeStyle = TextStyle(
            fontFamily = LoraSerifFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
            color = projectileInk
        )
        drawSketchCalloutBadge(
            textMeasurer = textMeasurer,
            text = TrebuchetCalculator.formatRange(simulation.rangeM, unitSystem),
            center = Offset(landPt.x - 10.dp.toPx(), groundY + 16.dp.toPx()),
            style = rangeStyle,
            bgColor = paperBg.copy(alpha = 0.94f),
            borderColor = projectileInk.copy(alpha = 0.55f),
            alignLeft = false
        )
    }

    if (frame != null) {
        val pScreen = toScreen(frame.projectileX, frame.projectileY)
        drawSketchedProjectile(pScreen, 6.dp.toPx(), projectileInk, inkColor)
    }
}

/**
 * Draws an organic hand-inked double-pass stroke with slight pen bow and optional corner overshoot.
 */
private fun DrawScope.drawSketchLine(
    start: Offset,
    end: Offset,
    inkColor: Color,
    strokeWidth: Float,
    bowPx: Float = 1.0f,
    overshootPx: Float = 0f
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val tx = dx / len
    val ty = dy / len
    val nx = -ty
    val ny = tx

    val s = Offset(start.x - tx * overshootPx, start.y - ty * overshootPx)
    val e = Offset(end.x + tx * overshootPx, end.y + ty * overshootPx)
    val mid1 = Offset((s.x + e.x) * 0.5f + nx * bowPx, (s.y + e.y) * 0.5f + ny * bowPx)
    val mid2 = Offset((s.x + e.x) * 0.5f - nx * bowPx * 0.8f, (s.y + e.y) * 0.5f - ny * bowPx * 0.8f)

    val path1 = Path().apply {
        moveTo(s.x, s.y)
        quadraticTo(mid1.x, mid1.y, e.x, e.y)
    }
    val path2 = Path().apply {
        moveTo(s.x + nx * 0.6f, s.y + ny * 0.6f)
        quadraticTo(mid2.x, mid2.y, e.x - nx * 0.5f, e.y - ny * 0.5f)
    }
    drawPath(path1, color = inkColor, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
    drawPath(path2, color = inkColor.copy(alpha = 0.36f), style = Stroke(width = strokeWidth * 0.58f, cap = StrokeCap.Round))
}

private fun DrawScope.drawSketchedBeam(
    start: Offset,
    end: Offset,
    thicknessPx: Float,
    washColor: Color,
    inkColor: Color
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val nx = (-dy / len) * (thicknessPx * 0.5f)
    val ny = (dx / len) * (thicknessPx * 0.5f)

    val p1 = Offset(start.x + nx, start.y + ny)
    val p2 = Offset(end.x + nx, end.y + ny)
    val p3 = Offset(end.x - nx, end.y - ny)
    val p4 = Offset(start.x - nx, start.y - ny)

    val fillPath = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        lineTo(p4.x, p4.y)
        close()
    }
    drawPath(path = fillPath, color = washColor)

    // Hand-inked edges with subtle architectural corner overshoot
    val over = 2.dp.toPx()
    drawSketchLine(p1, p2, inkColor, 1.5.dp.toPx(), bowPx = 0.8f, overshootPx = over)
    drawSketchLine(p2, p3, inkColor, 1.4.dp.toPx(), bowPx = 0.4f, overshootPx = over * 0.6f)
    drawSketchLine(p3, p4, inkColor, 1.5.dp.toPx(), bowPx = -0.8f, overshootPx = over)
    drawSketchLine(p4, p1, inkColor, 1.4.dp.toPx(), bowPx = -0.4f, overshootPx = over * 0.6f)

    // Wood grain sketch dash
    drawLine(
        color = inkColor.copy(alpha = 0.24f),
        start = start,
        end = end,
        strokeWidth = 0.9.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
    )
}

private fun DrawScope.drawSketchedTaperedBeam(
    start: Offset,
    end: Offset,
    startThicknessPx: Float,
    endThicknessPx: Float,
    washColor: Color,
    inkColor: Color
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val ux = -dy / len
    val uy = dx / len
    val sHalf = startThicknessPx * 0.5f
    val eHalf = endThicknessPx * 0.5f

    val p1 = Offset(start.x + ux * sHalf, start.y + uy * sHalf)
    val p2 = Offset(end.x + ux * eHalf, end.y + uy * eHalf)
    val p3 = Offset(end.x - ux * eHalf, end.y - uy * eHalf)
    val p4 = Offset(start.x - ux * sHalf, start.y - uy * sHalf)

    val fillPath = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        lineTo(p4.x, p4.y)
        close()
    }
    drawPath(path = fillPath, color = washColor)

    val over = 2.dp.toPx()
    drawSketchLine(p1, p2, inkColor, 1.7.dp.toPx(), bowPx = 0.9f, overshootPx = over)
    drawSketchLine(p2, p3, inkColor, 1.4.dp.toPx(), bowPx = 0.3f, overshootPx = over * 0.5f)
    drawSketchLine(p3, p4, inkColor, 1.7.dp.toPx(), bowPx = -0.9f, overshootPx = over)
    drawSketchLine(p4, p1, inkColor, 1.4.dp.toPx(), bowPx = -0.3f, overshootPx = over * 0.5f)

    drawLine(
        color = inkColor.copy(alpha = 0.28f),
        start = start,
        end = end,
        strokeWidth = 0.9.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
    )
}

private fun DrawScope.drawSketchedProjectile(
    center: Offset,
    radiusPx: Float,
    washColor: Color,
    inkColor: Color
) {
    drawCircle(color = washColor.copy(alpha = 0.25f), radius = radiusPx * 1.4f, center = center)
    drawCircle(color = washColor, radius = radiusPx, center = center)
    // Loose double pen outline + crosshatch shadow crescent
    drawCircle(color = inkColor, radius = radiusPx, center = center, style = Stroke(width = 1.5.dp.toPx()))
    drawCircle(
        color = inkColor.copy(alpha = 0.4f),
        radius = radiusPx * 1.08f,
        center = Offset(center.x + 0.6f, center.y + 0.6f),
        style = Stroke(width = 0.8.dp.toPx())
    )
}

private fun DrawScope.drawSketchDimensionLine(
    start: Offset,
    end: Offset,
    tickPerp: Offset,
    color: Color
) {
    drawSketchLine(start, end, color, 1.1.dp.toPx(), bowPx = 0.5f)
    drawLine(
        color = color,
        start = Offset(start.x - tickPerp.x, start.y - tickPerp.y),
        end = Offset(start.x + tickPerp.x, start.y + tickPerp.y),
        strokeWidth = 1.3.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(end.x - tickPerp.x, end.y - tickPerp.y),
        end = Offset(end.x + tickPerp.x, end.y + tickPerp.y),
        strokeWidth = 1.3.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawSketchCalloutBadge(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    style: TextStyle,
    bgColor: Color,
    borderColor: Color,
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
            style = Stroke(width = 1.dp.toPx())
        )
    }
    drawText(textLayoutResult = result, topLeft = topLeft)
}
