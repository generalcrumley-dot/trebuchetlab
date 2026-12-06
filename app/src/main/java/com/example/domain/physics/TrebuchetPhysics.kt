package com.example.domain.physics

import com.example.domain.calculator.TrebuchetCalculator
import com.example.domain.model.DiagnosticWarning
import com.example.domain.model.LaunchStatus
import com.example.domain.model.SimulationFrame
import com.example.domain.model.SimulationResult
import com.example.domain.model.TrebuchetSpec
import com.example.domain.model.UnitSystem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object TrebuchetPhysics {

    private const val G = 9.80665
    private const val AIR_DENSITY = 1.225
    private const val SPHERE_CD = 0.47
    private const val PROJECTILE_DENSITY = 1500.0 // Clay/marble/golf-ball average

    /**
     * Simulates a 2D hinged-counterweight trebuchet using RK4 integration of the
     * coupled Euler-Lagrange equations (2-DOF trough slide -> 3-DOF free whip -> aerodynamic flight).
     */
    fun simulate(
        spec: TrebuchetSpec,
        computeOptimalPin: Boolean = true,
        unitSystem: UnitSystem = UnitSystem.IMPERIAL
    ): SimulationResult {
        val warnings = evaluateDiagnostics(spec, unitSystem)

        val l1 = spec.shortArmM
        val l2 = spec.longArmM
        val h = spec.pivotHeightM
        val ls = spec.slingLengthM
        val lcw = spec.cwHangerM
        val mcw = spec.cwMassKg
        val mp = spec.projectileMassKg
        val mArm = spec.armMassKg

        val minTorqueNeeded = mp * l2 + mArm * ((l2 - l1) / 2.0)
        if (mcw * l1 <= minTorqueNeeded * 1.05) {
            return SimulationResult(
                status = LaunchStatus.INSUFFICIENT_COUNTERWEIGHT,
                rangeM = 0.0,
                maxHeightM = 0.0,
                launchSpeedMps = 0.0,
                launchAngleDeg = 0.0,
                efficiencyPercent = 0.0,
                flightTimeSec = 0.0,
                releaseTimeSec = 0.0,
                peakArmRpm = 0.0,
                trajectoryPoints = emptyList(),
                frames = emptyList(),
                warnings = warnings + DiagnosticWarning(
                    title = "Counterweight Too Light to Fire",
                    detail = "Increase counterweight above ${TrebuchetCalculator.formatMass(minTorqueNeeded * 1.2 / l1, unitSystem)} or shorten long arm.",
                    isCritical = true
                ),
                optimalPinAngleDeg = spec.releasePinAngleDeg
            )
        }

        val yTrough = (h * 0.06).coerceAtLeast(0.01)
        // Determine cocked start angle theta0 (angle of long arm clockwise from straight down)
        val maxCosForTrough = ((h - yTrough - 0.02 * l2) / l2).coerceIn(-0.95, 0.95)
        val minThetaFromTrough = acos(maxCosForTrough)
        val desiredTheta0 = Math.toRadians(48.0)
        val theta0 = maxOf(desiredTheta0, minThetaFromTrough).coerceIn(Math.toRadians(30.0), Math.toRadians(80.0))

        // Initial tip height & sling angle resting forward in trough
        val yTip0 = h - l2 * cos(theta0)
        val cosAlpha0 = ((yTip0 - yTrough) / ls).coerceIn(-0.99, 0.99)
        val alpha0 = -acos(cosAlpha0)

        // Arm moment of inertia & CoM offset toward long arm
        val rCm = (l2 - l1) / 2.0
        val iArm = (1.0 / 3.0) * mArm * ((l1.pow(3) + l2.pow(3)) / (l1 + l2).coerceAtLeast(1e-6))
        val iCw = (1.0 / 12.0) * mcw * (0.4 * lcw).pow(2)

        // State vector: [theta, psi, alpha, thetaDot, psiDot, alphaDot]
        var theta = theta0
        var psi = 0.0
        var alpha = alpha0
        var thetaDot = 0.0
        var psiDot = 0.0
        var alphaDot = 0.0

        val dt = 0.0012
        val maxSwingTime = 3.0
        var t = 0.0
        var inTrough = yTip0 - yTrough < ls

        val frames = mutableListOf<SimulationFrame>()
        val frameSampleInterval = 0.014
        var nextFrameTime = 0.0
        var peakThetaDot = 0.0

        val pinAngleRad = Math.toRadians(spec.releasePinAngleDeg)
        val releaseThresholdDiff = (PI / 2.0) - pinAngleRad

        var released = false
        var releaseTime = 0.0
        var launchX = 0.0
        var launchY = 0.0
        var launchVx = 0.0
        var launchVy = 0.0

        // Track potential energy available for efficiency metric
        val initialCwY = h + l1 * cos(theta0) - lcw
        val lowestCwY = h - l1 - lcw
        val potentialEnergy = mcw * G * (initialCwY - lowestCwY).coerceAtLeast(0.01)

        fun recordFrame(isRel: Boolean, px: Double, py: Double, isTr: Boolean) {
            frames.add(
                SimulationFrame(
                    timeSec = t,
                    thetaRad = theta,
                    psiRad = psi,
                    alphaRad = alpha,
                    projectileX = px,
                    projectileY = py,
                    isReleased = isRel,
                    isInTrough = isTr
                )
            )
        }

        val p0x = -l2 * sin(theta) - ls * sin(alpha)
        val p0y = (h - l2 * cos(theta) - ls * cos(alpha)).coerceAtLeast(yTrough)
        recordFrame(false, p0x, p0y, inTrough)
        nextFrameTime += frameSampleInterval

        fun computeDerivativesFree(s: DoubleArray): DoubleArray {
            val th = s[0]
            val ps = s[1]
            val al = s[2]
            val thD = s[3]
            val psD = s[4]
            val alD = s[5]

            val m11 = iArm + mcw * l1 * l1 + mp * l2 * l2
            val m12 = mcw * l1 * lcw * cos(th + ps)
            val m13 = mp * l2 * ls * cos(th - al)
            val m22 = mcw * lcw * lcw + iCw
            val m33 = mp * ls * ls

            // Damping: tiny realistic axle bearing friction
            val friction = 0.02 * thD * (m11 * 0.05)

            val f1 = mcw * l1 * lcw * sin(th + ps) * psD * psD -
                mp * l2 * ls * sin(th - al) * alD * alD +
                G * (mcw * l1 - mp * l2 - mArm * rCm) * sin(th) - friction
            val f2 = mcw * l1 * lcw * sin(th + ps) * thD * thD - mcw * G * lcw * sin(ps)
            val f3 = mp * l2 * ls * sin(th - al) * thD * thD - mp * G * ls * sin(al)

            val acc = solve3x3(
                m11, m12, m13,
                m12, m22, 0.0,
                m13, 0.0, m33,
                f1, f2, f3
            )
            return doubleArrayOf(thD, psD, alD, acc[0], acc[1], acc[2])
        }

        fun computeDerivativesTrough(th: Double, ps: Double, thD: Double, psD: Double): DoubleArray {
            val yTip = h - l2 * cos(th)
            val cAl = ((yTip - yTrough) / ls).coerceIn(-0.995, 0.995)
            val sAl = sqrt((1.0 - cAl * cAl).coerceAtLeast(1e-6)) // sin(al) negative since al in (-pi,0), so |sin(al)| = sAl
            // x_p = -l2*sin(th) + ls*sAl
            // d(cAl)/dth = (l2 * sin(th)) / ls
            // d(sAl)/dth = -(cAl / sAl) * d(cAl)/dth
            val dcDth = (l2 * sin(th)) / ls
            val dsDth = -(cAl / sAl) * dcDth
            val dxpDth = -l2 * cos(th) + ls * dsDth

            // Second derivative d2xp/dth2 (finite difference for clean accuracy)
            val eps = 1e-4
            fun xpAt(ang: Double): Double {
                val yt = h - l2 * cos(ang)
                val ca = ((yt - yTrough) / ls).coerceIn(-0.995, 0.995)
                val sa = sqrt((1.0 - ca * ca).coerceAtLeast(1e-6))
                return -l2 * sin(ang) + ls * sa
            }
            val d2xpDth2 = (xpAt(th + eps) - 2.0 * xpAt(th) + xpAt(th - eps)) / (eps * eps)

            val m11 = iArm + mcw * l1 * l1 + mp * dxpDth * dxpDth
            val m12 = mcw * l1 * lcw * cos(th + ps)
            val m22 = mcw * lcw * lcw + iCw

            val f1 = mcw * l1 * lcw * sin(th + ps) * psD * psD -
                mp * dxpDth * d2xpDth2 * thD * thD +
                G * (mcw * l1 - mArm * rCm) * sin(th)
            val f2 = mcw * l1 * lcw * sin(th + ps) * thD * thD - mcw * G * lcw * sin(ps)

            val det = (m11 * m22 - m12 * m12).coerceAtLeast(1e-12)
            val thDD = (f1 * m22 - f2 * m12) / det
            val psDD = (m11 * f2 - m12 * f1) / det
            return doubleArrayOf(thDD, psDD)
        }

        while (t < maxSwingTime && !released) {
            if (inTrough) {
                // Check if free dynamics would lift projectile off trough
                val yTip = h - l2 * cos(theta)
                val cAl = ((yTip - yTrough) / ls).coerceIn(-0.995, 0.995)
                val curAl = -acos(cAl)
                val sAl = sin(curAl)
                val dAlDth = if (abs(sAl) > 1e-3) -(l2 * sin(theta)) / (ls * sAl) else 0.0
                val curAlDot = dAlDth * thetaDot

                val freeProbe = computeDerivativesFree(
                    doubleArrayOf(theta, psi, curAl, thetaDot, psiDot, curAlDot)
                )
                val yDoubleDotFree = l2 * (cos(theta) * thetaDot * thetaDot + sin(theta) * freeProbe[3]) +
                    ls * (cos(curAl) * curAlDot * curAlDot + sin(curAl) * freeProbe[5])

                if ((yDoubleDotFree > 0.05 && thetaDot > 0.25) || (yTip - yTrough) >= ls * 0.995) {
                    inTrough = false
                    alpha = curAl
                    alphaDot = curAlDot
                } else {
                    // 2-DOF RK4 step along trough
                    val k1 = computeDerivativesTrough(theta, psi, thetaDot, psiDot)
                    val k2 = computeDerivativesTrough(
                        theta + 0.5 * dt * thetaDot,
                        psi + 0.5 * dt * psiDot,
                        thetaDot + 0.5 * dt * k1[0],
                        psiDot + 0.5 * dt * k1[1]
                    )
                    val k3 = computeDerivativesTrough(
                        theta + 0.5 * dt * (thetaDot + 0.5 * dt * k1[0]),
                        psi + 0.5 * dt * (psiDot + 0.5 * dt * k1[1]),
                        thetaDot + 0.5 * dt * k2[0],
                        psiDot + 0.5 * dt * k2[1]
                    )
                    val k4 = computeDerivativesTrough(
                        theta + dt * (thetaDot + 0.5 * dt * k2[0]),
                        psi + dt * (psiDot + 0.5 * dt * k2[1]),
                        thetaDot + dt * k3[0],
                        psiDot + dt * k3[1]
                    )
                    val dTh = dt / 6.0 * (thetaDot + 2.0 * (thetaDot + 0.5 * dt * k1[0]) + 2.0 * (thetaDot + 0.5 * dt * k2[0]) + (thetaDot + dt * k3[0]))
                    val dPs = dt / 6.0 * (psiDot + 2.0 * (psiDot + 0.5 * dt * k1[1]) + 2.0 * (psiDot + 0.5 * dt * k2[1]) + (psiDot + dt * k3[1]))
                    theta += dTh
                    psi += dPs
                    thetaDot += dt / 6.0 * (k1[0] + 2.0 * k2[0] + 2.0 * k3[0] + k4[0])
                    psiDot += dt / 6.0 * (k1[1] + 2.0 * k2[1] + 2.0 * k3[1] + k4[1])

                    val nextYTip = h - l2 * cos(theta)
                    val nextCAl = ((nextYTip - yTrough) / ls).coerceIn(-0.995, 0.995)
                    alpha = -acos(nextCAl)
                    alphaDot = if (abs(sin(alpha)) > 1e-3) -(l2 * sin(theta)) / (ls * sin(alpha)) * thetaDot else 0.0
                }
            }

            if (!inTrough) {
                val s0 = doubleArrayOf(theta, psi, alpha, thetaDot, psiDot, alphaDot)
                val k1 = computeDerivativesFree(s0)
                val s1 = DoubleArray(6) { s0[it] + 0.5 * dt * k1[it] }
                val k2 = computeDerivativesFree(s1)
                val s2 = DoubleArray(6) { s0[it] + 0.5 * dt * k2[it] }
                val k3 = computeDerivativesFree(s2)
                val s3 = DoubleArray(6) { s0[it] + dt * k3[it] }
                val k4 = computeDerivativesFree(s3)

                theta += dt / 6.0 * (k1[0] + 2.0 * k2[0] + 2.0 * k3[0] + k4[0])
                psi += dt / 6.0 * (k1[1] + 2.0 * k2[1] + 2.0 * k3[1] + k4[1])
                alpha += dt / 6.0 * (k1[2] + 2.0 * k2[2] + 2.0 * k3[2] + k4[2])
                thetaDot += dt / 6.0 * (k1[3] + 2.0 * k2[3] + 2.0 * k3[3] + k4[3])
                psiDot += dt / 6.0 * (k1[4] + 2.0 * k2[4] + 2.0 * k3[4] + k4[4])
                alphaDot += dt / 6.0 * (k1[5] + 2.0 * k2[5] + 2.0 * k3[5] + k4[5])
            }

            t += dt
            if (thetaDot > peakThetaDot) peakThetaDot = thetaDot

            val px = -l2 * sin(theta) - ls * sin(alpha)
            val py = if (inTrough) yTrough else h - l2 * cos(theta) - ls * cos(alpha)
            val vx = -l2 * cos(theta) * thetaDot - ls * cos(alpha) * alphaDot
            val vy = l2 * sin(theta) * thetaDot + ls * sin(alpha) * alphaDot

            // Release check: arm past horizontal (theta > 130 deg), sling whipping forward-up, ring slips off pin
            if (!inTrough && theta > Math.toRadians(135.0) && alpha > Math.toRadians(75.0) && vx > 0.0 && vy > 0.0) {
                val angleDiff = theta - alpha
                if (angleDiff <= releaseThresholdDiff) {
                    released = true
                    releaseTime = t
                    launchX = px
                    launchY = py
                    launchVx = vx
                    launchVy = vy
                }
            }

            // Stop if arm swings too far past top without release
            if (theta > Math.toRadians(285.0)) {
                break
            }

            if (t >= nextFrameTime || released) {
                recordFrame(released, px, py, inTrough)
                nextFrameTime += frameSampleInterval
            }
        }

        if (!released) {
            return SimulationResult(
                status = LaunchStatus.NO_RELEASE,
                rangeM = 0.0,
                maxHeightM = 0.0,
                launchSpeedMps = 0.0,
                launchAngleDeg = 0.0,
                efficiencyPercent = 0.0,
                flightTimeSec = 0.0,
                releaseTimeSec = 0.0,
                peakArmRpm = peakThetaDot * 60.0 / (2.0 * PI),
                trajectoryPoints = emptyList(),
                frames = frames,
                warnings = warnings + DiagnosticWarning(
                    title = "Sling Did Not Release Forward",
                    detail = "Adjust Release Pin Angle or shorten sling so pouch whips over the top.",
                    isCritical = true
                ),
                optimalPinAngleDeg = spec.releasePinAngleDeg
            )
        }

        // Simulate aerodynamic flight from (launchX, launchY) with (launchVx, launchVy)
        val radius = ((3.0 * mp) / (4.0 * PI * PROJECTILE_DENSITY)).pow(1.0 / 3.0)
        val area = PI * radius * radius
        val dragFactor = 0.5 * AIR_DENSITY * SPHERE_CD * area / mp

        var fx = launchX
        var fy = launchY
        var fvx = launchVx
        var fvy = launchVy
        var maxFlightY = launchY
        var flightT = 0.0
        val flightDt = 0.005

        val trajectory = mutableListOf<Pair<Double, Double>>()
        trajectory.add(fx to fy)
        var nextTrajectoryDist = 0.0
        var nextFlightFrameTime = t + frameSampleInterval

        // Continue subtle arm follow-through in animation frames during flight
        var armFollowTheta = theta
        var armFollowVel = thetaDot * 0.65

        while (fy > 0.0 && flightT < 20.0) {
            val speed = hypot(fvx, fvy)
            val ax = -dragFactor * speed * fvx
            val ay = -G - dragFactor * speed * fvy

            val prevFx = fx
            val prevFy = fy
            fx += fvx * flightDt + 0.5 * ax * flightDt * flightDt
            fy += fvy * flightDt + 0.5 * ay * flightDt * flightDt
            fvx += ax * flightDt
            fvy += ay * flightDt
            flightT += flightDt

            if (fy > maxFlightY) maxFlightY = fy

            // Interpolate exact ground impact
            if (fy <= 0.0 && prevFy > 0.0) {
                val frac = prevFy / (prevFy - fy)
                fx = prevFx + frac * (fx - prevFx)
                fy = 0.0
                trajectory.add(fx to 0.0)
                armFollowVel *= 0.96
                armFollowTheta += armFollowVel * flightDt
                frames.add(
                    SimulationFrame(
                        timeSec = releaseTime + flightT,
                        thetaRad = armFollowTheta,
                        psiRad = psi * 0.9,
                        alphaRad = alpha,
                        projectileX = fx,
                        projectileY = 0.0,
                        isReleased = true,
                        isInTrough = false
                    )
                )
                break
            }

            if (fx - nextTrajectoryDist >= (launchVx * 0.03).coerceAtLeast(0.08)) {
                trajectory.add(fx to fy)
                nextTrajectoryDist = fx
            }

            val totalT = releaseTime + flightT
            if (totalT >= nextFlightFrameTime) {
                armFollowVel *= 0.94
                armFollowTheta = (armFollowTheta + armFollowVel * frameSampleInterval).coerceAtMost(Math.toRadians(260.0))
                frames.add(
                    SimulationFrame(
                        timeSec = totalT,
                        thetaRad = armFollowTheta,
                        psiRad = psi * 0.92,
                        alphaRad = alpha,
                        projectileX = fx,
                        projectileY = fy,
                        isReleased = true,
                        isInTrough = false
                    )
                )
                nextFlightFrameTime += frameSampleInterval
            }
        }

        val launchSpeed = hypot(launchVx, launchVy)
        val launchAngleDeg = Math.toDegrees(atan2(launchVy, launchVx))
        val ke = 0.5 * mp * launchSpeed * launchSpeed
        val efficiency = ((ke / potentialEnergy) * 100.0).coerceIn(0.0, 99.0)
        val totalRange = fx.coerceAtLeast(0.0)

        val optimalPin = if (computeOptimalPin) {
            findOptimalPinAngle(spec)
        } else {
            spec.releasePinAngleDeg
        }

        val finalStatus = if (warnings.any { it.isCritical }) {
            LaunchStatus.GEOMETRY_COLLISION
        } else {
            LaunchStatus.SUCCESS
        }

        return SimulationResult(
            status = finalStatus,
            rangeM = totalRange,
            maxHeightM = maxFlightY,
            launchSpeedMps = launchSpeed,
            launchAngleDeg = launchAngleDeg,
            efficiencyPercent = efficiency,
            flightTimeSec = flightT,
            releaseTimeSec = releaseTime,
            peakArmRpm = peakThetaDot * 60.0 / (2.0 * PI),
            trajectoryPoints = trajectory,
            frames = frames,
            warnings = warnings,
            optimalPinAngleDeg = optimalPin
        )
    }

    fun findOptimalPinAngle(spec: TrebuchetSpec): Double {
        var bestAngle = spec.releasePinAngleDeg
        var bestRange = -1.0
        for (angle in 22..56 step 2) {
            val testSpec = spec.copy(releasePinAngleDeg = angle.toDouble())
            val res = simulate(testSpec, computeOptimalPin = false)
            if (res.status == LaunchStatus.SUCCESS && res.rangeM > bestRange) {
                bestRange = res.rangeM
                bestAngle = angle.toDouble()
            }
        }
        return bestAngle
    }

    fun evaluateDiagnostics(
        spec: TrebuchetSpec,
        unitSystem: UnitSystem = UnitSystem.IMPERIAL
    ): List<DiagnosticWarning> {
        val warnings = mutableListOf<DiagnosticWarning>()
        if (spec.cwGroundClearanceM <= 0.0) {
            warnings += DiagnosticWarning(
                title = "Counterweight Hits Ground",
                detail = "Pivot height (${TrebuchetCalculator.formatLength(spec.pivotHeightM, unitSystem)}) is too low for short arm + hanger. Raise pivot or shorten hanger.",
                isCritical = true
            )
        }
        if (spec.armRatio < 2.2) {
            warnings += DiagnosticWarning(
                title = "Arm Ratio Very Short",
                detail = "Long:Short ratio is ${String.format("%.1f", spec.armRatio)}:1. Classic model trebuchets perform best near 3.75:1–4.5:1.",
                isCritical = false
            )
        } else if (spec.armRatio > 6.5) {
            warnings += DiagnosticWarning(
                title = "Arm Ratio Too High",
                detail = "Long:Short ratio exceeds 6.5:1, increasing arm flex and reducing mechanical advantage.",
                isCritical = false
            )
        }
        if (spec.massRatio < 45.0) {
            warnings += DiagnosticWarning(
                title = "Low Counterweight Ratio",
                detail = "CW:Projectile ratio is ${String.format("%.0f", spec.massRatio)}:1. Aim for 80:1–120:1 for crisp sling whip.",
                isCritical = false
            )
        } else if (spec.massRatio > 220.0) {
            warnings += DiagnosticWarning(
                title = "Very High Mass Ratio",
                detail = "CW:Projectile ratio exceeds 220:1 — reinforce axle and throwing arm against shock load.",
                isCritical = false
            )
        }
        if (spec.slingLengthM < spec.longArmM * 0.55 || spec.slingLengthM > spec.longArmM * 1.15) {
            warnings += DiagnosticWarning(
                title = "Sling Length Off-Ratio",
                detail = "Ideal sling length is 85%–95% of the long arm length.",
                isCritical = false
            )
        }
        return warnings
    }

    private fun solve3x3(
        a00: Double, a01: Double, a02: Double,
        a10: Double, a11: Double, a12: Double,
        a20: Double, a21: Double, a22: Double,
        b0: Double, b1: Double, b2: Double
    ): DoubleArray {
        val m = arrayOf(
            doubleArrayOf(a00, a01, a02, b0),
            doubleArrayOf(a10, a11, a12, b1),
            doubleArrayOf(a20, a21, a22, b2)
        )
        for (col in 0 until 3) {
            var pivot = col
            for (row in col + 1 until 3) {
                if (abs(m[row][col]) > abs(m[pivot][col])) pivot = row
            }
            val tmp = m[col]
            m[col] = m[pivot]
            m[pivot] = tmp
            val div = if (abs(m[col][col]) < 1e-12) 1e-12 else m[col][col]
            for (row in col + 1 until 3) {
                val factor = m[row][col] / div
                for (k in col until 4) {
                    m[row][k] -= factor * m[col][k]
                }
            }
        }
        val x2 = m[2][3] / (if (abs(m[2][2]) < 1e-12) 1e-12 else m[2][2])
        val x1 = (m[1][3] - m[1][2] * x2) / (if (abs(m[1][1]) < 1e-12) 1e-12 else m[1][1])
        val x0 = (m[0][3] - m[0][1] * x1 - m[0][2] * x2) / (if (abs(m[0][0]) < 1e-12) 1e-12 else m[0][0])
        return doubleArrayOf(x0, x1, x2)
    }
}
