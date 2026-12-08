package com.carplay.obd.obd

import kotlin.math.PI
import kotlin.math.sin

/**
 * Realistic 2013 Toyota GT86 (FA20 2.0 Boxer N/A, 6-speed manual TL70, 7400 RPM redline)
 * live telemetry simulator.
 * Supports both normal spirited drive (Plancia) and calm Eco-Coach scenario cycling
 * through Flat Cruise -> Uphill Lugging (triggers Downshift!) -> Shift-Up -> Downhill Cut-Off!
 */
class TelemetrySimulator {
    private var tick = 0L
    private var ecoTick = 0L
    private var healthTick = 0L
    private var speed = 0f
    private var rpm = 780f
    private var gear = 1
    private var coolant = 88f
    private var oil = 96f
    private var accelerating = true
    private var holdTicks = 0

    // Real 2013 GT86 TL70 6-speed RPM-per-km/h ratios (4.10 final drive, 215/45R17)
    private val gt86GearRatios = floatArrayOf(0f, 125f, 75.5f, 53.2f, 41.8f, 34.5f, 26.5f)

    fun nextSample(
        settings: AppSettings,
        ecoScenarioMode: Boolean = false,
        healthScenarioMode: Boolean = false
    ): TelemetryData {
        if (ecoScenarioMode) {
            return nextEcoScenarioSample(settings)
        }
        if (healthScenarioMode) {
            return nextHealthScenarioSample(settings)
        }

        tick++
        val dt = 0.08f
        val shiftUpRpm = (settings.redlineRpm * 0.96f).coerceIn(5500f, 7500f)

        val throttle: Float
        if (accelerating) {
            throttle = (72f + 24f * sin(tick * 0.05).toFloat()).coerceIn(45f, 100f)
            val accelRate = when (gear) {
                1 -> 23f
                2 -> 17f
                3 -> 12f
                4 -> 8.5f
                else -> 5.5f
            }
            speed = (speed + accelRate * dt).coerceAtMost(192f)
            rpm = (speed * gt86GearRatios[gear]).coerceAtLeast(800f)

            if (rpm >= shiftUpRpm && gear < 5) {
                gear++
                rpm = (speed * gt86GearRatios[gear]).coerceAtLeast(2200f)
            } else if (speed >= 175f) {
                accelerating = false
                holdTicks = 16
            }
        } else {
            if (holdTicks > 0) {
                holdTicks--
                throttle = 22f
                speed = (speed - 1.5f * dt).coerceAtLeast(0f)
            } else {
                throttle = 3f
                speed = (speed - 26f * dt).coerceAtLeast(0f)
                if (speed < 16f) {
                    gear = 1
                    if (speed <= 1f) accelerating = true
                } else {
                    while (gear > 1 && speed * gt86GearRatios[gear] < 2400f) {
                        gear--
                    }
                }
            }
            rpm = (speed * gt86GearRatios[gear]).coerceAtLeast(760f + 22f * sin(tick * 0.16).toFloat())
        }

        val mapKpa = if (accelerating) {
            (48f + (throttle / 100f) * 51f).coerceIn(32f, 100.5f)
        } else {
            (28f + 5f * sin(tick * 0.1).toFloat()).coerceIn(24f, 45f)
        }

        val timingDeg = if (accelerating) {
            (14f + (rpm / 7400f) * 19f - (throttle / 100f) * 4f).coerceIn(8f, 36f)
        } else {
            (11f + 4f * sin(tick * 0.08).toFloat()).coerceIn(8f, 22f)
        }

        val afr = when {
            accelerating && throttle > 75f -> (12.8f - (rpm / 7400f) * 0.65f).coerceIn(11.9f, 13.4f)
            accelerating -> (14.4f + 0.3f * sin(tick * 0.1).toFloat())
            !accelerating && speed > 25f -> 19.2f
            else -> 14.7f
        }

        val load = (18f + throttle * 0.78f).coerceIn(14f, 99f)

        val targetCoolant = if (accelerating) 92.5f else 88.5f
        coolant += (targetCoolant - coolant) * 0.014f

        val targetOil = if (accelerating) 111.0f else 97.0f
        oil += (targetOil - oil) * 0.009f

        val voltage = (14.22f + 0.10f * sin(tick * 0.04 * PI).toFloat() - if (rpm < 900f) 0.2f else 0f)
            .coerceIn(13.7f, 14.45f)

        val intake = (29f + (load / 100f) * 9f - (speed / 200f) * 6f).coerceIn(22f, 46f)

        return TelemetryData(
            rpm = rpm.coerceIn(740f, settings.maxRpmScale.toFloat()),
            speedKmh = speed,
            coolantTempC = coolant,
            oilTempC = oil,
            oilTempSource = "SIM ${settings.isoTpProfile.shortBadge}",
            batteryVoltage = voltage,
            intakeTempC = intake,
            timingAdvanceDeg = timingDeg,
            afr = afr,
            stftPct = (1.4f * sin(tick * 0.06)).toFloat(),
            ltftPct = -1.6f,
            engineLoadPct = load,
            throttlePct = throttle,
            mapKpa = mapKpa,
            baroKpa = 101.3f,
            pollingHz = 12.5f,
            gearEstimate = if (speed < 2f) "N" else gear.toString(),
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    /**
     * Smooth 24-second cyclic Eco demonstration so the driver can preview every FA20 coaching state:
     * 0..6s   : Calm Flat Eco Cruise (5th gear, ~76 km/h, 2600 rpm, low load -> ECO PERFETTO)
     * 6..12s  : Steep Uphill in 5th gear (load 70%, ~62 km/h, 2140 rpm -> SALITA + SCALA MARCIA ↓4)
     * 12..18s : Gentle Flat Revving in 3rd gear (~66 km/h, 3500 rpm, low load -> MARCIA SU ↑4)
     * 18..24s : Downhill Coasting in 4th gear (throttle 2%, speed holding ~72 km/h -> DISCESA + CUT-OFF 0 L)
     */
    private fun nextEcoScenarioSample(settings: AppSettings): TelemetryData {
        ecoTick++
        val phase = ((ecoTick / 75) % 4).toInt() // ~6 seconds per phase at 12.5Hz

        val (targetSpeed, targetGear, targetLoad, targetThrottle) = when (phase) {
            0 -> Quad(76f, 5, 29f, 19f)   // Eco Perfetto (Pianura)
            1 -> Quad(62f, 5, 71f, 42f)   // Salita in 5ª sottocoppia -> Scala in 4ª!
            2 -> Quad(66f, 3, 32f, 22f)   // Giri alti in 3ª -> Marcia Su in 4ª!
            else -> Quad(72f, 4, 14f, 2f) // Discesa in Cut-Off -> 0.0 L/100km!
        }

        speed += (targetSpeed - speed) * 0.08f
        val simRpm = (speed * gt86GearRatios[targetGear]).coerceIn(800f, 6500f)
        val simMap = (24f + targetLoad * 0.72f).coerceIn(24f, 96f)
        coolant += (90f - coolant) * 0.02f
        oil += (95f - oil) * 0.02f

        return TelemetryData(
            rpm = simRpm,
            speedKmh = speed,
            coolantTempC = coolant,
            oilTempC = oil,
            oilTempSource = "SIM ${settings.isoTpProfile.shortBadge}",
            batteryVoltage = 14.2f,
            intakeTempC = 29f,
            timingAdvanceDeg = 22f,
            afr = if (targetThrottle < 5f) 19.5f else 14.7f,
            stftPct = (1.1f * sin(ecoTick * 0.05)).toFloat(),
            ltftPct = -1.6f,
            engineLoadPct = targetLoad,
            throttlePct = targetThrottle,
            mapKpa = simMap,
            baroKpa = 101.3f,
            pollingHz = 12.5f,
            gearEstimate = targetGear.toString(),
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    /**
     * Smooth 24-second cyclic FA20 Warm-Up & Health demonstration:
     * 0..6s   : Cold Start (Oil 34°C, Coolant 46°C -> Parti subito dolce)
     * 6..12s  : Active Warm-Up (Oil 58°C, Coolant 82°C -> Guida normale OK, max 4000 rpm)
     * 12..18s : Ready Full (Oil 94°C, Coolant 90°C -> FA20 In Temperatura, 7400 RPM OK)
     * 18..24s : Hot Cool-Down (Oil 121°C, Coolant 96°C -> Fai 1-2 min tranquilli)
     */
    private fun nextHealthScenarioSample(settings: AppSettings): TelemetryData {
        healthTick++
        val phase = ((healthTick / 75) % 4).toInt()
        val (targetOil, targetCoolant, targetRpm, targetLoad) = when (phase) {
            0 -> Quad(34f, 46f, 2100f, 30f)
            1 -> Quad(58f, 82f, 2600f, 36f)
            2 -> Quad(94f, 90f, 3400f, 42f)
            else -> Quad(121f, 96f, 2400f, 28f)
        }
        oil += (targetOil - oil) * 0.14f
        coolant += (targetCoolant - coolant) * 0.14f
        val stft = (1.8f * sin(healthTick * 0.07)).toFloat()

        return TelemetryData(
            rpm = targetRpm,
            speedKmh = 68f,
            coolantTempC = coolant,
            oilTempC = oil,
            oilTempSource = "SIM ${settings.isoTpProfile.shortBadge}",
            batteryVoltage = 14.2f,
            intakeTempC = 31f,
            timingAdvanceDeg = 21f,
            afr = 14.7f,
            stftPct = stft,
            ltftPct = -1.6f,
            engineLoadPct = targetLoad,
            throttlePct = 24f,
            mapKpa = 52f,
            baroKpa = 101.3f,
            pollingHz = 12.5f,
            gearEstimate = "4",
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
