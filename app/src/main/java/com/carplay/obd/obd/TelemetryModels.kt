package com.carplay.obd.obd

import androidx.compose.ui.graphics.Color

/**
 * Selectable OBD2 telemetry metrics for both the 3 primary circular gauges
 * and the 4 bottom dashboard widget cards.
 */
enum class TelemetryMetric(
    val title: String,
    val shortLabel: String,
    val unit: String,
    val pidLabel: String
) {
    RPM("Giri Motore", "RPM", "RPM", "PID 010C"),
    COOLANT_TEMP("Temp. Acqua", "Acqua", "°C ECT", "PID 0105"),
    OIL_TEMP("Temp. Olio", "Olio", "°C OIL", "ISO-TP 2101"),
    BATTERY_VOLTAGE("Batteria", "Volt", "V", "ATRV / 0142"),
    SPEED("Velocità", "Vel.", "km/h", "PID 010D"),
    TIMING_ADVANCE("Anticipo", "Anticipo", "° BTDC", "PID 010E"),
    AFR("Stechiometria", "AFR", ":1 AFR", "PID 0144"),
    INTAKE_TEMP("Aria Aspirata", "IAT", "°C IAT", "PID 010F"),
    MAP_KPA("Collettore MAP", "MAP", "kPa", "PID 010B"),
    ENGINE_LOAD("Carico Motore", "Carico", "% LOAD", "PID 0104"),
    THROTTLE("Farfalla TPS", "Farfalla", "% TPS", "PID 0111")
}

data class TelemetryData(
    val rpm: Float = 0f,
    val speedKmh: Float = 0f,
    val coolantTempC: Float = Float.NaN,
    val oilTempC: Float = Float.NaN,
    val oilTempSource: String = "GT86 2101",
    val batteryVoltage: Float = Float.NaN,
    val intakeTempC: Float = Float.NaN,
    val timingAdvanceDeg: Float = Float.NaN,
    val afr: Float = Float.NaN,
    val stftPct: Float = Float.NaN,
    val ltftPct: Float = Float.NaN,
    val engineLoadPct: Float = 0f,
    val throttlePct: Float = 0f,
    val mapKpa: Float = 101.3f,
    val baroKpa: Float = 101.3f,
    val pollingHz: Float = 0f,
    val gearEstimate: String = "N",
    val milOn: Boolean = false,
    val ecuDtcCount: Int = 0,
    val lastUpdatedMs: Long = 0L
) {
    val hasCoolant: Boolean get() = !coolantTempC.isNaN()
    val hasOil: Boolean get() = !oilTempC.isNaN()
    val hasBattery: Boolean get() = !batteryVoltage.isNaN()
    val hasIntake: Boolean get() = !intakeTempC.isNaN()
    val hasTiming: Boolean get() = !timingAdvanceDeg.isNaN()
    val hasAfr: Boolean get() = !afr.isNaN()
    val hasStft: Boolean get() = !stftPct.isNaN()
    val hasLtft: Boolean get() = !ltftPct.isNaN()

    fun valueFor(metric: TelemetryMetric): Float = when (metric) {
        TelemetryMetric.RPM -> rpm
        TelemetryMetric.COOLANT_TEMP -> coolantTempC
        TelemetryMetric.OIL_TEMP -> oilTempC
        TelemetryMetric.BATTERY_VOLTAGE -> batteryVoltage
        TelemetryMetric.SPEED -> speedKmh
        TelemetryMetric.TIMING_ADVANCE -> timingAdvanceDeg
        TelemetryMetric.AFR -> afr
        TelemetryMetric.INTAKE_TEMP -> intakeTempC
        TelemetryMetric.MAP_KPA -> mapKpa
        TelemetryMetric.ENGINE_LOAD -> engineLoadPct
        TelemetryMetric.THROTTLE -> throttlePct
    }
}

data class PeakTelemetry(
    val maxRpm: Float = 0f,
    val maxSpeedKmh: Float = 0f,
    val maxCoolantC: Float = Float.NaN,
    val maxOilC: Float = Float.NaN,
    val maxTimingDeg: Float = Float.NaN,
    val maxMapKpa: Float = 0f,
    val minBatteryV: Float = Float.NaN,
    val maxBatteryV: Float = Float.NaN
) {
    fun updateWith(data: TelemetryData): PeakTelemetry {
        val nextCoolant = if (data.hasCoolant) {
            if (maxCoolantC.isNaN()) data.coolantTempC else maxOf(maxCoolantC, data.coolantTempC)
        } else maxCoolantC

        val nextOil = if (data.hasOil) {
            if (maxOilC.isNaN()) data.oilTempC else maxOf(maxOilC, data.oilTempC)
        } else maxOilC

        val nextTiming = if (data.hasTiming) {
            if (maxTimingDeg.isNaN()) data.timingAdvanceDeg else maxOf(maxTimingDeg, data.timingAdvanceDeg)
        } else maxTimingDeg

        val nextMinBatt = if (data.hasBattery && data.batteryVoltage > 5f) {
            if (minBatteryV.isNaN()) data.batteryVoltage else minOf(minBatteryV, data.batteryVoltage)
        } else minBatteryV

        val nextMaxBatt = if (data.hasBattery && data.batteryVoltage > 5f) {
            if (maxBatteryV.isNaN()) data.batteryVoltage else maxOf(maxBatteryV, data.batteryVoltage)
        } else maxBatteryV

        return copy(
            maxRpm = maxOf(maxRpm, data.rpm),
            maxSpeedKmh = maxOf(maxSpeedKmh, data.speedKmh),
            maxCoolantC = nextCoolant,
            maxOilC = nextOil,
            maxTimingDeg = nextTiming,
            maxMapKpa = maxOf(maxMapKpa, data.mapKpa),
            minBatteryV = nextMinBatt,
            maxBatteryV = nextMaxBatt
        )
    }

    fun peakFor(metric: TelemetryMetric): Float = when (metric) {
        TelemetryMetric.RPM -> maxRpm
        TelemetryMetric.COOLANT_TEMP -> maxCoolantC
        TelemetryMetric.OIL_TEMP -> maxOilC
        TelemetryMetric.BATTERY_VOLTAGE -> maxBatteryV
        TelemetryMetric.SPEED -> maxSpeedKmh
        TelemetryMetric.TIMING_ADVANCE -> maxTimingDeg
        TelemetryMetric.MAP_KPA -> maxMapKpa
        else -> Float.NaN
    }
}

sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data class Connecting(val deviceName: String) : ConnectionState()
    data class Initializing(val step: String) : ConnectionState()
    data class Connected(val deviceName: String, val protocol: String) : ConnectionState()
    data object Simulating : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}

data class BluetoothDeviceItem(
    val name: String,
    val address: String,
    val isLikelyObd: Boolean
)

enum class DtcSeverity(val label: String) {
    CONFIRMED("CONFERMATO (03)"),
    PENDING("PENDENTE (07)")
}

data class DtcCode(
    val code: String,
    val description: String,
    val severity: DtcSeverity = DtcSeverity.CONFIRMED
)

data class EcuStatusSummary(
    val milOn: Boolean = false,
    val dtcCount: Int = 0
)

enum class LogDirection { TX, RX, INFO, ERROR }

data class LogEntry(
    val timestamp: String,
    val direction: LogDirection,
    val message: String
)

enum class IsoTpFormula(val label: String) {
    A_MINUS_40("Byte[i] - 40 (°C)"),
    A_MINUS_50("Byte[i] - 50 (°C)"),
    AB_DIV_10_MINUS_40("(A·256 + B) / 10 - 40 (°C)"),
    AB_DIV_10_MINUS_273("(A·256 + B) / 10 - 273.15 (°C)"),
    A_DIV_2_MINUS_40("Byte[i] / 2 - 40 (°C)");

    fun evaluate(bytes: List<Int>, byteOffset: Int = 0): Float? {
        if (byteOffset < 0 || byteOffset >= bytes.size) return null
        val a = bytes[byteOffset]
        return when (this) {
            A_MINUS_40 -> a - 40f
            A_MINUS_50 -> a - 50f
            AB_DIV_10_MINUS_40 -> {
                if (byteOffset + 1 >= bytes.size) return null
                ((a * 256 + bytes[byteOffset + 1]) / 10f) - 40f
            }
            AB_DIV_10_MINUS_273 -> {
                if (byteOffset + 1 >= bytes.size) return null
                ((a * 256 + bytes[byteOffset + 1]) / 10f) - 273.15f
            }
            A_DIV_2_MINUS_40 -> (a / 2f) - 40f
        }
    }
}

enum class IsoTpOilProfile(
    val displayName: String,
    val shortBadge: String,
    val txHeader: String,
    val rxFilter: String,
    val commandHex: String,
    val byteOffset: Int,
    val formula: IsoTpFormula,
    val tryStandard015CFirst: Boolean
) {
    GT86_FA20_2101(
        displayName = "Toyota GT86 / BRZ 2013 (FA20 • ISO-TP 2101)",
        shortBadge = "GT86 2101",
        txHeader = "7E0",
        rxFilter = "7E8",
        commandHex = "2101",
        byteOffset = 28, // Torque Pro FA20 Oil Temp = AC - 40 (index 28 in 61 01 payload)
        formula = IsoTpFormula.A_MINUS_40,
        tryStandard015CFirst = false
    ),
    GT86_FA20_UDS_ALT(
        displayName = "Toyota GT86 / Subaru (UDS 221107 / 015C)",
        shortBadge = "FA20 221107",
        txHeader = "7E0",
        rxFilter = "7E8",
        commandHex = "221107",
        byteOffset = 0,
        formula = IsoTpFormula.A_MINUS_40,
        tryStandard015CFirst = true
    ),
    AUTO_STANDARD(
        displayName = "Standard OBD-II (015C → ISO-TP 22F45C)",
        shortBadge = "STD 015C",
        txHeader = "7E0",
        rxFilter = "7E8",
        commandHex = "22F45C",
        byteOffset = 0,
        formula = IsoTpFormula.A_MINUS_40,
        tryStandard015CFirst = true
    ),
    CUSTOM(
        displayName = "PID Esteso Personalizzato (ISO-TP)",
        shortBadge = "CUSTOM PID",
        txHeader = "7E0",
        rxFilter = "7E8",
        commandHex = "2101",
        byteOffset = 28,
        formula = IsoTpFormula.A_MINUS_40,
        tryStandard015CFirst = false
    )
}

/**
 * Authentic 2013 Toyota GT86 (ZN6 German Full Spec + TRD Kit) cockpit themes
 * matched directly to the OEM 2013 cluster (charcoal wavy mesh, satin silver rings,
 * white RPM crescent track band, and GT86 crimson-red needles/accents).
 */
enum class Gt86CockpitTheme(
    val label: String,
    val subtitle: String,
    val primary: Color,
    val secondary: Color,
    val glow: Color,
    val stitchRed: Color,
    val isWhiteCenterDial: Boolean = false
) {
    GT86_OEM_CLUSTER(
        label = "GT86 OEM",
        subtitle = "Cruscotto 2013: Fascia Bianca RPM + Mesh + Rosso",
        primary = Color(0xFFE52822),
        secondary = Color(0xFFFF4B3A),
        glow = Color(0x2EE52822),
        stitchRed = Color(0xFFE52822),
        isWhiteCenterDial = true
    ),
    TRD_DARK_CARBON(
        label = "GT86 Dark",
        subtitle = "Full Antracite Mesh + Accenti Rossi GT86",
        primary = Color(0xFFE52822),
        secondary = Color(0xFFFF453A),
        glow = Color(0x33E52822),
        stitchRed = Color(0xFFE52822),
        isWhiteCenterDial = false
    ),
    AMBER_NIGHT(
        label = "Night Amber",
        subtitle = "Illuminazione Notturna Ambra GT86",
        primary = Color(0xFFFF5A1F),
        secondary = Color(0xFFFF9642),
        glow = Color(0x2EFF5A1F),
        stitchRed = Color(0xFFFF5A1F),
        isWhiteCenterDial = false
    ),
    CARPLAY_ICE(
        label = "Silver Ice",
        subtitle = "Argento Satinato + Accento Ghiaccio",
        primary = Color(0xFFD2D8E2),
        secondary = Color(0xFF64D2FF),
        glow = Color(0x2864D2FF),
        stitchRed = Color(0xFFE52822),
        isWhiteCenterDial = false
    )
}

data class AppSettings(
    val redlineRpm: Int = 7400, // 2013 GT86 FA20 authentic redline!
    val maxRpmScale: Int = 9000, // 2013 GT86 authentic 9000 RPM dial!
    val coolantWarnC: Float = 104f,
    val oilWarnC: Float = 125f, // Critical for FA20 boxer without oil cooler
    val lowBatteryV: Float = 11.8f,
    val isoTpProfile: IsoTpOilProfile = IsoTpOilProfile.GT86_FA20_2101,
    val customTxHeader: String = "7E0",
    val customRxFilter: String = "7E8",
    val customOilCommand: String = "2101",
    val customOilByteOffset: Int = 28,
    val customOilFormula: IsoTpFormula = IsoTpFormula.A_MINUS_40,
    val autoReconnect: Boolean = true,
    val cockpitTheme: Gt86CockpitTheme = Gt86CockpitTheme.GT86_OEM_CLUSTER,
    val primaryGauges: List<TelemetryMetric> = DEFAULT_PRIMARY_GAUGES,
    val secondaryWidgets: List<TelemetryMetric> = DEFAULT_SECONDARY_WIDGETS
) {
    companion object {
        val DEFAULT_PRIMARY_GAUGES = listOf(
            TelemetryMetric.RPM,
            TelemetryMetric.COOLANT_TEMP,
            TelemetryMetric.OIL_TEMP
        )
        val DEFAULT_SECONDARY_WIDGETS = listOf(
            TelemetryMetric.BATTERY_VOLTAGE,
            TelemetryMetric.TIMING_ADVANCE,
            TelemetryMetric.INTAKE_TEMP,
            TelemetryMetric.THROTTLE
        )
    }

    val activeTxHeader: String
        get() = if (isoTpProfile == IsoTpOilProfile.CUSTOM) customTxHeader else isoTpProfile.txHeader

    val activeRxFilter: String
        get() = if (isoTpProfile == IsoTpOilProfile.CUSTOM) customRxFilter else isoTpProfile.rxFilter

    val activeOilCommand: String
        get() = if (isoTpProfile == IsoTpOilProfile.CUSTOM) customOilCommand else isoTpProfile.commandHex

    val activeOilByteOffset: Int
        get() = if (isoTpProfile == IsoTpOilProfile.CUSTOM) customOilByteOffset else isoTpProfile.byteOffset

    val activeOilFormula: IsoTpFormula
        get() = if (isoTpProfile == IsoTpOilProfile.CUSTOM) customOilFormula else isoTpProfile.formula
}
