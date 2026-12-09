package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.domain.calculator.TrebuchetCalculator
import com.example.domain.model.CutListItem
import com.example.domain.model.LaunchStatus
import com.example.domain.model.SimulationResult
import com.example.domain.model.TrebuchetSpec
import com.example.domain.model.UnitSystem
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

object BlueprintSharer {

    fun shareBlueprint(
        context: Context,
        spec: TrebuchetSpec,
        simulation: SimulationResult,
        cutList: List<CutListItem>,
        units: UnitSystem
    ) {
        val summaryText = buildSummaryText(spec, simulation, cutList, units)
        val subject = "Trebuchet Lab Sketch (${TrebuchetCalculator.formatLength(spec.totalArmM, units)} Arm)"

        val imageUri = runCatching {
            val dir = File(context.cacheDir, "blueprints").apply { mkdirs() }
            val outFile = File(dir, "trebuchet_blueprint.png")
            val bitmap = renderBlueprintBitmap(spec, simulation, units)
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            bitmap.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()

        val sendIntent = if (imageUri != null) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, summaryText)
                clipData = ClipData.newRawUri("Trebuchet Sketch Blueprint", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, summaryText)
            }
        }

        runCatching {
            val chooser = Intent.createChooser(sendIntent, "Share Trebuchet Sketch Plans")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "No sharing app available", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildSummaryText(
        spec: TrebuchetSpec,
        simulation: SimulationResult,
        cutList: List<CutListItem>,
        units: UnitSystem
    ): String {
        fun len(m: Double) = TrebuchetCalculator.formatLength(m, units)
        fun small(m: Double) = TrebuchetCalculator.formatSmallLength(m, units)
        fun mass(kg: Double) = TrebuchetCalculator.formatMass(kg, units)

        return buildString {
            appendLine("TREBUCHET LAB — SKETCHED BLUEPRINT & CUT LIST")
            appendLine("Profile: ${spec.profile.displayName} (${String.format("%.2f", spec.armRatio)}:1 Arm, ${String.format("%.0f", spec.massRatio)}:1 Mass)")
            appendLine()
            appendLine("KEY DIMENSIONS")
            appendLine("• Total Arm: ${len(spec.totalArmM)}  (L₁ ${len(spec.shortArmM)} / L₂ ${len(spec.longArmM)})")
            appendLine("• Pivot Height (H): ${len(spec.pivotHeightM)}")
            appendLine("• Sling Length (L_s): ${len(spec.slingLengthM)}")
            appendLine("• CW Hanger Drop: ${len(spec.cwHangerM)}")
            appendLine("• Base Footprint: ${len(spec.baseLengthM)} × ${len(spec.baseWidthM)}")
            appendLine("• Release Pin Angle: ${spec.releasePinAngleDeg.toInt()}°")
            appendLine("• Counterweight: ${mass(spec.cwMassKg)}  |  Projectile: ${mass(spec.projectileMassKg)}")
            appendLine()
            if (simulation.status == LaunchStatus.SUCCESS || simulation.status == LaunchStatus.GEOMETRY_COLLISION) {
                appendLine("SIMULATED PERFORMANCE")
                appendLine("• Est. Throw Range: ${TrebuchetCalculator.formatRange(simulation.rangeM, units)}")
                appendLine("• Launch Speed: ${TrebuchetCalculator.formatSpeed(simulation.launchSpeedMps, units)} @ ${String.format("%.1f", simulation.launchAngleDeg)}°")
                appendLine("• Energy Efficiency: ${String.format("%.0f", simulation.efficiencyPercent)}%")
                appendLine()
            }
            appendLine("LUMBER & HARDWARE CUT LIST")
            cutList.forEach { item ->
                appendLine("• ${item.quantity}× ${item.partName}: ${len(item.lengthM)} × ${small(item.widthM)} × ${small(item.thicknessM)}")
            }
        }.trim()
    }

    private fun renderBlueprintBitmap(
        spec: TrebuchetSpec,
        simulation: SimulationResult,
        units: UnitSystem
    ): Bitmap {
        val width = 1600
        val height = 1000
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Traditional Cyanotype Blueprint style matching app
        val paperColor = Color.parseColor("#0D3258")
        val gridMinorColor = Color.parseColor("#184573")
        val gridMajorColor = Color.parseColor("#2A629A")
        val inkColor = Color.parseColor("#F4F8FF")
        val frameWashColor = Color.parseColor("#26FFFFFF")
        val armWashColor = Color.parseColor("#387FD4FF")
        val sepiaInkColor = Color.parseColor("#7FD4FF")
        val slingColor = Color.parseColor("#B5E7FF")
        val projColor = Color.parseColor("#FFFFFF")
        val mutedInk = Color.parseColor("#A8C6E6")

        canvas.drawColor(paperColor)

        // Blueprint grid
        val minorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gridMinorColor; strokeWidth = 1.2f }
        val majorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gridMajorColor; strokeWidth = 1.8f }
        val step = 40f
        var ix = 0
        var gx = step
        while (gx < width) {
            ix++
            canvas.drawLine(gx, 0f, gx, height.toFloat(), if (ix % 4 == 0) majorPaint else minorPaint)
            gx += step
        }
        var iy = 0
        var gy = step
        while (gy < height) {
            iy++
            canvas.drawLine(0f, gy, width.toFloat(), gy, if (iy % 4 == 0) majorPaint else minorPaint)
            gy += step
        }

        // Blueprint drafting margin rule & crisp white border
        val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#667FD4FF")
            strokeWidth = 3f
        }
        canvas.drawLine(64f, 24f, 64f, height - 24f, marginPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        canvas.drawRect(24f, 24f, width - 24f, height - 24f, borderPaint)

        // Header block
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 36f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sepiaInkColor
            textSize = 22f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("TREBUCHET LAB  •  FIELD SKETCH & PLANS", 88f, 78f, titlePaint)
        canvas.drawText(
            "${spec.profile.displayName.uppercase()}   |   ARM ${String.format("%.2f", spec.armRatio)}:1   |   MASS ${String.format("%.0f", spec.massRatio)}:1",
            88f,
            114f,
            subPaint
        )

        // Scale trebuchet
        val l1 = spec.shortArmM
        val l2 = spec.longArmM
        val h = spec.pivotHeightM
        val ls = spec.slingLengthM
        val lcw = spec.cwHangerM
        val baseL = spec.baseLengthM

        val worldWidth = max(baseL * 1.35, (l2 + ls * 0.65) * 1.45)
        val worldHeight = max(h + l2 * 0.95, h + l1 + lcw * 0.4) * 1.18

        val drawTop = 145f
        val drawBottom = 770f
        val usableW = width - 190f
        val usableH = drawBottom - drawTop
        val scale = minOf(usableW / worldWidth.toFloat(), usableH / worldHeight.toFloat())

        val originX = width * 0.48f
        val groundY = drawBottom

        fun sx(wx: Double) = originX + (wx * scale).toFloat()
        fun sy(wy: Double) = groundY - (wy * scale).toFloat()

        // Ground line + hatch ticks
        val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            strokeWidth = 3.5f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(82f, groundY, width - 64f, groundY, inkPaint)
        val hatchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            setAlpha(110)
            strokeWidth = 2f
        }
        var hx = 96f
        while (hx < width - 76f) {
            canvas.drawLine(hx, groundY, hx - 12f, groundY + 14f, hatchPaint)
            hx += 22f
        }

        // Base & A-frame beams
        val baseBeamH = max(spec.beamDepthM * 0.85, h * 0.045)
        val splay = baseL * 0.19
        val px = sx(0.0)
        val py = sy(h)

        fun drawInkBeam(x1: Float, y1: Float, x2: Float, y2: Float, thick: Float, wash: Int) {
            val dx = x2 - x1
            val dy = y2 - y1
            val len = hypot(dx, dy).coerceAtLeast(1f)
            val nx = (-dy / len) * (thick * 0.5f)
            val ny = (dx / len) * (thick * 0.5f)
            val p = Path().apply {
                moveTo(x1 + nx, y1 + ny)
                lineTo(x2 + nx, y2 + ny)
                lineTo(x2 - nx, y2 - ny)
                lineTo(x1 - nx, y1 - ny)
                close()
            }
            val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = wash; style = Paint.Style.FILL }
            val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkColor; style = Paint.Style.STROKE; strokeWidth = 3.2f }
            canvas.drawPath(p, fillP)
            canvas.drawPath(p, strokeP)
        }

        drawInkBeam(sx(-splay), sy(baseBeamH * 0.5), px, py, 16f, frameWashColor)
        drawInkBeam(sx(splay), sy(baseBeamH * 0.5), px, py, 16f, frameWashColor)
        drawInkBeam(sx(-baseL * 0.56), sy(baseBeamH * 0.5), sx(baseL * 0.44), sy(baseBeamH * 0.5), 20f, frameWashColor)

        val theta = Math.toRadians(48.0)
        val alpha = Math.toRadians(-82.0)
        val tipWx = -l2 * sin(theta)
        val tipWy = h - l2 * cos(theta)
        val cwPinWx = l1 * sin(theta)
        val cwPinWy = h + l1 * cos(theta)

        drawInkBeam(sx(cwPinWx), sy(cwPinWy), sx(tipWx), sy(tipWy), 20f, armWashColor)

        // Counterweight hopper
        val cwCenterX = sx(cwPinWx)
        val cwCenterY = sy(cwPinWy - lcw)
        canvas.drawLine(sx(cwPinWx), sy(cwPinWy), cwCenterX, cwCenterY, inkPaint)

        val boxW = (l1 * 0.72 * scale).toFloat().coerceIn(50f, 120f)
        val boxH = (l1 * 0.65 * scale).toFloat().coerceIn(46f, 110f)
        val cwRect = RectF(cwCenterX - boxW / 2f, cwCenterY - boxH * 0.35f, cwCenterX + boxW / 2f, cwCenterY + boxH * 0.65f)
        val cwFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = armWashColor; style = Paint.Style.FILL }
        val cwBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkColor; style = Paint.Style.STROKE; strokeWidth = 3.5f }
        canvas.drawRoundRect(cwRect, 6f, 6f, cwFillPaint)
        canvas.drawRoundRect(cwRect, 6f, 6f, cwBorderPaint)

        // Sling & projectile
        val projWx = tipWx - ls * sin(alpha)
        val projWy = tipWy - ls * cos(alpha)
        val slingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slingColor; strokeWidth = 4f }
        canvas.drawLine(sx(tipWx), sy(tipWy), sx(projWx), sy(projWy), slingPaint)

        val projPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = projColor; style = Paint.Style.FILL }
        canvas.drawCircle(sx(projWx), sy(projWy), 12f, projPaint)
        canvas.drawCircle(sx(projWx), sy(projWy), 12f, cwBorderPaint)

        canvas.drawCircle(px, py, 9f, inkPaint)
        canvas.drawCircle(sx(cwPinWx), sy(cwPinWy), 6f, inkPaint)

        if (simulation.trajectoryPoints.size > 1) {
            val trajPath = Path()
            simulation.trajectoryPoints.forEachIndexed { idx, (tx, ty) ->
                if (idx == 0) trajPath.moveTo(sx(tx), sy(ty)) else trajPath.lineTo(sx(tx), sy(ty))
            }
            val trajPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = projColor
                setAlpha(155)
                style = Paint.Style.STROKE
                strokeWidth = 4f
                pathEffect = DashPathEffect(floatArrayOf(16f, 12f), 0f)
            }
            canvas.drawPath(trajPath, trajPaint)
        }

        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 22f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("H ${TrebuchetCalculator.formatLength(h, units)}", sx(splay) + 28f, (groundY + py) * 0.5f, dimPaint)
        canvas.drawText("L₂ ${TrebuchetCalculator.formatLength(l2, units)}", (px + sx(tipWx)) * 0.5f - 60f, (py + sy(tipWy)) * 0.5f - 28f, dimPaint)
        canvas.drawText("Base ${TrebuchetCalculator.formatLength(baseL, units)} × ${TrebuchetCalculator.formatLength(spec.baseWidthM, units)}", sx(0.0) - 140f, groundY + 38f, dimPaint)

        // Bottom Spec Strip
        val stripRect = RectF(82f, 830f, width - 48f, 956f)
        val stripFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#10375E")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(stripRect, 10f, 10f, stripFill)
        canvas.drawRoundRect(stripRect, 10f, 10f, borderPaint)

        val cellLabels = listOf(
            "TOTAL ARM" to TrebuchetCalculator.formatLength(spec.totalArmM, units),
            "SHORT / LONG" to "${TrebuchetCalculator.formatLength(l1, units)} / ${TrebuchetCalculator.formatLength(l2, units)}",
            "SLING / PIN" to "${TrebuchetCalculator.formatLength(ls, units)} @ ${spec.releasePinAngleDeg.toInt()}°",
            "CW / AMMO" to "${TrebuchetCalculator.formatMass(spec.cwMassKg, units)} / ${TrebuchetCalculator.formatMass(spec.projectileMassKg, units)}",
            "EST. RANGE" to if (simulation.status == LaunchStatus.SUCCESS || simulation.status == LaunchStatus.GEOMETRY_COLLISION) {
                TrebuchetCalculator.formatRange(simulation.rangeM, units)
            } else "—"
        )
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 24f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val cellWidth = (stripRect.width() - 48f) / cellLabels.size
        cellLabels.forEachIndexed { idx, (label, value) ->
            val cx = stripRect.left + 28f + idx * cellWidth
            canvas.drawText(label, cx, stripRect.top + 44f, labelPaint)
            val maxTextW = cellWidth - 20f
            var fittedSize = 23f
            valuePaint.textSize = fittedSize
            while (fittedSize > 14f && valuePaint.measureText(value) > maxTextW) {
                fittedSize -= 1f
                valuePaint.textSize = fittedSize
            }
            canvas.drawText(value, cx, stripRect.top + 88f, valuePaint)
        }

        return bitmap
    }
}
