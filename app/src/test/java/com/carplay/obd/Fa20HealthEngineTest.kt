package com.carplay.obd

import com.carplay.obd.obd.AppSettings
import com.carplay.obd.obd.EcuStatusSummary
import com.carplay.obd.obd.Fa20HealthEngine
import com.carplay.obd.obd.HealthCheckStatus
import com.carplay.obd.obd.TelemetryData
import com.carplay.obd.obd.WarmupPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Fa20HealthEngineTest {

    private val settings = AppSettings()

    @Test
    fun evaluatesAllFourThermalPhasesAndColdLimit() {
        // 1. Cold start (< 42°C) -> gentle driving advised
        val cold = Fa20HealthEngine.evaluate(
            TelemetryData(oilTempC = 32f, coolantTempC = 45f, rpm = 2200f, engineLoadPct = 30f, batteryVoltage = 14.2f, ltftPct = -1.5f, stftPct = 1.0f),
            EcuStatusSummary(), 0, settings
        )
        assertEquals(WarmupPhase.COLD_START, cold.phase)
        assertFalse(cold.isExceedingColdLimit)
        assertEquals(HealthCheckStatus.GOOD, cold.fuelTrimStatus)

        // 2. Active warm-up + abusing >4000 rpm -> triggers cold limit alert!
        val abused = Fa20HealthEngine.evaluate(
            TelemetryData(oilTempC = 58f, coolantTempC = 82f, rpm = 4800f, engineLoadPct = 75f, batteryVoltage = 14.2f, ltftPct = 12.5f, stftPct = 4.0f),
            EcuStatusSummary(), 0, settings
        )
        assertEquals(WarmupPhase.ACTIVE_WARMUP, abused.phase)
        assertTrue(abused.isExceedingColdLimit)
        assertEquals(HealthCheckStatus.ALERT, abused.fuelTrimStatus)

        // 3. Ready full (Oil 94°C, Coolant 90°C)
        val ready = Fa20HealthEngine.evaluate(
            TelemetryData(oilTempC = 94f, coolantTempC = 90f, rpm = 5000f, engineLoadPct = 80f, batteryVoltage = 14.2f, ltftPct = 0.8f, stftPct = -0.4f),
            EcuStatusSummary(), 0, settings
        )
        assertEquals(WarmupPhase.READY_FULL, ready.phase)
        assertFalse(ready.isExceedingColdLimit)

        // 4. Hot cool-down (Oil 121°C)
        val hot = Fa20HealthEngine.evaluate(
            TelemetryData(oilTempC = 121f, coolantTempC = 96f, rpm = 2400f, engineLoadPct = 25f, batteryVoltage = 14.1f),
            EcuStatusSummary(milOn = true, dtcCount = 1), 1, settings
        )
        assertEquals(WarmupPhase.COOLDOWN, hot.phase)
        assertEquals(HealthCheckStatus.ALERT, hot.ecuStatus)
    }
}
