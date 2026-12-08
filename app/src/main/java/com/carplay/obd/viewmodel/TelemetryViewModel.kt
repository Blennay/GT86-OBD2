package com.carplay.obd.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.carplay.obd.obd.AppSettings
import com.carplay.obd.obd.BluetoothDeviceItem
import com.carplay.obd.obd.ConnectionState
import com.carplay.obd.obd.DtcCode
import com.carplay.obd.obd.DtcSeverity
import com.carplay.obd.obd.EcoCoachEngine
import com.carplay.obd.obd.EcoCoachState
import com.carplay.obd.obd.EcuStatusSummary
import com.carplay.obd.obd.Elm327BluetoothClient
import com.carplay.obd.obd.Fa20HealthEngine
import com.carplay.obd.obd.Fa20HealthState
import com.carplay.obd.obd.Gt86CockpitTheme
import com.carplay.obd.obd.IsoTpFormula
import com.carplay.obd.obd.IsoTpOilProfile
import com.carplay.obd.obd.LogDirection
import com.carplay.obd.obd.LogEntry
import com.carplay.obd.obd.PeakTelemetry
import com.carplay.obd.obd.TelemetryData
import com.carplay.obd.obd.TelemetryMetric
import com.carplay.obd.obd.TelemetrySimulator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CarPlayTab(val label: String) {
    GAUGES("Plancia"),
    DIAGNOSTICS("Errori ECU"),
    SETTINGS("Setup"),
    ECO("ECO"),
    HEALTH("Salute")
}

class TelemetryViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("gt86_trd_obd_prefs", Context.MODE_PRIVATE)
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val simulator = TelemetrySimulator()
    private val ecoEngine = EcoCoachEngine()

    private val _selectedTab = MutableStateFlow(CarPlayTab.GAUGES)
    val selectedTab: StateFlow<CarPlayTab> = _selectedTab.asStateFlow()

    private val _ecoState = MutableStateFlow(EcoCoachState())
    val ecoState: StateFlow<EcoCoachState> = _ecoState.asStateFlow()

    private val _healthState = MutableStateFlow(Fa20HealthState())
    val healthState: StateFlow<Fa20HealthState> = _healthState.asStateFlow()

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _telemetry = MutableStateFlow(TelemetryData())
    val telemetry: StateFlow<TelemetryData> = _telemetry.asStateFlow()

    private val _peaks = MutableStateFlow(PeakTelemetry())
    val peaks: StateFlow<PeakTelemetry> = _peaks.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<BluetoothDeviceItem>>(emptyList())
    val pairedDevices: StateFlow<List<BluetoothDeviceItem>> = _pairedDevices.asStateFlow()

    private val _showDevicePicker = MutableStateFlow(false)
    val showDevicePicker: StateFlow<Boolean> = _showDevicePicker.asStateFlow()

    private val _showGaugeCustomizer = MutableStateFlow(false)
    val showGaugeCustomizer: StateFlow<Boolean> = _showGaugeCustomizer.asStateFlow()

    private val _ecuStatus = MutableStateFlow(EcuStatusSummary())
    val ecuStatus: StateFlow<EcuStatusSummary> = _ecuStatus.asStateFlow()

    private val _dtcs = MutableStateFlow<List<DtcCode>>(emptyList())
    val dtcs: StateFlow<List<DtcCode>> = _dtcs.asStateFlow()

    private val _isDtcLoading = MutableStateFlow(false)
    val isDtcLoading: StateFlow<Boolean> = _isDtcLoading.asStateFlow()

    private val _dtcFeedback = MutableStateFlow<String?>(null)
    val dtcFeedback: StateFlow<String?> = _dtcFeedback.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private val _lastDeviceAddress = MutableStateFlow(prefs.getString("last_mac", "") ?: "")
    val lastDeviceAddress: StateFlow<String> = _lastDeviceAddress.asStateFlow()

    private val _lastDeviceName = MutableStateFlow(prefs.getString("last_name", "") ?: "")
    val lastDeviceName: StateFlow<String> = _lastDeviceName.asStateFlow()

    private val client = Elm327BluetoothClient(application.applicationContext) { dir, msg ->
        appendLog(dir, msg)
    }

    private var activeJob: Job? = null

    init {
        appendLog(LogDirection.INFO, "GT86 TRD Telemetry pronto (FA20 ZN6 • ISO-TP 2101)")
        refreshPairedDevices()
        startDemoMode()
    }

    fun selectTab(tab: CarPlayTab) {
        _selectedTab.value = tab
    }

    fun openDevicePicker() {
        refreshPairedDevices()
        _showDevicePicker.value = true
    }

    fun closeDevicePicker() {
        _showDevicePicker.value = false
    }

    fun openGaugeCustomizer() {
        _showGaugeCustomizer.value = true
    }

    fun closeGaugeCustomizer() {
        _showGaugeCustomizer.value = false
    }

    fun setPrimaryGauge(slotIndex: Int, metric: TelemetryMetric) {
        if (slotIndex !in 0..2) return
        updateSettings { current ->
            val next = current.primaryGauges.toMutableList()
            next[slotIndex] = metric
            current.copy(primaryGauges = next)
        }
    }

    fun setSecondaryWidget(slotIndex: Int, metric: TelemetryMetric) {
        if (slotIndex !in 0..3) return
        updateSettings { current ->
            val next = current.secondaryWidgets.toMutableList()
            next[slotIndex] = metric
            current.copy(secondaryWidgets = next)
        }
    }

    fun resetDefaultGauges() {
        updateSettings { current ->
            current.copy(
                primaryGauges = AppSettings.DEFAULT_PRIMARY_GAUGES,
                secondaryWidgets = AppSettings.DEFAULT_SECONDARY_WIDGETS
            )
        }
    }

    fun refreshPairedDevices() {
        _pairedDevices.value = client.getPairedDevices()
    }

    fun isBluetoothEnabled(): Boolean = client.isBluetoothEnabled()

    fun startDemoMode() {
        stopCurrentSession()
        _connectionState.value = ConnectionState.Simulating
        appendLog(LogDirection.INFO, "Simulazione Toyota GT86 2013 (FA20 • 7400 RPM) attiva")

        activeJob = viewModelScope.launch {
            while (isActive) {
                val isEcoTab = _selectedTab.value == CarPlayTab.ECO
                val isHealthTab = _selectedTab.value == CarPlayTab.HEALTH
                val sample = simulator.nextSample(
                    settings = _settings.value,
                    ecoScenarioMode = isEcoTab,
                    healthScenarioMode = isHealthTab
                )
                _telemetry.value = sample
                _peaks.update { it.updateWith(sample) }
                _ecoState.value = ecoEngine.evaluate(sample)
                _healthState.value = Fa20HealthEngine.evaluate(
                    data = sample,
                    ecuSummary = _ecuStatus.value,
                    dtcCount = _dtcs.value.size,
                    settings = _settings.value
                )
                delay(80)
            }
        }
    }

    fun connectToDevice(device: BluetoothDeviceItem) {
        _showDevicePicker.value = false
        stopCurrentSession()

        prefs.edit()
            .putString("last_mac", device.address)
            .putString("last_name", device.name)
            .apply()
        _lastDeviceAddress.value = device.address
        _lastDeviceName.value = device.name

        activeJob = viewModelScope.launch {
            var attempt = 0
            while (isActive) {
                attempt++
                _connectionState.value = ConnectionState.Connecting(device.name)
                val initResult = client.connectAndInitialize(device.address) { step ->
                    _connectionState.value = ConnectionState.Initializing(step)
                }

                if (initResult.isFailure) {
                    val err = initResult.exceptionOrNull()?.message ?: "Errore connessione Bluetooth"
                    _connectionState.value = ConnectionState.Error(err)
                    if (!_settings.value.autoReconnect || attempt >= 3) break
                    appendLog(LogDirection.INFO, "Riconnessione automatica tra 3s (tentativo ${attempt + 1}/3)…")
                    delay(3000)
                    continue
                }

                val protocol = initResult.getOrDefault("CAN ISO 15765-4")
                _connectionState.value = ConnectionState.Connected(device.name, protocol)
                attempt = 0

                var cycle = 0
                var hzWindowStart = System.currentTimeMillis()
                var hzCounter = 0

                try {
                    while (isActive) {
                        val updated = client.pollTelemetryCycle(
                            cycleIndex = cycle,
                            previous = _telemetry.value,
                            settings = _settings.value
                        )
                        cycle++
                        hzCounter++
                        val now = System.currentTimeMillis()
                        val elapsedMs = now - hzWindowStart
                        val currentHz = if (elapsedMs >= 1000L) {
                            val h = (hzCounter * 1000f) / elapsedMs.toFloat()
                            hzCounter = 0
                            hzWindowStart = now
                            h
                        } else {
                            updated.pollingHz
                        }

                        val finalSample = updated.copy(pollingHz = currentHz)
                        _telemetry.value = finalSample
                        _peaks.update { it.updateWith(finalSample) }
                        _ecoState.value = ecoEngine.evaluate(finalSample)
                        _healthState.value = Fa20HealthEngine.evaluate(
                            data = finalSample,
                            ecuSummary = _ecuStatus.value,
                            dtcCount = _dtcs.value.size,
                            settings = _settings.value
                        )
                    }
                } catch (e: Exception) {
                    appendLog(LogDirection.ERROR, "Polling interrotto: ${e.message}")
                    client.disconnect()
                    _connectionState.value = ConnectionState.Error(
                        e.message ?: "Connessione ELM327 persa"
                    )
                    if (!_settings.value.autoReconnect) break
                    delay(2500)
                }
            }
        }
    }

    fun reconnectLastDevice() {
        val mac = _lastDeviceAddress.value
        val name = _lastDeviceName.value.ifBlank { "ELM327 GT86" }
        if (mac.isNotBlank()) {
            connectToDevice(BluetoothDeviceItem(name = name, address = mac, isLikelyObd = true))
        } else {
            openDevicePicker()
        }
    }

    fun disconnect() {
        stopCurrentSession()
        _connectionState.value = ConnectionState.Disconnected
        _telemetry.value = TelemetryData()
        appendLog(LogDirection.INFO, "Disconnesso dall'adattatore ELM327")
    }

    fun resetPeaks() {
        _peaks.value = PeakTelemetry()
        appendLog(LogDirection.INFO, "Valori di picco azzerati")
    }

    fun readDtcs() {
        viewModelScope.launch {
            _isDtcLoading.value = true
            _dtcFeedback.value = null
            try {
                when (_connectionState.value) {
                    is ConnectionState.Simulating -> {
                        delay(450)
                        val demoCodes = listOf(
                            DtcCode(
                                code = "P0420",
                                description = "Efficienza catalizzatore sotto soglia (tipico con scarico sportivo)",
                                severity = DtcSeverity.CONFIRMED
                            ),
                            DtcCode(
                                code = "P0016",
                                description = "Correlazione albero motore / camme B1 Sensore A (OCV FA20)",
                                severity = DtcSeverity.PENDING
                            )
                        )
                        _dtcs.value = demoCodes
                        _ecuStatus.value = EcuStatusSummary(milOn = true, dtcCount = demoCodes.size)
                        _dtcFeedback.value = "Scansione Demo completata: trovati ${demoCodes.size} codici FA20"
                        appendLog(LogDirection.INFO, "Demo DTC: trovati ${demoCodes.size} codici (Mode 03 + 07)")
                    }
                    is ConnectionState.Connected -> {
                        val (summary, found) = client.readEcuStatusAndDtcs()
                        _ecuStatus.value = summary
                        _dtcs.value = found
                        _dtcFeedback.value = if (found.isEmpty()) {
                            "Scansione ECU completata: nessun errore memorizzato."
                        } else {
                            "Trovati ${found.size} codici guasto (Mode 03 + Mode 07)."
                        }
                        appendLog(LogDirection.INFO, "Scansione ECU FA20: ${found.size} DTC, MIL=${summary.milOn}")
                    }
                    else -> {
                        _dtcFeedback.value = "Connetti ELM327 via Bluetooth o avvia la Modalità Demo."
                        appendLog(LogDirection.ERROR, "Impossibile leggere DTC: adattatore disconnesso")
                    }
                }
            } catch (e: Exception) {
                _dtcFeedback.value = "Errore lettura centralina: ${e.message}"
                appendLog(LogDirection.ERROR, "Errore lettura DTC: ${e.message}")
            } finally {
                _isDtcLoading.value = false
            }
        }
    }

    fun clearDtcs() {
        viewModelScope.launch {
            _isDtcLoading.value = true
            _dtcFeedback.value = null
            try {
                when (_connectionState.value) {
                    is ConnectionState.Simulating -> {
                        delay(350)
                        _dtcs.value = emptyList()
                        _ecuStatus.value = EcuStatusSummary(milOn = false, dtcCount = 0)
                        _dtcFeedback.value = "Memoria errori Demo azzerata e spia MIL spenta."
                        appendLog(LogDirection.INFO, "Demo DTC azzerati (Mode 04 simulato)")
                    }
                    is ConnectionState.Connected -> {
                        val ok = client.clearStoredDtcs()
                        if (ok) {
                            _dtcs.value = emptyList()
                            _ecuStatus.value = EcuStatusSummary(milOn = false, dtcCount = 0)
                            _dtcFeedback.value = "Errori cancellati con successo! Spia motore (MIL) spenta."
                            appendLog(LogDirection.INFO, "Memoria errori ECU FA20 cancellata (Mode 04)")
                        } else {
                            _dtcFeedback.value = "La centralina non ha confermato il reset. Verifica quadro acceso (ON)."
                        }
                    }
                    else -> {
                        _dtcFeedback.value = "Connetti prima ELM327 con quadro acceso (ON)."
                    }
                }
            } catch (e: Exception) {
                _dtcFeedback.value = "Errore cancellazione DTC: ${e.message}"
                appendLog(LogDirection.ERROR, "Errore cancellazione DTC: ${e.message}")
            } finally {
                _isDtcLoading.value = false
            }
        }
    }

    fun sendManualAtCommand(cmd: String) {
        if (cmd.isBlank()) return
        viewModelScope.launch {
            if (_connectionState.value is ConnectionState.Connected) {
                try {
                    client.sendManualCommand(cmd)
                } catch (e: Exception) {
                    appendLog(LogDirection.ERROR, "Comando fallito: ${e.message}")
                }
            } else {
                appendLog(LogDirection.TX, cmd.uppercase())
                appendLog(LogDirection.INFO, "(Connetti ELM327 alla GT86 per risposta reale)")
            }
        }
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        saveSettings(next)
    }

    private fun stopCurrentSession() {
        activeJob?.cancel()
        activeJob = null
        client.disconnect()
    }

    private fun appendLog(direction: LogDirection, message: String) {
        val entry = LogEntry(
            timestamp = timeFormatter.format(Date()),
            direction = direction,
            message = message
        )
        _logs.update { current -> (current + entry).takeLast(120) }
    }

    private fun loadSettings(): AppSettings {
        val profileName = prefs.getString("isotp_profile", IsoTpOilProfile.GT86_FA20_2101.name)
        val profile = IsoTpOilProfile.entries.firstOrNull { it.name == profileName }
            ?: IsoTpOilProfile.GT86_FA20_2101

        val formulaName = prefs.getString("custom_oil_formula", IsoTpFormula.A_MINUS_40.name)
        val formula = IsoTpFormula.entries.firstOrNull { it.name == formulaName }
            ?: IsoTpFormula.A_MINUS_40

        val themeName = prefs.getString("cockpit_theme", Gt86CockpitTheme.GT86_OEM_CLUSTER.name)
        val theme = Gt86CockpitTheme.entries.firstOrNull { it.name == themeName }
            ?: Gt86CockpitTheme.GT86_OEM_CLUSTER

        val savedPrimary = parseMetricList(
            prefs.getString("primary_gauges", null),
            expectedSize = 3,
            fallback = AppSettings.DEFAULT_PRIMARY_GAUGES
        )
        val savedSecondary = parseMetricList(
            prefs.getString("secondary_widgets", null),
            expectedSize = 4,
            fallback = AppSettings.DEFAULT_SECONDARY_WIDGETS
        )

        return AppSettings(
            redlineRpm = prefs.getInt("redline_rpm", 7400),
            maxRpmScale = prefs.getInt("max_rpm_scale", 9000),
            coolantWarnC = prefs.getFloat("coolant_warn", 104f),
            oilWarnC = prefs.getFloat("oil_warn", 125f),
            lowBatteryV = prefs.getFloat("low_batt_v", 11.8f),
            isoTpProfile = profile,
            customTxHeader = prefs.getString("custom_tx", "7E0") ?: "7E0",
            customRxFilter = prefs.getString("custom_rx", "7E8") ?: "7E8",
            customOilCommand = prefs.getString("custom_cmd", "2101") ?: "2101",
            customOilByteOffset = prefs.getInt("custom_offset", 28),
            customOilFormula = formula,
            autoReconnect = prefs.getBoolean("auto_reconnect", true),
            cockpitTheme = theme,
            primaryGauges = savedPrimary,
            secondaryWidgets = savedSecondary
        )
    }

    private fun saveSettings(s: AppSettings) {
        prefs.edit()
            .putInt("redline_rpm", s.redlineRpm)
            .putInt("max_rpm_scale", s.maxRpmScale)
            .putFloat("coolant_warn", s.coolantWarnC)
            .putFloat("oil_warn", s.oilWarnC)
            .putFloat("low_batt_v", s.lowBatteryV)
            .putString("isotp_profile", s.isoTpProfile.name)
            .putString("custom_tx", s.customTxHeader)
            .putString("custom_rx", s.customRxFilter)
            .putString("custom_cmd", s.customOilCommand)
            .putInt("custom_offset", s.customOilByteOffset)
            .putString("custom_oil_formula", s.customOilFormula.name)
            .putBoolean("auto_reconnect", s.autoReconnect)
            .putString("cockpit_theme", s.cockpitTheme.name)
            .putString("primary_gauges", s.primaryGauges.joinToString(",") { it.name })
            .putString("secondary_widgets", s.secondaryWidgets.joinToString(",") { it.name })
            .apply()
    }

    private fun parseMetricList(
        raw: String?,
        expectedSize: Int,
        fallback: List<TelemetryMetric>
    ): List<TelemetryMetric> {
        if (raw.isNullOrBlank()) return fallback
        val parsed = raw.split(",").mapNotNull { token ->
            TelemetryMetric.entries.firstOrNull { it.name == token.trim() }
        }
        return if (parsed.size == expectedSize) parsed else fallback
    }

    override fun onCleared() {
        super.onCleared()
        stopCurrentSession()
    }
}
