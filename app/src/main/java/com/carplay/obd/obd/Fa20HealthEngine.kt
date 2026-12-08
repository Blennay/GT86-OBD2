package com.carplay.obd.obd

import kotlin.math.abs

enum class WarmupPhase(val label: String, val rpmGuidance: String) {
    COLD_START("AVVIO A FREDDO", "Parti subito dolce • Non scaldare fermo"),
    ACTIVE_WARMUP("RISCALDAMENTO ATTIVO", "Guida normale OK • Evita WOT e > 4000 rpm"),
    READY_FULL("FA20 IN TEMPERATURA", "Piena prestazione OK • 7400 RPM"),
    COOLDOWN("RAFFREDDAMENTO OLIO", "Fai 1–2 min tranquilli prima di spegnere")
}

enum class HealthCheckStatus(val badge: String) {
    GOOD("OK"),
    WATCH("ATTENZIONE"),
    ALERT("ALLERTA"),
    UNKNOWN("--")
}

data class Fa20HealthState(
    val phase: WarmupPhase = WarmupPhase.READY_FULL,
    val headline: String = "FA20 PRONTA",
    val detail: String = "Olio e acqua in temperatura ottimale",
    val rpmLimitHint: String = "7400 RPM OK",
    val isExceedingColdLimit: Boolean = false,
    val warmupProgress: Float = 1f, // 0..1 mapped from 25°C -> 78°C oil temp
    val referenceTempC: Float = Float.NaN,
    val isUsingOilTemp: Boolean = true,
    val thermalDeltaC: Float? = null,
    val fuelTrimStatus: HealthCheckStatus = HealthCheckStatus.GOOD,
    val fuelTrimLabel: String = "Carburazione ottima",
    val electricalStatus: HealthCheckStatus = HealthCheckStatus.GOOD,
    val electricalLabel: String = "Alternatore OK",
    val ecuStatus: HealthCheckStatus = HealthCheckStatus.GOOD,
    val ecuLabel: String = "Spia MIL spenta • 0 errori"
)

/**
 * Engineering-accurate Warm-Up & Health monitor for the 2013 Toyota GT86 (FA20 D-4S Boxer):
 * - Encourages immediate gentle normal driving after initial oil pressure stabilization (~20-30s)
 *   rather than prolonged stationary idling (which causes fuel dilution & cold wear).
 * - Protects tight FA20 rod bearings from WOT / high-RPM (>4000 rpm) until oil reaches ~75°C.
 * - Advises cool-down driving when oil exceeds 118°C (2013 FA20 has no factory oil-water cooler).
 * - Continuously validates Fuel Trims (LTFT/STFT), Alternator voltage, and ECU MIL status.
 */
object Fa20HealthEngine {

    fun evaluate(
        data: TelemetryData,
        ecuSummary: EcuStatusSummary,
        dtcCount: Int,
        settings: AppSettings
    ): Fa20HealthState {
        val usingOil = data.hasOil
        val refTemp = when {
            data.hasOil -> data.oilTempC
            data.hasCoolant -> data.coolantTempC
            else -> Float.NaN
        }

        val coolantReady = !data.hasCoolant || data.coolantTempC >= 78f
        val oilReadyThreshold = 75f
        val cooldownThreshold = (settings.oilWarnC - 7f).coerceIn(115f, 122f)

        val phase = when {
            refTemp.isNaN() -> WarmupPhase.ACTIVE_WARMUP
            refTemp >= cooldownThreshold -> WarmupPhase.COOLDOWN
            refTemp >= oilReadyThreshold && coolantReady -> WarmupPhase.READY_FULL
            refTemp >= 42f -> WarmupPhase.ACTIVE_WARMUP
            else -> WarmupPhase.COLD_START
        }

        // Only warn during cold/warmup if driver abuses WOT or > 4000 rpm while oil is still cold
        val exceedingColdLimit = (phase == WarmupPhase.COLD_START || phase == WarmupPhase.ACTIVE_WARMUP) &&
            (data.rpm > 4000f || data.engineLoadPct > 68f || data.throttlePct > 55f)

        val (headline, detail, rpmHint) = when {
            exceedingColdLimit -> Triple(
                "TROPPO CARICO A FREDDO",
                "Riduci gas e giri finché l'olio non supera i 75°C",
                "MAX 4000 RPM"
            )
            phase == WarmupPhase.COLD_START -> Triple(
                "PARTI SUBITO DOLCE",
                "Non scaldare da fermo: guida normale per scaldare prima l'FA20",
                "GUIDA NORMALE"
            )
            phase == WarmupPhase.ACTIVE_WARMUP -> Triple(
                "RISCALDAMENTO ATTIVO",
                "Guida fluida e normale OK • Evita pieno gas e oltre 4000 giri",
                "MAX 4000 RPM"
            )
            phase == WarmupPhase.COOLDOWN -> Triple(
                "FASE COOL-DOWN OLIO",
                "Olio molto caldo: fai 1–2 min tranquilli prima di spegnere",
                "GUIDA CALMA"
            )
            else -> Triple(
                "FA20 IN TEMPERATURA",
                "Olio e acqua a regime ideale • Piena protezione bronzine",
                "${settings.redlineRpm} RPM OK"
            )
        }

        val progress = if (refTemp.isNaN()) 0f
        else ((refTemp - 25f) / (oilReadyThreshold - 25f)).coerceIn(0.04f, 1f)

        val delta = if (data.hasOil && data.hasCoolant) data.oilTempC - data.coolantTempC else null

        // Fuel Trim evaluation (LTFT + STFT)
        val (ftStatus, ftLabel) = when {
            !data.hasLtft && !data.hasStft -> HealthCheckStatus.UNKNOWN to "In attesa dati ECU"
            else -> {
                val ltftAbs = if (data.hasLtft) abs(data.ltftPct) else 0f
                val totalAbs = abs((if (data.hasLtft) data.ltftPct else 0f) + (if (data.hasStft) data.stftPct else 0f))
                when {
                    ltftAbs >= 10f || totalAbs >= 15f ->
                        HealthCheckStatus.ALERT to "Deriva alta: controlla MAF/aspirazione"
                    ltftAbs >= 6f || totalAbs >= 10f ->
                        HealthCheckStatus.WATCH to "Lieve correzione carburazione"
                    else ->
                        HealthCheckStatus.GOOD to "Carburazione D-4S ottima"
                }
            }
        }

        // Electrical health evaluation
        val (elecStatus, elecLabel) = when {
            !data.hasBattery -> HealthCheckStatus.UNKNOWN to "In attesa lettura"
            data.batteryVoltage < settings.lowBatteryV ->
                HealthCheckStatus.ALERT to "Tensione bassa (< ${settings.lowBatteryV}V)"
            data.batteryVoltage > 15.0f ->
                HealthCheckStatus.ALERT to "Sovratensione alternatore!"
            data.batteryVoltage >= 13.4f ->
                HealthCheckStatus.GOOD to "Alternatore in carica regolare"
            else ->
                HealthCheckStatus.WATCH to "Solo batteria (motore spento o basso)"
        }

        // ECU MIL / DTC health evaluation
        val (ecuSt, ecuLbl) = when {
            ecuSummary.milOn || dtcCount > 0 ->
                HealthCheckStatus.ALERT to "Spia MIL attiva • $dtcCount codici in ECU"
            else ->
                HealthCheckStatus.GOOD to "Spia MIL spenta • 0 errori"
        }

        return Fa20HealthState(
            phase = phase,
            headline = headline,
            detail = detail,
            rpmLimitHint = rpmHint,
            isExceedingColdLimit = exceedingColdLimit,
            warmupProgress = progress,
            referenceTempC = refTemp,
            isUsingOilTemp = usingOil,
            thermalDeltaC = delta,
            fuelTrimStatus = ftStatus,
            fuelTrimLabel = ftLabel,
            electricalStatus = elecStatus,
            electricalLabel = elecLabel,
            ecuStatus = ecuSt,
            ecuLabel = ecuLbl
        )
    }
}
