package com.example.domain.model

enum class UnitSystem(
    val shortLabel: String,
    val lengthUnit: String,
    val smallLengthUnit: String,
    val massUnitSmall: String,
    val massUnitLarge: String,
    val rangeUnit: String,
    val speedUnit: String
) {
    METRIC(
        shortLabel = "Metric (cm / kg)",
        lengthUnit = "cm",
        smallLengthUnit = "mm",
        massUnitSmall = "g",
        massUnitLarge = "kg",
        rangeUnit = "m",
        speedUnit = "m/s"
    ),
    IMPERIAL(
        shortLabel = "Imperial (in / lb)",
        lengthUnit = "in",
        smallLengthUnit = "in",
        massUnitSmall = "oz",
        massUnitLarge = "lb",
        rangeUnit = "ft",
        speedUnit = "ft/s"
    )
}

enum class TrebuchetRatioProfile(
    val displayName: String,
    val subtitle: String,
    val longToShort: Double,
    val pivotHeightRatio: Double,
    val slingToLongRatio: Double,
    val cwToProjectileRatio: Double,
    val hangerToShortRatio: Double,
    val baseLengthToShortRatio: Double,
    val baseWidthToShortRatio: Double
) {
    CLASSIC_4_TO_1(
        displayName = "Classic 4:1",
        subtitle = "Balanced build · easiest to tune",
        longToShort = 4.0,
        pivotHeightRatio = 3.35,
        slingToLongRatio = 0.90,
        cwToProjectileRatio = 100.0,
        hangerToShortRatio = 1.25,
        baseLengthToShortRatio = 5.50,
        baseWidthToShortRatio = 2.20
    ),
    SIANO_OPTIMAL(
        displayName = "Siano 3.75:1",
        subtitle = "Max energy transfer efficiency",
        longToShort = 3.75,
        pivotHeightRatio = 3.20,
        slingToLongRatio = 0.92,
        cwToProjectileRatio = 100.0,
        hangerToShortRatio = 1.20,
        baseLengthToShortRatio = 5.25,
        baseWidthToShortRatio = 2.10
    ),
    HIGH_VELOCITY(
        displayName = "Speed 5:1",
        subtitle = "Longer whip for lighter ammo",
        longToShort = 5.0,
        pivotHeightRatio = 4.10,
        slingToLongRatio = 0.88,
        cwToProjectileRatio = 133.0,
        hangerToShortRatio = 1.35,
        baseLengthToShortRatio = 6.40,
        baseWidthToShortRatio = 2.40
    )
}

enum class ScalePreset(
    val displayName: String,
    val totalArmM: Double,
    val ammoHint: String
) {
    DESKTOP("Desktop", 0.3048, "12 in arm · Marble"),
    TABLETOP("Tabletop", 0.6096, "24 in arm · Golf Ball"),
    YARD_MODEL("Yard", 1.2192, "48 in arm · Softball")
}

enum class TrebuchetParam(
    val label: String,
    val symbol: String,
    val group: ParamGroup
) {
    TOTAL_ARM("Total Throwing Arm", "L_arm", ParamGroup.ARM),
    SHORT_ARM("Short Arm (CW Side)", "L₁", ParamGroup.ARM),
    LONG_ARM("Long Arm (Sling Side)", "L₂", ParamGroup.ARM),
    PIVOT_HEIGHT("Axle Pivot Height", "H", ParamGroup.FRAME),
    SLING_LENGTH("Sling Cord Length", "L_s", ParamGroup.SLING),
    COUNTERWEIGHT_HANGER("CW Hanger Drop", "L_cw", ParamGroup.FRAME),
    BASE_LENGTH("Base Frame Length", "B_L", ParamGroup.FRAME),
    BASE_WIDTH("Base Frame Width", "B_W", ParamGroup.FRAME),
    COUNTERWEIGHT_MASS("Counterweight Mass", "M_cw", ParamGroup.MASS),
    PROJECTILE_MASS("Projectile Mass", "m_p", ParamGroup.MASS),
    RELEASE_PIN_ANGLE("Release Pin Angle", "φ_pin", ParamGroup.SLING),
    TARGET_RANGE("Target Throw Range", "R", ParamGroup.PERFORMANCE)
}

enum class ParamGroup(val title: String) {
    PERFORMANCE("Target Performance"),
    ARM("Throwing Arm"),
    FRAME("A-Frame & Base"),
    SLING("Sling & Release"),
    MASS("Masses")
}

data class TrebuchetSpec(
    val shortArmM: Double,
    val longArmM: Double,
    val pivotHeightM: Double,
    val slingLengthM: Double,
    val cwHangerM: Double,
    val baseLengthM: Double,
    val baseWidthM: Double,
    val cwMassKg: Double,
    val projectileMassKg: Double,
    val releasePinAngleDeg: Double = 36.0,
    val profile: TrebuchetRatioProfile = TrebuchetRatioProfile.CLASSIC_4_TO_1,
    val syncProportions: Boolean = true
) {
    val totalArmM: Double get() = shortArmM + longArmM
    val armRatio: Double get() = if (shortArmM > 0.0) longArmM / shortArmM else 0.0
    val massRatio: Double get() = if (projectileMassKg > 0.0) cwMassKg / projectileMassKg else 0.0

    /** Recommended structural beam thickness (square/rectangular lumber width) */
    val beamThicknessM: Double get() = (totalArmM * 0.032).coerceAtLeast(0.009)

    /** Recommended arm beam depth (vertical height of beam) */
    val beamDepthM: Double get() = (totalArmM * 0.055).coerceAtLeast(0.015)

    /** Recommended main steel axle / hardwood dowel diameter */
    val axleDiameterM: Double get() = (totalArmM * 0.015).coerceAtLeast(0.005)

    /** Estimated wood arm mass (pine/oak ~ 600 kg/m³) for realistic moment of inertia */
    val armMassKg: Double
        get() = (600.0 * totalArmM * beamThicknessM * beamDepthM).coerceAtLeast(0.015)

    /** Vertical clearance beneath counterweight at bottom of swing */
    val cwGroundClearanceM: Double
        get() = pivotHeightM - shortArmM - cwHangerM - (shortArmM * 0.35)

    /** Diagonal A-frame upright length (with 15% base splay) */
    val uprightLengthM: Double
        get() {
            val splay = baseLengthM * 0.16
            return kotlin.math.hypot(pivotHeightM, splay)
        }
}

enum class LaunchStatus {
    SUCCESS,
    INSUFFICIENT_COUNTERWEIGHT,
    GEOMETRY_COLLISION,
    NO_RELEASE
}

data class SimulationFrame(
    val timeSec: Double,
    val thetaRad: Double,
    val psiRad: Double,
    val alphaRad: Double,
    val projectileX: Double,
    val projectileY: Double,
    val isReleased: Boolean,
    val isInTrough: Boolean
)

data class DiagnosticWarning(
    val title: String,
    val detail: String,
    val isCritical: Boolean
)

data class SimulationResult(
    val status: LaunchStatus,
    val rangeM: Double,
    val maxHeightM: Double,
    val launchSpeedMps: Double,
    val launchAngleDeg: Double,
    val efficiencyPercent: Double,
    val flightTimeSec: Double,
    val releaseTimeSec: Double,
    val peakArmRpm: Double,
    val trajectoryPoints: List<Pair<Double, Double>>,
    val frames: List<SimulationFrame>,
    val warnings: List<DiagnosticWarning>,
    val optimalPinAngleDeg: Double
)

data class CutListItem(
    val partName: String,
    val quantity: Int,
    val lengthM: Double,
    val widthM: Double,
    val thicknessM: Double,
    val materialNote: String
)

data class BuildStep(
    val stepNumber: Int,
    val title: String,
    val instruction: String,
    val dimensionCallout: String,
    val proTip: String
)
