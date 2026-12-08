package com.carplay.obd.obd

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlin.coroutines.coroutineContext

/**
 * Bluetooth Classic (RFCOMM / SPP) ELM327 client optimized for Android head units (ATOTO A5)
 * and the 2013 Toyota GT86 (ZN6 FA20) CAN bus + ISO-TP Mode 21 / UDS Mode 22 oil temperature.
 */
class Elm327BluetoothClient(
    private val context: Context,
    private val onLog: (LogDirection, String) -> Unit
) {
    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private val OBD_NAME_HINTS = listOf(
            "OBD", "ELM", "VGATE", "VLINK", "ICAR", "CARISTA", "KONNWEI", "VEEPEAK", "SCANNER", "ECU"
        )
    }

    private val commandMutex = Mutex()
    private var socket: BluetoothSocket? = null
    private var input: InputStream? = null
    private var output: OutputStream? = null
    private var activeProtocol: String = "ISO 15765-4 CAN"
    private var standardOilSupported: Boolean? = null
    private var cachedBaroKpa: Float = 101.3f

    private fun getAdapter(): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    fun isBluetoothAvailable(): Boolean = getAdapter() != null

    fun isBluetoothEnabled(): Boolean = getAdapter()?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDeviceItem> {
        val adapter = getAdapter() ?: return emptyList()
        return try {
            adapter.bondedDevices.orEmpty()
                .map { device ->
                    val name = device.name?.takeIf { it.isNotBlank() } ?: "Dispositivo Bluetooth"
                    val isLikely = OBD_NAME_HINTS.any { hint -> name.uppercase().contains(hint) }
                    BluetoothDeviceItem(
                        name = name,
                        address = device.address,
                        isLikelyObd = isLikely
                    )
                }
                .sortedWith(compareByDescending<BluetoothDeviceItem> { it.isLikelyObd }.thenBy { it.name })
        } catch (se: SecurityException) {
            onLog(LogDirection.ERROR, "Permessi Bluetooth mancanti: ${se.message}")
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun connectAndInitialize(
        address: String,
        onStep: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        disconnect()
        val adapter = getAdapter() ?: return@withContext Result.failure(
            IllegalStateException("Bluetooth non disponibile su questa autoradio")
        )
        if (!adapter.isEnabled) {
            return@withContext Result.failure(
                IllegalStateException("Attiva il Bluetooth nelle impostazioni ATOTO")
            )
        }

        val device: BluetoothDevice = try {
            adapter.getRemoteDevice(address)
        } catch (_: Exception) {
            return@withContext Result.failure(IllegalArgumentException("Indirizzo MAC non valido: $address"))
        }

        try {
            adapter.cancelDiscovery()
        } catch (_: SecurityException) {
        }

        onStep("Apertura canale RFCOMM SPP…")
        onLog(LogDirection.INFO, "Connessione a ${device.name ?: address} ($address)")

        val connectedSocket = openResilientSocket(device)
            ?: return@withContext Result.failure(
                IOException("Impossibile aprire socket RFCOMM verso ELM327. Verifica che sia acceso e associato.")
            )

        socket = connectedSocket
        input = connectedSocket.inputStream
        output = connectedSocket.outputStream
        standardOilSupported = null

        try {
            onStep("Reset ELM327 (ATZ)…")
            val idResp = sendRawCommand("ATZ", timeoutMs = 2500)
            onLog(LogDirection.INFO, "Adapter: ${idResp.replace("\r", " ").trim()}")
            delay(250)

            onStep("Configurazione CAN 500kbps GT86…")
            sendRawCommand("ATE0")
            sendRawCommand("ATL0")
            sendRawCommand("ATS0")
            sendRawCommand("ATH0")
            sendRawCommand("ATCAF1")
            sendRawCommand("ATAT2")
            sendRawCommand("ATSP0")

            onStep("Handshake centralina FA20…")
            sendRawCommand("0100", timeoutMs = 4500)
            val protoRaw = sendRawCommand("ATDP", timeoutMs = 1500)
            activeProtocol = protoRaw
                .replace("AUTO,", "", ignoreCase = true)
                .replace("\r", " ")
                .replace("\n", " ")
                .replace(">", "")
                .trim()
                .ifBlank { "ISO 15765-4 CAN" }

            val baroRaw = sendRawCommand("0133", timeoutMs = 1200)
            IsoTpReassembler.parseMode01Response(baroRaw, "33")?.firstOrNull()?.let { kpa ->
                if (kpa in 60..115) cachedBaroKpa = kpa.toFloat()
            }

            onLog(LogDirection.INFO, "Protocollo attivo: $activeProtocol (Baro: ${cachedBaroKpa.toInt()} kPa)")
            Result.success(activeProtocol)
        } catch (e: Exception) {
            onLog(LogDirection.ERROR, "Errore init ELM327: ${e.message}")
            disconnect()
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    private fun openResilientSocket(device: BluetoothDevice): BluetoothSocket? {
        try {
            val s = device.createRfcommSocketToServiceRecord(SPP_UUID)
            s.connect()
            return s
        } catch (e: Exception) {
            onLog(LogDirection.INFO, "Fallback RFCOMM insecure (${e.message})")
        }

        try {
            val s = device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
            s.connect()
            return s
        } catch (e: Exception) {
            onLog(LogDirection.INFO, "Fallback RFCOMM channel 1 (${e.message})")
        }

        return try {
            val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
            val s = method.invoke(device, 1) as BluetoothSocket
            s.connect()
            s
        } catch (e: Exception) {
            onLog(LogDirection.ERROR, "Tutti i tentativi RFCOMM falliti: ${e.message}")
            null
        }
    }

    /**
     * Polls ONLY the metrics currently visible on the user's customized dashboard (plus RPM/Speed
     * for shift light & gear estimation), maximizing polling Hz on the ELM327 adapter!
     */
    suspend fun pollTelemetryCycle(
        cycleIndex: Int,
        previous: TelemetryData,
        settings: AppSettings
    ): TelemetryData = withContext(Dispatchers.IO) {
        val activeMetrics = (settings.primaryGauges + settings.secondaryWidgets).toSet()

        var rpm = previous.rpm
        var speed = previous.speedKmh
        var coolant = previous.coolantTempC
        var oil = previous.oilTempC
        var oilSource = previous.oilTempSource
        var battery = previous.batteryVoltage
        var intake = previous.intakeTempC
        var timing = previous.timingAdvanceDeg
        var afr = previous.afr
        var stft = previous.stftPct
        var ltft = previous.ltftPct
        var load = previous.engineLoadPct
        var throttle = previous.throttlePct
        var mapKpa = previous.mapKpa

        // --- TIER 1: High-priority every cycle ---
        queryMode01("0C", "010C1")?.let { bytes ->
            if (bytes.size >= 2) rpm = ((bytes[0] * 256) + bytes[1]) / 4f
        }

        queryMode01("0D", "010D1")?.let { bytes ->
            if (bytes.isNotEmpty()) speed = bytes[0].toFloat()
        }

        // Fast dynamic metrics alternated every 2 cycles (TPS always polled for Eco Coach)
        if (cycleIndex % 2 == 0) {
            queryMode01("11", "01111")?.let { bytes ->
                if (bytes.isNotEmpty()) throttle = (bytes[0] * 100f) / 255f
            }
            if (TelemetryMetric.TIMING_ADVANCE in activeMetrics) {
                queryMode01("0E", "010E1")?.let { bytes ->
                    if (bytes.isNotEmpty()) timing = (bytes[0] / 2f) - 64f
                }
            }
        } else {
            if (TelemetryMetric.MAP_KPA in activeMetrics) {
                queryMode01("0B", "010B1")?.let { bytes ->
                    if (bytes.isNotEmpty()) mapKpa = bytes[0].toFloat()
                }
            }
            if (TelemetryMetric.AFR in activeMetrics) {
                queryMode01("44", "01441")?.let { bytes ->
                    if (bytes.size >= 2) {
                        val lambda = ((bytes[0] * 256) + bytes[1]) / 32768f
                        if (lambda in 0.5f..2.0f) afr = lambda * 14.7f
                    }
                }
            }
        }

        // --- TIER 2: Every 4 cycles ---
        if (cycleIndex % 4 == 0) {
            queryMode01("05", "01051")?.let { bytes ->
                if (bytes.isNotEmpty()) coolant = bytes[0] - 40f
            }
        }
        if (cycleIndex % 4 == 2) {
            queryMode01("04", "01041")?.let { bytes ->
                if (bytes.isNotEmpty()) load = (bytes[0] * 100f) / 255f
            }
        }

        // --- TIER 3: Every 8 cycles (Battery, Intake, ISO-TP Oil Temp) ---
        if (cycleIndex % 8 == 1) {
            val rvRaw = sendRawCommand("ATRV", timeoutMs = 800)
            val parsedV = IsoTpReassembler.parseAtRvVoltage(rvRaw)
            if (parsedV != null) {
                battery = parsedV
            } else {
                queryMode01("42", "01421")?.let { bytes ->
                    if (bytes.size >= 2) battery = ((bytes[0] * 256) + bytes[1]) / 1000f
                }
            }
        }

        if (cycleIndex % 8 == 3 && TelemetryMetric.INTAKE_TEMP in activeMetrics) {
            queryMode01("0F", "010F1")?.let { bytes ->
                if (bytes.isNotEmpty()) intake = bytes[0] - 40f
            }
        }

        // Fuel Trims (STFT 0106 & LTFT 0107) for FA20 Health Monitor
        if (cycleIndex % 8 == 6) {
            queryMode01("06", "01061")?.let { bytes ->
                if (bytes.isNotEmpty()) stft = ((bytes[0] - 128) * 100f) / 128f
            }
        }
        if (cycleIndex % 8 == 7) {
            queryMode01("07", "01071")?.let { bytes ->
                if (bytes.isNotEmpty()) ltft = ((bytes[0] - 128) * 100f) / 128f
            }
        }

        if ((cycleIndex % 8 == 5 || (cycleIndex == 0 && oil.isNaN())) && TelemetryMetric.OIL_TEMP in activeMetrics) {
            val oilReading = readOilTemperature(settings)
            if (oilReading != null) {
                oil = oilReading.first
                oilSource = oilReading.second
            }
        }

        previous.copy(
            rpm = rpm.coerceIn(0f, 9500f),
            speedKmh = speed.coerceIn(0f, 280f),
            coolantTempC = coolant,
            oilTempC = oil,
            oilTempSource = oilSource,
            batteryVoltage = battery,
            intakeTempC = intake,
            timingAdvanceDeg = timing,
            afr = afr,
            stftPct = stft,
            ltftPct = ltft,
            engineLoadPct = load.coerceIn(0f, 100f),
            throttlePct = throttle.coerceIn(0f, 100f),
            mapKpa = mapKpa,
            baroKpa = cachedBaroKpa,
            gearEstimate = estimateGt86Gear(rpm, speed),
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    /**
     * Reads Engine Oil Temperature using either standard 015C or ISO-TP extended multi-frame
     * Mode 21 01 (2013 Toyota GT86 FA20) / UDS Mode 22.
     */
    private suspend fun readOilTemperature(settings: AppSettings): Pair<Float, String>? {
        if (settings.isoTpProfile.tryStandard015CFirst && standardOilSupported != false) {
            val stdBytes = queryMode01("5C", "015C1")
            if (stdBytes != null && stdBytes.isNotEmpty()) {
                val temp = stdBytes[0] - 40f
                if (temp in -35f..180f) {
                    standardOilSupported = true
                    return temp to "OBD 015C"
                }
            } else {
                standardOilSupported = false
                onLog(LogDirection.INFO, "PID 015C non supportato: passaggio a ISO-TP ${settings.activeOilCommand}")
            }
        }

        val txHeader = settings.activeTxHeader.trim().uppercase().ifBlank { "7E0" }
        val rxFilter = settings.activeRxFilter.trim().uppercase().ifBlank { "7E8" }
        val cmdHex = settings.activeOilCommand.replace("\\s+".toRegex(), "").uppercase().ifBlank { "2101" }

        return try {
            sendRawCommand("ATSH$txHeader", timeoutMs = 600)
            if (rxFilter.isNotBlank()) {
                sendRawCommand("ATCRA$rxFilter", timeoutMs = 600)
            }
            sendRawCommand("ATCAF1", timeoutMs = 600)

            val rawIsoTp = sendRawCommand(cmdHex, timeoutMs = 1800)
            val dataBytes = IsoTpReassembler.parseIsoTpExtendedResponse(rawIsoTp, cmdHex)
            val value = dataBytes?.let {
                settings.activeOilFormula.evaluate(it, settings.activeOilByteOffset)
            }

            if (value != null && value in -35f..185f) {
                value to "ISO-TP $cmdHex"
            } else {
                null
            }
        } finally {
            try {
                sendRawCommand("ATCRA", timeoutMs = 500)
                sendRawCommand("ATSH7DF", timeoutMs = 500)
            } catch (_: Exception) {
            }
        }
    }

    suspend fun readEcuStatusAndDtcs(): Pair<EcuStatusSummary, List<DtcCode>> = withContext(Dispatchers.IO) {
        val statusRaw = sendRawCommand("0101", timeoutMs = 1500)
        val summary = IsoTpReassembler.parseMode0101Status(statusRaw) ?: EcuStatusSummary()

        val confirmedRaw = sendRawCommand("03", timeoutMs = 2500)
        val confirmed = IsoTpReassembler.parseMode03Dtcs(confirmedRaw)

        val pendingRaw = sendRawCommand("07", timeoutMs = 2500)
        val pending = IsoTpReassembler.parseMode07PendingDtcs(pendingRaw)
            .filter { p -> confirmed.none { it.code == p.code } }

        val combined = confirmed + pending
        val finalSummary = summary.copy(
            dtcCount = maxOf(summary.dtcCount, combined.size),
            milOn = summary.milOn || confirmed.isNotEmpty()
        )
        finalSummary to combined
    }

    suspend fun clearStoredDtcs(): Boolean = withContext(Dispatchers.IO) {
        val raw = sendRawCommand("04", timeoutMs = 2500)
        raw.uppercase().contains("44") || raw.uppercase().contains("OK")
    }

    suspend fun sendManualCommand(command: String): String = withContext(Dispatchers.IO) {
        sendRawCommand(command.trim().uppercase(), timeoutMs = 2500)
    }

    private suspend fun queryMode01(pidHex: String, command: String): List<Int>? {
        val raw = sendRawCommand(command, timeoutMs = 950)
        return IsoTpReassembler.parseMode01Response(raw, pidHex)
    }

    private suspend fun sendRawCommand(command: String, timeoutMs: Long = 1200): String {
        return commandMutex.withLock {
            val out = output ?: throw IOException("Socket OBD chiuso")
            val inp = input ?: throw IOException("Socket OBD chiuso")

            while (inp.available() > 0) {
                inp.read()
            }

            onLog(LogDirection.TX, command)
            out.write("$command\r".toByteArray(Charsets.US_ASCII))
            out.flush()

            val sb = StringBuilder()
            val deadline = System.currentTimeMillis() + timeoutMs
            val buf = ByteArray(256)

            while (coroutineContext.isActive && System.currentTimeMillis() < deadline) {
                if (inp.available() > 0) {
                    val readCount = inp.read(buf)
                    if (readCount == -1) throw IOException("Connessione ELM327 interrotta")
                    val chunk = String(buf, 0, readCount, Charsets.US_ASCII)
                    sb.append(chunk)
                    if (chunk.contains('>')) {
                        break
                    }
                } else {
                    delay(8)
                }
            }

            val result = sb.toString()
            val compactLog = result.replace("\r", " ").replace("\n", " ").trim()
            if (compactLog.isNotEmpty()) {
                onLog(LogDirection.RX, compactLog)
            }
            result
        }
    }

    fun disconnect() {
        try {
            input?.close()
        } catch (_: Exception) {
        }
        try {
            output?.close()
        } catch (_: Exception) {
        }
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        input = null
        output = null
        socket = null
    }

    /**
     * Calibrated specifically to the 2013 Toyota GT86 6-speed manual TL70 (4.10 final drive, 215/45R17):
     * 1st ~125 rpm/kmh, 2nd ~75, 3rd ~53, 4th ~41.5, 5th ~34.5, 6th ~26.5.
     */
    private fun estimateGt86Gear(rpm: Float, speedKmh: Float): String {
        if (speedKmh < 3f || rpm < 950f) return "N"
        val ratio = rpm / speedKmh
        return when {
            ratio > 98f -> "1"
            ratio > 63f -> "2"
            ratio > 47f -> "3"
            ratio > 37.5f -> "4"
            ratio > 30f -> "5"
            else -> "6"
        }
    }
}
