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
        val subject = "Trebuchet Lab Blueprint (${TrebuchetCalculator.formatLength(spec.totalArmM, units)} Arm)"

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
                clipData = ClipData.newRawUri("Trebuchet Blueprint", imageUri)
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
            val chooser = Intent.createChooser(sendIntent, "Share Trebuchet Blueprint")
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
            appendLine("TREBUCHET LAB — BLUEPRINT & CUT LIST")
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

        // Blueprint slate background
        val bgColor = Color.parseColor("#16232E")
        val gridColor = Color.parseColor("#25394A")
        val borderColor = Color.parseColor("#4B6D87")
        val frameColor = Color.parseColor("#74BCE3")
        val armColor = Color.parseColor("#E5A93C")
        val slingColor = Color.parseColor("#63C7AC")
        val projColor = Color.parseColor("#FF7A70")
        val inkColor = Color.parseColor("#F4EFE6")
        val mutedColor = Color.parseColor("#9DB0C0")

        canvas.drawColor(bgColor)

        // Drafting grid
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gridColor
            strokeWidth = 1.5f
        }
        val gridStep = 50f
        var gx = gridStep
        while (gx < width) {
            canvas.drawLine(gx, 0f, gx, height.toFloat(), gridPaint)
            gx += gridStep
        }
        var gy = gridStep
        while (gy < height) {
            canvas.drawLine(0f, gy, width.toFloat(), gy, gridPaint)
            gy += gridStep
        }

        // Outer technical border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRect(24f, 24f, width - 24f, height - 24f, borderPaint)

        // Header block
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = armColor
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("TREBUCHET LAB  •  MODEL BLUEPRINT", 56f, 78f, titlePaint)
        canvas.drawText(
            "${spec.profile.displayName.uppercase()}   |   ARM ${String.format("%.2f", spec.armRatio)}:1   |   MASS ${String.format("%.0f", spec.massRatio)}:1",
            56f,
            112f,
            subPaint
        )

        // Scale trebuchet inside main schematic region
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
        val usableW = width - 160f
        val usableH = drawBottom - drawTop
        val scale = minOf(usableW / worldWidth.toFloat(), usableH / worldHeight.toFloat())

        val originX = width * 0.47f
        val groundY = drawBottom

        fun sx(wx: Double) = originX + (wx * scale).toFloat()
        fun sy(wy: Double) = groundY - (wy * scale).toFloat()

        // Ground line
        val groundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            strokeWidth = 3f
        }
        canvas.drawLine(64f, groundY, width - 64f, groundY, groundPaint)

        // Base beam
        val baseBeamH = max(spec.beamDepthM * 0.85, h * 0.045)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameColor
            strokeWidth = 12f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(
            sx(-baseL * 0.56), sy(baseBeamH * 0.5),
            sx(baseL * 0.44), sy(baseBeamH * 0.5),
            framePaint
        )

        // A-Frame uprights
        val splay = baseL * 0.19
        val px = sx(0.0)
        val py = sy(h)
        framePaint.strokeWidth = 9f
        canvas.drawLine(sx(-splay), sy(baseBeamH * 0.5), px, py, framePaint)
        canvas.drawLine(sx(splay), sy(baseBeamH * 0.5), px, py, framePaint)
        framePaint.strokeWidth = 6f
        canvas.drawLine(sx(-splay * 0.55), sy(h * 0.45), sx(splay * 0.55), sy(h * 0.45), framePaint)

        // Cocked arm
        val theta = Math.toRadians(48.0)
        val alpha = Math.toRadians(-82.0)
        val tipWx = -l2 * sin(theta)
        val tipWy = h - l2 * cos(theta)
        val cwPinWx = l1 * sin(theta)
        val cwPinWy = h + l1 * cos(theta)

        val armPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = armColor
            strokeWidth = 13f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(sx(cwPinWx), sy(cwPinWy), sx(tipWx), sy(tipWy), armPaint)

        // Counterweight basket
        val cwCenterX = sx(cwPinWx)
        val cwCenterY = sy(cwPinWy - lcw)
        val hangerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = armColor
            strokeWidth = 5f
        }
        canvas.drawLine(sx(cwPinWx), sy(cwPinWy), cwCenterX, cwCenterY, hangerPaint)

        val boxW = (l1 * 0.72 * scale).toFloat().coerceIn(48f, 120f)
        val boxH = (l1 * 0.65 * scale).toFloat().coerceIn(44f, 110f)
        val cwRect = RectF(cwCenterX - boxW / 2f, cwCenterY - boxH * 0.35f, cwCenterX + boxW / 2f, cwCenterY + boxH * 0.65f)
        val cwFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B2D18")
            style = Paint.Style.FILL
        }
        val cwBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = armColor
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(cwRect, 8f, 8f, cwFillPaint)
        canvas.drawRoundRect(cwRect, 8f, 8f, cwBorderPaint)

        // Sling & projectile
        val projWx = tipWx - ls * sin(alpha)
        val projWy = tipWy - ls * cos(alpha)
        val slingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slingColor
            strokeWidth = 4.5f
        }
        canvas.drawLine(sx(tipWx), sy(tipWy), sx(projWx), sy(projWy), slingPaint)

        val projPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = projColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(sx(projWx), sy(projWy), 12f, projPaint)

        // Pivot circles
        val pivotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkColor }
        canvas.drawCircle(px, py, 9f, pivotPaint)
        canvas.drawCircle(sx(cwPinWx), sy(cwPinWy), 6f, pivotPaint)

        // Dashed trajectory preview
        if (simulation.trajectoryPoints.size > 1) {
            val trajPath = Path()
            simulation.trajectoryPoints.forEachIndexed { idx, (tx, ty) ->
                if (idx == 0) trajPath.moveTo(sx(tx), sy(ty)) else trajPath.lineTo(sx(tx), sy(ty))
            }
            val trajPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = projColor
                setAlpha(150)
                style = Paint.Style.STROKE
                strokeWidth = 4f
                pathEffect = DashPathEffect(floatArrayOf(16f, 12f), 0f)
            }
            canvas.drawPath(trajPath, trajPaint)
        }

        // Dimension annotations
        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("H ${TrebuchetCalculator.formatLength(h, units)}", sx(splay) + 28f, (groundY + py) * 0.5f, dimPaint)
        canvas.drawText("L₂ ${TrebuchetCalculator.formatLength(l2, units)}", (px + sx(tipWx)) * 0.5f - 60f, (py + sy(tipWy)) * 0.5f - 28f, dimPaint)
        canvas.drawText("Base ${TrebuchetCalculator.formatLength(baseL, units)} × ${TrebuchetCalculator.formatLength(spec.baseWidthM, units)}", sx(0.0) - 140f, groundY + 34f, dimPaint)

        // Bottom Spec Strip
        val stripRect = RectF(48f, 830f, width - 48f, 956f)
        val stripFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D2E3C")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(stripRect, 14f, 14f, stripFill)
        canvas.drawRoundRect(stripRect, 14f, 14f, borderPaint)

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
            color = mutedColor
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 24f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val cellWidth = (stripRect.width() - 48f) / cellLabels.size
        cellLabels.forEachIndexed { idx, (label, value) ->
            val cx = stripRect.left + 28f + idx * cellWidth
            canvas.drawText(label, cx, stripRect.top + 44f, labelPaint)
            canvas.drawText(value, cx, stripRect.top + 88f, valuePaint)
        }

        return bitmap
    }
}
