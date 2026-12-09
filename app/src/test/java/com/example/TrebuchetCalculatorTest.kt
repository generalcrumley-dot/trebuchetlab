package com.example

import com.example.domain.calculator.TrebuchetCalculator
import com.example.domain.model.LaunchStatus
import com.example.domain.model.ScalePreset
import com.example.domain.model.TrebuchetParam
import com.example.domain.model.TrebuchetRatioProfile
import com.example.domain.model.UnitSystem
import com.example.domain.physics.TrebuchetPhysics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrebuchetCalculatorTest {

    @Test
    fun `changing any dimension rescales every other dimension and mass proportionally`() {
        val initial = TrebuchetCalculator.createFromPreset(ScalePreset.DESKTOP) // 30cm arm, 0.5kg CW

        // Double the long arm length -> all lengths double, masses scale by 2^3 = 8x
        val doubled = TrebuchetCalculator.updateParameter(
            spec = initial,
            param = TrebuchetParam.LONG_ARM,
            newSiValue = initial.longArmM * 2.0
        )

        assertEquals(initial.shortArmM * 2.0, doubled.shortArmM, 1e-6)
        assertEquals(initial.pivotHeightM * 2.0, doubled.pivotHeightM, 1e-6)
        assertEquals(initial.slingLengthM * 2.0, doubled.slingLengthM, 1e-6)
        assertEquals(initial.baseLengthM * 2.0, doubled.baseLengthM, 1e-6)
        assertEquals(initial.cwMassKg * 8.0, doubled.cwMassKg, 1e-5)
        assertEquals(initial.projectileMassKg * 8.0, doubled.projectileMassKg, 1e-6)
    }

    @Test
    fun `changing projectile mass rescales counterweight and frame dimensions`() {
        val base = TrebuchetCalculator.createFromPreset(ScalePreset.DESKTOP)
        // Golf ball ~40g (8x heavier than 5g desktop marble) -> lengths double
        val forGolfBall = TrebuchetCalculator.updateParameter(
            spec = base,
            param = TrebuchetParam.PROJECTILE_MASS,
            newSiValue = 0.040
        )

        assertEquals(4.0, forGolfBall.cwMassKg, 1e-3)
        assertEquals(0.60, forGolfBall.totalArmM, 1e-3)
        assertEquals(100.0, forGolfBall.massRatio, 1e-3)
    }

    @Test
    fun `physics simulation produces valid forward launch for all presets`() {
        ScalePreset.entries.forEach { preset ->
            val spec = TrebuchetCalculator.createFromPreset(preset)
            val sim = TrebuchetPhysics.simulate(spec)
            assertEquals("Preset ${preset.name} should launch", LaunchStatus.SUCCESS, sim.status)
            assertTrue("Range should be positive for ${preset.name}", sim.rangeM > 2.0)
            assertTrue("Launch angle should be upward", sim.launchAngleDeg in 10.0..80.0)
            assertTrue("Should generate animation frames", sim.frames.size > 15)
            assertTrue("Ground clearance should be positive", spec.cwGroundClearanceM > 0.0)
        }
    }

    @Test
    fun `target range solver scales trebuchet to hit requested range`() {
        val base = TrebuchetCalculator.createFromPreset(ScalePreset.TABLETOP)
        val targetRangeM = 20.0
        val solved = TrebuchetCalculator.updateParameter(
            spec = base,
            param = TrebuchetParam.TARGET_RANGE,
            newSiValue = targetRangeM
        )
        val sim = TrebuchetPhysics.simulate(solved)
        assertEquals(LaunchStatus.SUCCESS, sim.status)
        assertTrue(
            "Expected range near $targetRangeM m, got ${sim.rangeM} m",
            kotlin.math.abs(sim.rangeM - targetRangeM) < 1.5
        )
    }

    @Test
    fun `insufficient counterweight is detected cleanly`() {
        val spec = TrebuchetCalculator.createFromPreset(ScalePreset.TABLETOP).copy(
            syncProportions = false,
            cwMassKg = 0.05
        )
        val sim = TrebuchetPhysics.simulate(spec)
        assertEquals(LaunchStatus.INSUFFICIENT_COUNTERWEIGHT, sim.status)
    }

    @Test
    fun `switching profile preserves total arm and updates ratio`() {
        val classic = TrebuchetCalculator.createFromPreset(ScalePreset.TABLETOP, TrebuchetRatioProfile.CLASSIC_4_TO_1)
        val speed = TrebuchetCalculator.switchProfile(classic, TrebuchetRatioProfile.HIGH_VELOCITY)
        assertEquals(classic.totalArmM, speed.totalArmM, 1e-6)
        assertEquals(5.0, speed.armRatio, 1e-6)
    }

    @Test
    fun `unit conversions round trip accurately`() {
        val spec = TrebuchetCalculator.createFromPreset(ScalePreset.TABLETOP)
        val inches = TrebuchetCalculator.toDisplayNumber(TrebuchetParam.TOTAL_ARM, spec, UnitSystem.IMPERIAL, 15.0)
        val backToM = TrebuchetCalculator.displayValueToSi(TrebuchetParam.TOTAL_ARM, inches, UnitSystem.IMPERIAL)
        assertEquals(spec.totalArmM, backToM, 1e-6)
    }

    @Test
    fun `fractional measurements format and parse cleanly`() {
        assertEquals("24", TrebuchetCalculator.formatMixedFraction(24.0, 4))
        assertEquals("4 3/4", TrebuchetCalculator.formatMixedFraction(4.8, 4))
        assertEquals("1/4", TrebuchetCalculator.formatMixedFraction(0.35, 4))
        assertEquals("24 in", TrebuchetCalculator.formatLength(0.6096, UnitSystem.IMPERIAL))
        assertEquals("4 3/4 in", TrebuchetCalculator.formatLength(0.6096 / 5.0, UnitSystem.IMPERIAL))
        assertEquals(4.75, TrebuchetCalculator.parseFractionOrDouble("4 3/4")!!, 1e-6)
        assertEquals(4.75, TrebuchetCalculator.parseFractionOrDouble("4-3/4")!!, 1e-6)
        assertEquals(0.25, TrebuchetCalculator.parseFractionOrDouble("1/4")!!, 1e-6)
        assertEquals(24.5, TrebuchetCalculator.parseFractionOrDouble("24.5")!!, 1e-6)
    }
}
