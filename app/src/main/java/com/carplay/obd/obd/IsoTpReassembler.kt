package com.carplay.obd.obd

/**
 * Decodes standard OBD-II Mode 01/03/07 responses and reassembles ISO-TP (ISO 15765-2)
 * single-frame and multi-frame UDS / Mode 21 responses (specifically calibrated for
 * Toyota GT86 / Subaru BRZ FA20 2013 Mode 21 01 oil temperature).
 */
object IsoTpReassembler {

    /**
     * Parses a standard OBD-II Mode 01 response (e.g. "410C1AF8" or "7E8 04 41 0C 1A F8")
     * and returns the data bytes A, B, C, D after the "41 <PID>" header.
     */
    fun parseMode01Response(raw: String, pidHex: String): List<Int>? {
        val cleanedLines = sanitizeLines(raw)
        if (cleanedLines.isEmpty()) return null

        val targetPrefix = "41${pidHex.uppercase().padStart(2, '0')}"

        for (line in cleanedLines) {
            val hex = stripCanHeaderIfPresent(line)
            val idx = hex.indexOf(targetPrefix)
            if (idx >= 0) {
                val dataHex = hex.substring(idx + targetPrefix.length)
                return hexToBytes(dataHex)
            }
        }
        return null
    }

    /**
     * Parses Mode 01 PID 01 (Monitor status since DTCs cleared) to determine MIL lamp status
     * and confirmed DTC count stored in ECU.
     */
    fun parseMode0101Status(raw: String): EcuStatusSummary? {
        val bytes = parseMode01Response(raw, "01") ?: return null
        if (bytes.isEmpty()) return null
        val a = bytes[0]
        val milOn = (a and 0x80) != 0
        val count = a and 0x7F
        return EcuStatusSummary(milOn = milOn, dtcCount = count)
    }

    /**
     * Reassembles an ISO-TP (ISO 15765-2) response for an extended UDS/KWP request
     * (e.g. Toyota GT86 Mode 21 01 -> 61 01 ..., or UDS Mode 22 F4 5C -> 62 F4 5C ...).
     */
    fun parseIsoTpExtendedResponse(raw: String, requestCommandHex: String): List<Int>? {
        val cmd = requestCommandHex.replace("\\s+".toRegex(), "").uppercase()
        if (cmd.length < 4) return null

        val modeByte = cmd.substring(0, 2).toIntOrNull(16) ?: return null
        val positiveServiceHex = "%02X".format((modeByte + 0x40) and 0xFF)
        val pidPartHex = cmd.substring(2)
        val expectedHeaderHex = positiveServiceHex + pidPartHex

        val lines = sanitizeLines(raw)
        if (lines.isEmpty()) return null

        if (lines.any { stripCanHeaderIfPresent(it).startsWith("7F${cmd.substring(0, 2)}") }) {
            return null
        }

        val payloadHex = reassembleIsoTpPayloadHex(lines)
        if (payloadHex.isEmpty()) return null

        val headerIndex = payloadHex.indexOf(expectedHeaderHex)
        if (headerIndex < 0) return null

        val dataHex = payloadHex.substring(headerIndex + expectedHeaderHex.length)
        return hexToBytes(dataHex)
    }

    fun reassembleIsoTpPayloadHex(lines: List<String>): String {
        if (lines.isEmpty()) return ""

        // Case 1: ELM327 ATCAF1 multi-frame indexed lines ("0:...", "1:...", "2:...")
        val indexedFrames = lines.mapNotNull { line ->
            val colonIdx = line.indexOf(':')
            if (colonIdx in 1..4) {
                val frameNum = line.substring(0, colonIdx).takeLast(1).toIntOrNull(16)
                val body = line.substring(colonIdx + 1).filter { it.isHexDigit() }
                if (frameNum != null && body.isNotEmpty()) frameNum to body else null
            } else {
                null
            }
        }
        if (indexedFrames.isNotEmpty()) {
            val expectedByteCount = lines.firstOrNull { !it.contains(':') }
                ?.filter { it.isHexDigit() }
                ?.takeIf { it.length == 3 }
                ?.toIntOrNull(16)

            // Keep order of reception (handles >15 frames wraparound 0..F..0 cleanly)
            val combined = indexedFrames.joinToString("") { it.second }
            return if (expectedByteCount != null && expectedByteCount > 0) {
                combined.take(expectedByteCount * 2)
            } else {
                combined
            }
        }

        // Case 2: Raw ISO-TP PCI frames (0x0N single frame, 0x1NNN first frame + 0x2N consecutive)
        val strippedLines = lines.map { stripCanHeaderIfPresent(it) }.filter { it.length >= 4 }
        if (strippedLines.isEmpty()) return ""

        val firstLine = strippedLines.first()
        if (strippedLines.size > 1 && firstLine.startsWith("1") && firstLine.length >= 8) {
            val totalLengthBytes = firstLine.substring(1, 4).toIntOrNull(16) ?: 0
            val sb = StringBuilder()
            sb.append(firstLine.substring(4))

            for (frame in strippedLines.drop(1)) {
                if (frame.startsWith("2") && frame.length >= 4) {
                    sb.append(frame.substring(2))
                }
            }
            val assembled = sb.toString()
            return if (totalLengthBytes in 1..4095) {
                assembled.take(totalLengthBytes * 2)
            } else {
                assembled
            }
        }

        if (firstLine.startsWith("0") && firstLine.length >= 6) {
            val sfLen = firstLine.substring(1, 2).toIntOrNull(16) ?: 0
            if (sfLen in 1..7 && firstLine.length >= 2 + sfLen * 2) {
                return firstLine.substring(2, 2 + sfLen * 2)
            }
        }

        return strippedLines.joinToString("")
    }

    fun parseAtRvVoltage(raw: String): Float? {
        val match = Regex("(\\d{1,2}\\.\\d{1,2})").find(raw) ?: return null
        val value = match.groupValues[1].toFloatOrNull() ?: return null
        return if (value in 6.0f..19.0f) value else null
    }

    /**
     * Parses Mode 03 (Confirmed -> prefix "43") or Mode 07 (Pending -> prefix "47") DTC responses.
     */
    fun parseDtcs(
        raw: String,
        responseHeaderHex: String = "43",
        severity: DtcSeverity = DtcSeverity.CONFIRMED
    ): List<DtcCode> {
        val lines = sanitizeLines(raw)
        if (lines.isEmpty()) return emptyList()

        val payload = reassembleIsoTpPayloadHex(lines)
        val idx = payload.indexOf(responseHeaderHex.uppercase())
        if (idx < 0) return emptyList()

        var dataHex = payload.substring(idx + 2)
        // CAN (ISO 15765-4) Mode 03/07 includes a 1-byte DTC count right after 0x43 / 0x47
        if (dataHex.length >= 2 && (dataHex.length / 2) % 2 == 1) {
            dataHex = dataHex.substring(2)
        }

        val codes = linkedSetOf<String>()
        var i = 0
        while (i + 4 <= dataHex.length) {
            val chunk = dataHex.substring(i, i + 4)
            i += 4
            if (chunk == "0000") continue
            val firstNibble = chunk.substring(0, 1).toIntOrNull(16) ?: continue
            val prefix = when (firstNibble shr 2) {
                0 -> 'P'
                1 -> 'C'
                2 -> 'B'
                else -> 'U'
            }
            val secondDigit = firstNibble and 0x03
            codes.add("$prefix$secondDigit${chunk.substring(1)}")
        }

        return codes.map { code -> DtcCode(code, describeDtc(code), severity) }
    }

    fun parseMode03Dtcs(raw: String): List<DtcCode> =
        parseDtcs(raw, responseHeaderHex = "43", severity = DtcSeverity.CONFIRMED)

    fun parseMode07PendingDtcs(raw: String): List<DtcCode> =
        parseDtcs(raw, responseHeaderHex = "47", severity = DtcSeverity.PENDING)

    private fun sanitizeLines(raw: String): List<String> {
        return raw.replace("\r", "\n")
            .split('\n')
            .map { it.replace(">", "").trim().uppercase() }
            .filter { line ->
                line.isNotEmpty() &&
                    !line.startsWith("SEARCHING") &&
                    !line.startsWith("BUS INIT") &&
                    !line.startsWith("NO DATA") &&
                    !line.startsWith("UNABLE") &&
                    !line.startsWith("STOPPED") &&
                    !line.startsWith("CAN ERROR") &&
                    !line.startsWith("ERROR") &&
                    line != "OK" &&
                    line != "?"
            }
            .map { line ->
                if (line.contains(':')) {
                    line.replace(" ", "")
                } else {
                    line.filter { it.isHexDigit() }
                }
            }
            .filter { it.isNotEmpty() }
    }

    private fun stripCanHeaderIfPresent(hex: String): String {
        if (hex.length >= 7 && hex.startsWith("7E") && hex[2] in '8'..'F') {
            return hex.substring(3)
        }
        if (hex.length >= 12 && hex.startsWith("18DAF1")) {
            return hex.substring(8)
        }
        return hex
    }

    private fun hexToBytes(hex: String): List<Int> {
        val clean = hex.filter { it.isHexDigit() }
        val result = ArrayList<Int>(clean.length / 2)
        var i = 0
        while (i + 2 <= clean.length) {
            clean.substring(i, i + 2).toIntOrNull(16)?.let { result.add(it) }
            i += 2
        }
        return result
    }

    private fun Char.isHexDigit(): Boolean =
        this in '0'..'9' || this in 'A'..'F' || this in 'a'..'f'

    /**
     * Curated DTC database with dedicated 2013 Toyota GT86 / FA20 Boxer fault codes.
     */
    private fun describeDtc(code: String): String = when (code) {
        // Specific FA20 / 2013 GT86 known codes
        "P0011" -> "FA20 VVT-i Bancata 1 Aspirazione: fasatura troppo anticipata"
        "P0014" -> "FA20 VVT-i Bancata 1 Scarico: fasatura troppo anticipata"
        "P0016" -> "Correlazione albero motore / camme B1 Sensore A (OCV / fasatura FA20)"
        "P0017" -> "Correlazione albero motore / camme B1 Sensore B (scarico FA20)"
        "P0018" -> "Correlazione albero motore / camme B2 Sensore A (OCV / fasatura FA20)"
        "P0019" -> "Correlazione albero motore / camme B2 Sensore B (scarico FA20)"
        "P0021" -> "FA20 VVT-i Bancata 2 Aspirazione: fasatura troppo anticipata"
        "P0024" -> "FA20 VVT-i Bancata 2 Scarico: fasatura troppo anticipata"
        "P0100", "P0101", "P0102" -> "Sensore flusso aria MAF (debimetro) fuori gamma"
        "P0105", "P0107", "P0108" -> "Sensore pressione collettore (MAP) difettoso"
        "P0110", "P0113" -> "Circuito sensore temperatura aria aspirata (IAT)"
        "P0115", "P0117", "P0118" -> "Sensore temperatura liquido refrigerante (ECT)"
        "P0128" -> "Termostato liquido refrigerante bloccato aperto"
        "P0130", "P0133" -> "Sonda Lambda A/F Bancata 1 Sensore 1 (risposta lenta)"
        "P0137", "P0138" -> "Sonda Lambda post-catalizzatore B1S2 segnale anomalo"
        "P0171" -> "Miscela troppo magra (controlla aspirazione / MAF / guarnizioni)"
        "P0172" -> "Miscela troppo ricca (Bancata 1)"
        "P0196" -> "Sensore temperatura olio motore FA20 fuori gamma"
        "P0300" -> "Mancate accensioni multiple / casuali (controlla bobine e candele)"
        "P0301" -> "Mancata accensione Cilindro 1 (lato destro anteriore)"
        "P0302" -> "Mancata accensione Cilindro 2 (lato sinistro anteriore)"
        "P0303" -> "Mancata accensione Cilindro 3 (lato destro posteriore)"
        "P0304" -> "Mancata accensione Cilindro 4 (lato sinistro posteriore)"
        "P0327", "P0328", "P0332" -> "Sensore battito in testa (Knock Sensor FA20)"
        "P0351" -> "Circuito primario/secondario Bobina Accensione Cilindro 1 (FA20)"
        "P0352" -> "Circuito primario/secondario Bobina Accensione Cilindro 2 (FA20)"
        "P0353" -> "Circuito primario/secondario Bobina Accensione Cilindro 3 (FA20)"
        "P0354" -> "Circuito primario/secondario Bobina Accensione Cilindro 4 (FA20)"
        "P0420" -> "Efficienza catalizzatore sotto soglia (tipico con collettori/cat sportivi)"
        "P0500" -> "Sensore velocità veicolo (VSS)"
        "P0562" -> "Tensione batteria / impianto elettrico troppo bassa"
        "P0563" -> "Tensione impianto elettrico troppo alta (alternatore)"
        "P119F" -> "Sistema iniezione diretta D-4S (pressione carburante alta)"
        "P1235" -> "Pompa benzina alta pressione D-4S FA20"
        "U0073", "U0100" -> "Errore comunicazione bus CAN con centralina motore ECM"
        "C1201" -> "Controllo stabilità VSC/TRC disattivato per errore centralina motore"
        else -> when (code.firstOrNull()) {
            'P' -> "Codice Powertrain (Motore FA20 / Trasmissione)"
            'C' -> "Codice Chassis (ABS / VSC / Sterzo EPS)"
            'B' -> "Codice Body (Carrozzeria / Abitacolo)"
            'U' -> "Codice Network (Bus CAN / Comunicazione)"
            else -> "Codice guasto OBD-II generico"
        }
    }
}
