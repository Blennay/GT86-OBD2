package com.carplay.obd.obd

import kotlin.math.abs

enum class RoadGrade(val label: String, val hint: String) {
    UPHILL("SALITA", "Carico elevato in salita"),
    FLAT("PIANURA", "Strada pianeggiante"),
    DOWNHILL("DISCESA", "Freno motore / Veleggio")
}

enum class EcoGearAdvice {
    HOLD_OPTIMAL,
    SHIFT_UP,
    SHIFT_DOWN,
    EASE_THROTTLE,
    COAST_CUTOFF,
    WARMUP_GENTLE
}

enum class EcoSeverity {
    OPTIMAL,   // Soft Emerald Green
    COASTING,  // Soft Ice Cyan (0.0 L/100km fuel cut-off)
    ADVISORY,  // Warm Amber (shift up / shift down / warmup)
    STRESS     // GT86 Crimson Red (lugging or heavy stress/consumption)
}

enum class EngineEffortLevel(val label: String) {
    ZERO("CUT-OFF"),
    LOW("RILASSATO"),
    MODERATE("MODERATO"),
    HIGH("SOTTO SFORZO")
}

data class EcoCoachState(
    val grade: RoadGrade = RoadGrade.FLAT,
    val advice: EcoGearAdvice = EcoGearAdvice.HOLD_OPTIMAL,
    val severity: EcoSeverity = EcoSeverity.OPTIMAL,
    val effortLevel: EngineEffortLevel = EngineEffortLevel.LOW,
    val headline: String = "PERFETTO",
    val shortReason: String = "FA20 rilassato nella zona ideale",
    val currentGear: String = "N",
    val targetGear: String? = null,
    val instantLPer100Km: Float = 0f,
    val isFuelCutOff: Boolean = false,
    val effortGaugeFraction: Float = 0.25f, // 0 = cut-off, 0.2..0.55 = eco ideal, >0.7 = stress
    val ecoScore: Int = 92,
    val isEngineCold: Boolean = false
)

/**
 * Real-time Toyota GT86 (FA20 2.0 Boxer N/A, 6-speed TL70) Eco & Anti-Stress Driving Coach.
 * Estimates road slope (Uphill / Flat / Downhill) from OBD2 Speed acceleration vs Engine Load/MAP,
 * prevents FA20 low-RPM lugging, protects cold oil, and computes glanceable zero-distraction guidance.
 */
class EcoCoachEngine {

    private var prevSpeedKmh: Float = 0f
    private var prevTimestampMs: Long = 0L
    private var smoothedAccelKmhPerSec: Float = 0f
    private var smoothedGradeDelta: Float = 0f
    private var smoothedEcoScore: Float = 90f
    private var currentGrade: RoadGrade = RoadGrade.FLAT

    fun reset() {
        prevSpeedKmh = 0f
        prevTimestampMs = 0L
        smoothedAccelKmhPerSec = 0f
        smoothedGradeDelta = 0f
        smoothedEcoScore = 90f
        currentGrade = RoadGrade.FLAT
    }

    fun evaluate(
        data: TelemetryData,
        nowMs: Long = System.currentTimeMillis()
    ): EcoCoachState {
        val dtSec = if (prevTimestampMs > 0L) {
            ((nowMs - prevTimestampMs) / 1000f).coerceIn(0.04f, 2.0f)
        } else {
            0.1f
        }

        val rawAccel = if (prevTimestampMs > 0L) (data.speedKmh - prevSpeedKmh) / dtSec else 0f
        // Smooth acceleration with EMA to remove 1 km/h OBD2 integer step noise
        smoothedAccelKmhPerSec = smoothedAccelKmhPerSec * 0.78f + rawAccel.coerceIn(-18f, 18f) * 0.22f
        prevSpeedKmh = data.speedKmh
        prevTimestampMs = nowMs

        val speed = data.speedKmh
        val rpm = data.rpm
        val load = data.engineLoadPct
        val throttle = data.throttlePct
        val gearInt = data.gearEstimate.toIntOrNull() ?: 0

        // 1. Estimate Road Grade (Salita / Pianura / Discesa) from GT86 drag + inertia model vs OBD2 Load
        val speedNorm = (speed / 120f).coerceIn(0f, 2.0f)
        val expectedFlatCruiseLoad = 16f + (speedNorm * speedNorm) * 26f
        val expectedAccelLoad = smoothedAccelKmhPerSec * 6.8f
        val expectedFlatLoad = (expectedFlatCruiseLoad + expectedAccelLoad).coerceIn(10f, 95f)
        val rawGradeDelta = load - expectedFlatLoad

        if (speed >= 14f) {
            smoothedGradeDelta = smoothedGradeDelta * 0.84f + rawGradeDelta * 0.16f
        } else {
            smoothedGradeDelta *= 0.85f
        }

        // Hysteresis prevents flickering between Salita / Pianura / Discesa
        currentGrade = when {
            speed < 12f -> RoadGrade.FLAT
            throttle < 7f && smoothedAccelKmhPerSec > -0.8f && speed > 22f -> RoadGrade.DOWNHILL
            smoothedGradeDelta > 15f || (load > 64f && smoothedAccelKmhPerSec < 0.7f && speed > 20f) -> RoadGrade.UPHILL
            smoothedGradeDelta < -12f -> RoadGrade.DOWNHILL
            abs(smoothedGradeDelta) < 8f -> RoadGrade.FLAT
            else -> currentGrade
        }

        // 2. Fuel Cut-Off (DFCO) & Estimated Instant L/100km for FA20 2.0L
        val isCutOff = speed > 15f && throttle < 7f && rpm > 1350f && gearInt >= 1
        val instantLPer100 = when {
            isCutOff -> 0.0f
            speed < 4f -> 0.0f
            else -> {
                // Volumetric approximation calibrated to FA20 2.0L N/A
                val fuelRateLph = (rpm / 1000f) * (load / 100f) * 2.75f + 0.55f
                ((fuelRateLph / speed) * 100f).coerceIn(2.2f, 28.0f)
            }
        }

        // 3. Cold Engine Check (FA20 oil / coolant protection)
        val isCold = (data.hasOil && data.oilTempC < 75f) ||
            (!data.hasOil && data.hasCoolant && data.coolantTempC < 75f)

        // 4. FA20 Anti-Lugging & Calm Eco Coaching Decision Tree
        val isLuggingFlat = gearInt >= 2 && rpm in 900f..1950f && load > 56f
        val isLuggingUphill = currentGrade == RoadGrade.UPHILL && gearInt >= 2 && rpm < 2450f && load > 58f
        val isHeavyStress = load > 76f || throttle > 58f || (isCold && (rpm > 3200f || load > 55f))
        val shouldShiftUp = currentGrade != RoadGrade.UPHILL &&
            gearInt in 1..5 &&
            rpm > (if (isCold) 2750f else 3100f) &&
            load < 55f &&
            throttle < 40f

        val (advice, severity, headline, reason, targetGear) = when {
            speed < 4f -> Quintuple(
                EcoGearAdvice.HOLD_OPTIMAL,
                EcoSeverity.OPTIMAL,
                if (isCold) "SCALDA MOTORE" else "PRONTO ECO",
                if (isCold) "Parti dolce sotto i 3000 giri" else "Minimo regolare • Parti con dolcezza",
                null
            )

            isCutOff -> Quintuple(
                EcoGearAdvice.COAST_CUTOFF,
                EcoSeverity.COASTING,
                "CUT-OFF  0 L",
                if (currentGrade == RoadGrade.DOWNHILL) "Discesa: tieni marcia, consumo zero"
                else "Rilascio in marcia: consumo zero",
                null
            )

            isCold && (rpm > 3200f || load > 56f) -> Quintuple(
                EcoGearAdvice.WARMUP_GENTLE,
                EcoSeverity.STRESS,
                "MOTORE FREDDO",
                "Alleggerisci: olio non ancora in temperatura",
                if (gearInt in 1..5 && rpm > 3000f) (gearInt + 1).toString() else null
            )

            isLuggingUphill -> Quintuple(
                EcoGearAdvice.SHIFT_DOWN,
                EcoSeverity.STRESS,
                "SCALA MARCIA",
                "Salita: evita sottocoppia sul boxer FA20",
                (gearInt - 1).coerceAtLeast(1).toString()
            )

            isLuggingFlat -> Quintuple(
                EcoGearAdvice.SHIFT_DOWN,
                EcoSeverity.STRESS,
                "SCALA MARCIA",
                "Giri bassi sotto carico: scala per non sforzare",
                (gearInt - 1).coerceAtLeast(1).toString()
            )

            isHeavyStress -> Quintuple(
                EcoGearAdvice.EASE_THROTTLE,
                EcoSeverity.STRESS,
                "ALLEGGERISCI",
                if (currentGrade == RoadGrade.UPHILL) "Salita: dosa il gas o scala una marcia"
                else "Troppo gas: stai consumando e sforzando",
                null
            )

            shouldShiftUp -> Quintuple(
                EcoGearAdvice.SHIFT_UP,
                EcoSeverity.ADVISORY,
                "MARCIA SU",
                "Passa in ${gearInt + 1}ª per far girare basso l'FA20",
                (gearInt + 1).toString()
            )

            currentGrade == RoadGrade.UPHILL -> Quintuple(
                EcoGearAdvice.HOLD_OPTIMAL,
                EcoSeverity.ADVISORY,
                "SALITA OK",
                "Buon regime (${rpm.toInt()} giri): tieni gas costante",
                null
            )

            currentGrade == RoadGrade.DOWNHILL -> Quintuple(
                EcoGearAdvice.COAST_CUTOFF,
                EcoSeverity.COASTING,
                "DISCESA ECO",
                "Usa il freno motore: alza il piede dal gas",
                null
            )

            else -> Quintuple(
                EcoGearAdvice.HOLD_OPTIMAL,
                EcoSeverity.OPTIMAL,
                "ECO PERFETTO",
                "FA20 rilassato • Consumo minimo",
                null
            )
        }

        // 5. Effort Level & Normalized Eco Bar (0.0 = Cut-Off, 0.20..0.55 = Eco Ideal, 0.70..1.0 = Stress)
        val effortFraction = when {
            isCutOff -> 0.05f
            isLuggingUphill || isLuggingFlat -> (0.78f + (load - 55f) / 140f).coerceIn(0.75f, 0.98f)
            else -> ((load / 100f) * 0.75f + (rpm / 7400f) * 0.25f).coerceIn(0.08f, 1.0f)
        }

        val effortLevel = when {
            isCutOff -> EngineEffortLevel.ZERO
            severity == EcoSeverity.STRESS || effortFraction > 0.68f -> EngineEffortLevel.HIGH
            effortFraction > 0.48f -> EngineEffortLevel.MODERATE
            else -> EngineEffortLevel.LOW
        }

        // 6. Rolling Eco Score (0..100)
        val instantTargetScore = when (severity) {
            EcoSeverity.COASTING -> 100f
            EcoSeverity.OPTIMAL -> 96f
            EcoSeverity.ADVISORY -> 82f
            EcoSeverity.STRESS -> 48f
        }
        smoothedEcoScore = (smoothedEcoScore * 0.97f + instantTargetScore * 0.03f).coerceIn(20f, 100f)

        return EcoCoachState(
            grade = currentGrade,
            advice = advice,
            severity = severity,
            effortLevel = effortLevel,
            headline = headline,
            shortReason = reason,
            currentGear = data.gearEstimate,
            targetGear = targetGear,
            instantLPer100Km = instantLPer100,
            isFuelCutOff = isCutOff,
            effortGaugeFraction = effortFraction,
            ecoScore = smoothedEcoScore.toInt(),
            isEngineCold = isCold
        )
    }

    private data class Quintuple<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )
}
