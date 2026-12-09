package com.example.domain.calculator

import com.example.domain.model.BuildStep
import com.example.domain.model.CutListItem
import com.example.domain.model.ScalePreset
import com.example.domain.model.TrebuchetParam
import com.example.domain.model.TrebuchetRatioProfile
import com.example.domain.model.TrebuchetSpec
import com.example.domain.model.UnitSystem
import com.example.domain.physics.TrebuchetPhysics
import kotlin.math.pow

object TrebuchetCalculator {

    // Reference Desktop Model: Short arm = 0.06m (6cm), Total Arm = 0.30m (30cm), CW = 0.50kg
    private const val REF_SHORT_ARM_M = 0.06
    private const val REF_CW_MASS_KG = 0.50

    private const val MIN_SHORT_ARM_M = 0.025
    private const val MAX_SHORT_ARM_M = 1.00

    fun createFromPreset(
        preset: ScalePreset,
        profile: TrebuchetRatioProfile = TrebuchetRatioProfile.CLASSIC_4_TO_1,
        syncProportions: Boolean = true
    ): TrebuchetSpec {
        val shortArm = preset.totalArmM / (1.0 + profile.longToShort)
        return buildScaledSpec(
            shortArmM = shortArm,
            profile = profile,
            releasePinAngleDeg = 36.0,
            syncProportions = syncProportions
        )
    }

    fun buildScaledSpec(
        shortArmM: Double,
        profile: TrebuchetRatioProfile,
        releasePinAngleDeg: Double = 36.0,
        syncProportions: Boolean = true
    ): TrebuchetSpec {
        val u = shortArmM.coerceIn(MIN_SHORT_ARM_M, MAX_SHORT_ARM_M)
        val scaleCube = (u / REF_SHORT_ARM_M).pow(3.0)
        val cwMass = (REF_CW_MASS_KG * scaleCube).coerceIn(0.05, 500.0)
        val projectileMass = (cwMass / profile.cwToProjectileRatio).coerceIn(0.0005, 15.0)
        val longArm = u * profile.longToShort
        return TrebuchetSpec(
            shortArmM = u,
            longArmM = longArm,
            pivotHeightM = u * profile.pivotHeightRatio,
            slingLengthM = longArm * profile.slingToLongRatio,
            cwHangerM = u * profile.hangerToShortRatio,
            baseLengthM = u * profile.baseLengthToShortRatio,
            baseWidthM = u * profile.baseWidthToShortRatio,
            cwMassKg = cwMass,
            projectileMassKg = projectileMass,
            releasePinAngleDeg = releasePinAngleDeg.coerceIn(15.0, 65.0),
            profile = profile,
            syncProportions = syncProportions
        )
    }

    /**
     * Updates [spec] when the user modifies [param] to [newSiValue].
     * When syncProportions is true, EVERY dimension and mass updates coherently!
     */
    fun updateParameter(
        spec: TrebuchetSpec,
        param: TrebuchetParam,
        newSiValue: Double
    ): TrebuchetSpec {
        val safeVal = newSiValue.coerceAtLeast(1e-4)
        val p = spec.profile

        if (!spec.syncProportions && param != TrebuchetParam.TARGET_RANGE && param != TrebuchetParam.TOTAL_ARM) {
            return when (param) {
                TrebuchetParam.SHORT_ARM -> spec.copy(shortArmM = safeVal.coerceIn(0.02, 2.0))
                TrebuchetParam.LONG_ARM -> spec.copy(longArmM = safeVal.coerceIn(0.05, 6.0))
                TrebuchetParam.PIVOT_HEIGHT -> spec.copy(pivotHeightM = safeVal.coerceIn(0.05, 5.0))
                TrebuchetParam.SLING_LENGTH -> spec.copy(slingLengthM = safeVal.coerceIn(0.03, 5.0))
                TrebuchetParam.COUNTERWEIGHT_HANGER -> spec.copy(cwHangerM = safeVal.coerceIn(0.02, 2.0))
                TrebuchetParam.BASE_LENGTH -> spec.copy(baseLengthM = safeVal.coerceIn(0.10, 8.0))
                TrebuchetParam.BASE_WIDTH -> spec.copy(baseWidthM = safeVal.coerceIn(0.05, 4.0))
                TrebuchetParam.COUNTERWEIGHT_MASS -> spec.copy(cwMassKg = safeVal.coerceIn(0.02, 500.0))
                TrebuchetParam.PROJECTILE_MASS -> spec.copy(projectileMassKg = safeVal.coerceIn(0.0005, 20.0))
                TrebuchetParam.RELEASE_PIN_ANGLE -> spec.copy(releasePinAngleDeg = safeVal.coerceIn(15.0, 65.0))
                TrebuchetParam.TOTAL_ARM, TrebuchetParam.TARGET_RANGE -> spec
            }
        }

        if (param == TrebuchetParam.RELEASE_PIN_ANGLE) {
            return spec.copy(releasePinAngleDeg = safeVal.coerceIn(15.0, 65.0))
        }

        if (param == TrebuchetParam.TARGET_RANGE) {
            return solveSpecForTargetRange(
                targetRangeM = safeVal.coerceIn(1.0, 120.0),
                profile = p,
                releasePinAngleDeg = spec.releasePinAngleDeg,
                syncProportions = spec.syncProportions
            )
        }

        // Compute new master shortArmM (u) from whichever parameter the user edited!
        val newU = when (param) {
            TrebuchetParam.SHORT_ARM -> safeVal
            TrebuchetParam.LONG_ARM -> safeVal / p.longToShort
            TrebuchetParam.TOTAL_ARM -> safeVal / (1.0 + p.longToShort)
            TrebuchetParam.PIVOT_HEIGHT -> safeVal / p.pivotHeightRatio
            TrebuchetParam.SLING_LENGTH -> safeVal / (p.longToShort * p.slingToLongRatio)
            TrebuchetParam.COUNTERWEIGHT_HANGER -> safeVal / p.hangerToShortRatio
            TrebuchetParam.BASE_LENGTH -> safeVal / p.baseLengthToShortRatio
            TrebuchetParam.BASE_WIDTH -> safeVal / p.baseWidthToShortRatio
            TrebuchetParam.COUNTERWEIGHT_MASS -> {
                REF_SHORT_ARM_M * (safeVal / REF_CW_MASS_KG).pow(1.0 / 3.0)
            }
            TrebuchetParam.PROJECTILE_MASS -> {
                val targetCw = safeVal * p.cwToProjectileRatio
                REF_SHORT_ARM_M * (targetCw / REF_CW_MASS_KG).pow(1.0 / 3.0)
            }
            TrebuchetParam.RELEASE_PIN_ANGLE, TrebuchetParam.TARGET_RANGE -> spec.shortArmM
        }

        return buildScaledSpec(
            shortArmM = newU,
            profile = p,
            releasePinAngleDeg = spec.releasePinAngleDeg,
            syncProportions = spec.syncProportions
        )
    }

    fun switchProfile(
        spec: TrebuchetSpec,
        newProfile: TrebuchetRatioProfile
    ): TrebuchetSpec {
        // Keep total arm length steady while adapting proportions to the new profile
        val newShortArm = spec.totalArmM / (1.0 + newProfile.longToShort)
        return buildScaledSpec(
            shortArmM = newShortArm,
            profile = newProfile,
            releasePinAngleDeg = spec.releasePinAngleDeg,
            syncProportions = spec.syncProportions
        )
    }

    private fun solveSpecForTargetRange(
        targetRangeM: Double,
        profile: TrebuchetRatioProfile,
        releasePinAngleDeg: Double,
        syncProportions: Boolean
    ): TrebuchetSpec {
        var low = MIN_SHORT_ARM_M
        var high = MAX_SHORT_ARM_M
        var bestSpec = buildScaledSpec(0.12, profile, releasePinAngleDeg, syncProportions)

        repeat(22) {
            val mid = 0.5 * (low + high)
            val candidate = buildScaledSpec(mid, profile, releasePinAngleDeg, syncProportions)
            val result = TrebuchetPhysics.simulate(candidate, computeOptimalPin = false)
            bestSpec = candidate
            if (result.rangeM < targetRangeM) {
                low = mid
            } else {
                high = mid
            }
        }
        return bestSpec
    }

    fun generateCutList(
        spec: TrebuchetSpec,
        units: UnitSystem = UnitSystem.IMPERIAL
    ): List<CutListItem> {
        val t = spec.beamThicknessM
        val d = spec.beamDepthM
        val frameStock = (t * 1.15).coerceAtLeast(0.012)
        val uprightW = (d * 0.95).coerceAtLeast(0.018)

        return listOf(
            CutListItem(
                partName = "Throwing Arm Beam",
                quantity = 1,
                lengthM = spec.totalArmM,
                widthM = d,
                thicknessM = t,
                materialNote = "Straight-grain hardwood (oak/ash/maple). Drill axle hole at ${formatLength(spec.shortArmM, units)} from CW end."
            ),
            CutListItem(
                partName = "Base Side Rails",
                quantity = 2,
                lengthM = spec.baseLengthM,
                widthM = uprightW,
                thicknessM = frameStock,
                materialNote = "Parallel bottom runners supporting the A-frame and trough."
            ),
            CutListItem(
                partName = "Base End & Center Crossbars",
                quantity = 3,
                lengthM = spec.baseWidthM,
                widthM = uprightW,
                thicknessM = frameStock,
                materialNote = "Connects side rails cleanly at front, axle center, and rear."
            ),
            CutListItem(
                partName = "A-Frame Angled Uprights",
                quantity = 4,
                lengthM = spec.uprightLengthM,
                widthM = uprightW,
                thicknessM = frameStock,
                materialNote = "Two triangular A-frames spaced apart to let the counterweight swing freely between them."
            ),
            CutListItem(
                partName = "Sling Guide Trough",
                quantity = 1,
                lengthM = spec.baseLengthM * 0.72,
                widthM = spec.beamDepthM * 1.6,
                thicknessM = frameStock * 0.5,
                materialNote = "Smooth center chute along base floor so the pouch slides without snagging."
            ),
            CutListItem(
                partName = "CW Hanger Struts / Box Sides",
                quantity = 2,
                lengthM = spec.cwHangerM,
                widthM = uprightW * 0.9,
                thicknessM = t * 0.85,
                materialNote = "Hangs from the short-arm pivot pin; supports the counterweight basket."
            ),
            CutListItem(
                partName = "Main Steel Axle & CW Pin",
                quantity = 2,
                lengthM = spec.baseWidthM * 0.95,
                widthM = spec.axleDiameterM,
                thicknessM = spec.axleDiameterM,
                materialNote = "Steel rod or hardwood dowel; lubricate pivot bore for low friction."
            )
        )
    }

    fun generateBuildSteps(spec: TrebuchetSpec, units: UnitSystem): List<BuildStep> {
        fun len(m: Double) = formatLength(m, units)
        fun small(m: Double) = formatSmallLength(m, units)
        fun mass(kg: Double) = formatMass(kg, units)

        return listOf(
            BuildStep(
                stepNumber = 1,
                title = "Cut & Drill the Throwing Arm",
                instruction = "Cut one straight beam to the full arm length. Measure from the counterweight end and drill the main axle pivot hole squarely through the beam's side. Drill a second smaller hole near the counterweight end for the hinged weight pin.",
                dimensionCallout = "Total: ${len(spec.totalArmM)}  •  Pivot @ ${len(spec.shortArmM)} from CW end  •  Long side: ${len(spec.longArmM)}",
                proTip = "Taper the last 40% of the long arm slightly toward the tip to cut rotational inertia and boost launch speed."
            ),
            BuildStep(
                stepNumber = 2,
                title = "Assemble the Base Frame & Trough",
                instruction = "Join the two side rails with three crossbars to build a rigid rectangle. Attach a smooth central trough strip down the middle floor so the projectile pouch glides smoothly during early acceleration.",
                dimensionCallout = "Footprint: ${len(spec.baseLengthM)} × ${len(spec.baseWidthM)}  •  Stock: ${small(spec.beamDepthM)}",
                proTip = "Keep the inner gap wider than your counterweight box so it never rubs the frame."
            ),
            BuildStep(
                stepNumber = 3,
                title = "Erect the Twin A-Frame Uprights",
                instruction = "Fasten two matching A-frame triangles vertically onto the base rails, centered slightly forward of the base midpoint. Drill aligned axle holes at the top apex of both A-frames.",
                dimensionCallout = "Pivot Height: ${len(spec.pivotHeightM)}  •  Uprights (×4): ${len(spec.uprightLengthM)}  •  Axle Ø: ${small(spec.axleDiameterM)}",
                proTip = "Add triangular corner gussets at the base joints—the axle carries heavy downward shock when the arm whips."
            ),
            BuildStep(
                stepNumber = 4,
                title = "Hang the Pivoting Counterweight",
                instruction = "Build a compact weight basket or pouch suspended by two hanger arms from the short-arm pivot pin. Fill with dense weights (steel washers, lead shot, sandbags, or coins) to match the target counterweight mass.",
                dimensionCallout = "Hanger Drop: ${len(spec.cwHangerM)}  •  CW Mass: ${mass(spec.cwMassKg)}  •  Clearance: ${len(spec.cwGroundClearanceM)}",
                proTip = "A hinged counterweight falls straighter than a fixed weight, transferring up to 30% more energy into the projectile."
            ),
            BuildStep(
                stepNumber = 5,
                title = "Rig the Sling & Release Pin",
                instruction = "Tie one end of the braided cord securely to the long-arm tip. Attach a leather or fabric pouch in the middle, and tie a small key-ring or loop to the free end. Drive a smooth headless pin into the arm tip angled forward.",
                dimensionCallout = "Sling Length (folded): ${len(spec.slingLengthM)}  •  Pin Angle: ${spec.releasePinAngleDeg.toInt()}°  •  Ammo: ${mass(spec.projectileMassKg)}",
                proTip = "To tune your throw: bend the release pin slightly flatter (larger angle) if shots go too high, or steeper if shots dive early."
            ),
            BuildStep(
                stepNumber = 6,
                title = "Install Trigger & Test Fire",
                instruction = "Fit a simple hook-and-pin trigger latch near the rear crossbar to hold the long arm cocked down safely. Always load the projectile into the trough with the sling pulled taut before releasing the trigger.",
                dimensionCallout = "Target Ratio: ${String.format("%.1f", spec.armRatio)}:1 Arm  •  ${String.format("%.0f", spec.massRatio)}:1 Mass",
                proTip = "Never dry-fire without a projectile—without payload resistance, all counterweight energy slams directly into the frame."
            )
        )
    }

    fun formatMixedFraction(value: Double, maxDenom: Int = 16): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        val sign = if (value < 0.0) "-" else ""
        val absVal = kotlin.math.abs(value)
        var totalTicks = kotlin.math.round(absVal * maxDenom).toLong()
        if (totalTicks == 0L && absVal > 0.0) {
            totalTicks = 1L
        }
        val whole = totalTicks / maxDenom
        val rem = totalTicks % maxDenom
        if (rem == 0L) return "$sign$whole"
        val g = gcd(rem, maxDenom.toLong())
        val num = rem / g
        val den = maxDenom / g
        return if (whole == 0L) "$sign$num/$den" else "$sign$whole $num/$den"
    }

    private fun gcd(a: Long, b: Long): Long {
        var x = a
        var y = b
        while (y != 0L) {
            val t = x % y
            x = y
            y = t
        }
        return if (x == 0L) 1L else x
    }

    fun parseFractionOrDouble(raw: String): Double? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val mixedMatch = Regex("""^\s*(\d+)\s*[-\s]\s*(\d+)\s*/\s*(\d+)\s*$""").matchEntire(cleaned)
        if (mixedMatch != null) {
            val whole = mixedMatch.groupValues[1].toDoubleOrNull() ?: return null
            val num = mixedMatch.groupValues[2].toDoubleOrNull() ?: return null
            val den = mixedMatch.groupValues[3].toDoubleOrNull() ?: return null
            if (den <= 0.0) return null
            return whole + (num / den)
        }
        val fracMatch = Regex("""^\s*(\d+(?:\.\d+)?)\s*/\s*(\d+(?:\.\d+)?)\s*$""").matchEntire(cleaned)
        if (fracMatch != null) {
            val num = fracMatch.groupValues[1].toDoubleOrNull() ?: return null
            val den = fracMatch.groupValues[2].toDoubleOrNull() ?: return null
            if (den <= 0.0) return null
            return num / den
        }
        return cleaned.replace(",", ".").toDoubleOrNull()
    }

    fun formatParamDisplay(param: TrebuchetParam, displayValue: Double, units: UnitSystem): String {
        return when (param) {
            TrebuchetParam.RELEASE_PIN_ANGLE -> kotlin.math.round(displayValue).toInt().toString()
            else -> formatMixedFraction(displayValue, maxDenom = 4)
        }
    }

    fun formatLength(meters: Double, units: UnitSystem): String = when (units) {
        UnitSystem.METRIC -> "${formatMixedFraction(meters * 100.0, maxDenom = 4)} cm"
        UnitSystem.IMPERIAL -> "${formatMixedFraction(meters * 39.3700787, maxDenom = 4)} in"
    }

    fun formatSmallLength(meters: Double, units: UnitSystem): String = when (units) {
        UnitSystem.METRIC -> "${formatMixedFraction(meters * 1000.0, maxDenom = 4)} mm"
        UnitSystem.IMPERIAL -> "${formatMixedFraction(meters * 39.3700787, maxDenom = 4)} in"
    }

    fun formatMass(kg: Double, units: UnitSystem): String = when (units) {
        UnitSystem.METRIC -> if (kg < 1.0) "${formatMixedFraction(kg * 1000.0, maxDenom = 4)} g" else "${formatMixedFraction(kg, maxDenom = 4)} kg"
        UnitSystem.IMPERIAL -> {
            val lb = kg * 2.20462262
            if (lb < 1.0) "${formatMixedFraction(lb * 16.0, maxDenom = 4)} oz" else "${formatMixedFraction(lb, maxDenom = 4)} lb"
        }
    }

    fun formatRange(meters: Double, units: UnitSystem): String = when (units) {
        UnitSystem.METRIC -> "${formatMixedFraction(meters, maxDenom = 4)} m"
        UnitSystem.IMPERIAL -> "${formatMixedFraction(meters * 3.2808399, maxDenom = 4)} ft"
    }

    fun formatSpeed(mps: Double, units: UnitSystem): String = when (units) {
        UnitSystem.METRIC -> "${formatMixedFraction(mps, maxDenom = 4)} m/s"
        UnitSystem.IMPERIAL -> "${formatMixedFraction(mps * 3.2808399, maxDenom = 4)} ft/s"
    }

    fun toDisplayNumber(param: TrebuchetParam, spec: TrebuchetSpec, units: UnitSystem, currentRangeM: Double): Double {
        return when (param) {
            TrebuchetParam.TOTAL_ARM -> lengthToDisplay(spec.totalArmM, units)
            TrebuchetParam.SHORT_ARM -> lengthToDisplay(spec.shortArmM, units)
            TrebuchetParam.LONG_ARM -> lengthToDisplay(spec.longArmM, units)
            TrebuchetParam.PIVOT_HEIGHT -> lengthToDisplay(spec.pivotHeightM, units)
            TrebuchetParam.SLING_LENGTH -> lengthToDisplay(spec.slingLengthM, units)
            TrebuchetParam.COUNTERWEIGHT_HANGER -> lengthToDisplay(spec.cwHangerM, units)
            TrebuchetParam.BASE_LENGTH -> lengthToDisplay(spec.baseLengthM, units)
            TrebuchetParam.BASE_WIDTH -> lengthToDisplay(spec.baseWidthM, units)
            TrebuchetParam.COUNTERWEIGHT_MASS -> massLargeToDisplay(spec.cwMassKg, units)
            TrebuchetParam.PROJECTILE_MASS -> massSmallToDisplay(spec.projectileMassKg, units)
            TrebuchetParam.RELEASE_PIN_ANGLE -> spec.releasePinAngleDeg
            TrebuchetParam.TARGET_RANGE -> rangeToDisplay(currentRangeM, units)
        }
    }

    fun displayUnitSuffix(param: TrebuchetParam, units: UnitSystem): String {
        return when (param) {
            TrebuchetParam.RELEASE_PIN_ANGLE -> "°"
            TrebuchetParam.TARGET_RANGE -> units.rangeUnit
            TrebuchetParam.COUNTERWEIGHT_MASS -> units.massUnitLarge
            TrebuchetParam.PROJECTILE_MASS -> units.massUnitSmall
            else -> units.lengthUnit
        }
    }

    fun displayValueToSi(param: TrebuchetParam, displayValue: Double, units: UnitSystem): Double {
        return when (param) {
            TrebuchetParam.RELEASE_PIN_ANGLE -> displayValue
            TrebuchetParam.TARGET_RANGE -> if (units == UnitSystem.METRIC) displayValue else displayValue / 3.2808399
            TrebuchetParam.COUNTERWEIGHT_MASS -> if (units == UnitSystem.METRIC) displayValue else displayValue / 2.20462262
            TrebuchetParam.PROJECTILE_MASS -> if (units == UnitSystem.METRIC) displayValue / 1000.0 else displayValue / 35.2739619
            else -> if (units == UnitSystem.METRIC) displayValue / 100.0 else displayValue / 39.3700787
        }
    }

    private fun lengthToDisplay(m: Double, units: UnitSystem): Double =
        if (units == UnitSystem.METRIC) m * 100.0 else m * 39.3700787

    private fun massLargeToDisplay(kg: Double, units: UnitSystem): Double =
        if (units == UnitSystem.METRIC) kg else kg * 2.20462262

    private fun massSmallToDisplay(kg: Double, units: UnitSystem): Double =
        if (units == UnitSystem.METRIC) kg * 1000.0 else kg * 35.2739619

    private fun rangeToDisplay(m: Double, units: UnitSystem): Double =
        if (units == UnitSystem.METRIC) m else m * 3.2808399
}
