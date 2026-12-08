package com.carplay.obd

import com.carplay.obd.obd.EcoCoachEngine
import com.carplay.obd.obd.EcoGearAdvice
import com.carplay.obd.obd.EcoSeverity
import com.carplay.obd.obd.RoadGrade
import com.carplay.obd.obd.TelemetryData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EcoCoachEngineTest {

    @Test
    fun detectsUphillLuggingAndSuggestsDownshift() {
        val engine = EcoCoachEngine()
        var state = engine.evaluate(
            TelemetryData(rpm = 2100f, speedKmh = 60f, engineLoadPct = 72f, throttlePct = 42f, oilTempC = 95f, gearEstimate = "5"),
            nowMs = 1000L
        )
        // Feed several steady samples at constant speed & high load to trigger uphill grade detection
        for (i in 1..20) {
            state = engine.evaluate(
                TelemetryData(rpm = 2100f, speedKmh = 60f, engineLoadPct = 72f, throttlePct = 42f, oilTempC = 95f, gearEstimate = "5"),
                nowMs = 1000L + i * 100L
            )
        }
        assertEquals(RoadGrade.UPHILL, state.grade)
        assertEquals(EcoGearAdvice.SHIFT_DOWN, state.advice)
        assertEquals("4", state.targetGear)
        assertEquals(EcoSeverity.STRESS, state.severity)
    }

    @Test
    fun detectsDownhillFuelCutOff() {
        val engine = EcoCoachEngine()
        var state = engine.evaluate(
            TelemetryData(rpm = 2800f, speedKmh = 72f, engineLoadPct = 14f, throttlePct = 2f, oilTempC = 95f, gearEstimate = "4"),
            nowMs = 1000L
        )
        for (i in 1..15) {
            state = engine.evaluate(
                TelemetryData(rpm = 2800f, speedKmh = 72f, engineLoadPct = 14f, throttlePct = 2f, oilTempC = 95f, gearEstimate = "4"),
                nowMs = 1000L + i * 100L
            )
        }
        assertEquals(RoadGrade.DOWNHILL, state.grade)
        assertTrue(state.isFuelCutOff)
        assertEquals(0.0f, state.instantLPer100Km, 0.01f)
        assertEquals(EcoSeverity.COASTING, state.severity)
    }

    @Test
    fun detectsFlatCruiseShiftUp() {
        val engine = EcoCoachEngine()
        var state = engine.evaluate(
            TelemetryData(rpm = 3550f, speedKmh = 66f, engineLoadPct = 28f, throttlePct = 20f, oilTempC = 95f, gearEstimate = "3"),
            nowMs = 1000L
        )
        for (i in 1..10) {
            state = engine.evaluate(
                TelemetryData(rpm = 3550f, speedKmh = 66f, engineLoadPct = 28f, throttlePct = 20f, oilTempC = 95f, gearEstimate = "3"),
                nowMs = 1000L + i * 100L
            )
        }
        assertEquals(RoadGrade.FLAT, state.grade)
        assertEquals(EcoGearAdvice.SHIFT_UP, state.advice)
        assertEquals("4", state.targetGear)
    }
}
