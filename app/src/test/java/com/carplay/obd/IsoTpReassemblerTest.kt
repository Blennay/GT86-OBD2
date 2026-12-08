package com.carplay.obd

import com.carplay.obd.obd.IsoTpFormula
import com.carplay.obd.obd.IsoTpReassembler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IsoTpReassemblerTest {

    @Test
    fun parseMode01RpmTimingAndAfr() {
        val rpmBytes = IsoTpReassembler.parseMode01Response("410C1AF8\r>", "0C")
        assertNotNull(rpmBytes)
        val rpm = ((rpmBytes!![0] * 256) + rpmBytes[1]) / 4f
        assertEquals(1726f, rpm, 0.1f)

        val timingBytes = IsoTpReassembler.parseMode01Response("410EA4\r>", "0E")
        assertNotNull(timingBytes)
        // 0xA4 = 164 => 164 / 2 - 64 = 18.0° BTDC
        assertEquals(18.0f, (timingBytes!![0] / 2f) - 64f, 0.1f)
    }

    @Test
    fun parseGt86Fa20IsoTpMode2101OilTemp() {
        // Real 2013 Toyota GT86 FA20 Mode 21 01 multi-frame CAF1 payload:
        // Header 61 01 followed by 32+ bytes where byte index 28 (0-based) is oil temp (value - 40).
        // Let's put 0x90 (144 => 104°C) at byte index 28.
        val payloadBytes = MutableList(32) { 0x11 }
        payloadBytes[28] = 0x90 // 144 - 40 = 104°C
        val hexBody = "6101" + payloadBytes.joinToString("") { "%02X".format(it) }

        val chunked = hexBody.chunked(14).mapIndexed { idx, chunk -> "$idx:$chunk" }.joinToString("\r")
        val rawResponse = "022\r$chunked\r>"

        val extracted = IsoTpReassembler.parseIsoTpExtendedResponse(rawResponse, "2101")
        assertNotNull(extracted)
        val oilTemp = IsoTpFormula.A_MINUS_40.evaluate(extracted!!, byteOffset = 28)
        assertNotNull(oilTemp)
        assertEquals(104.0f, oilTemp!!, 0.1f)

        // Negative UDS response returns null
        val neg = IsoTpReassembler.parseIsoTpExtendedResponse("7E8037F2131\r>", "2101")
        assertNull(neg)
    }

    @Test
    fun parseEcuStatusConfirmedAndPendingDtcs() {
        val status = IsoTpReassembler.parseMode0101Status("410182076504\r>")
        assertNotNull(status)
        assertTrue(status!!.milOn)
        assertEquals(2, status.dtcCount)

        val confirmed = IsoTpReassembler.parseMode03Dtcs("43 02 00 16 04 20\r>")
        assertEquals(2, confirmed.size)
        assertEquals("P0016", confirmed[0].code)
        assertEquals("P0420", confirmed[1].code)

        val pending = IsoTpReassembler.parseMode07PendingDtcs("47 01 03 51\r>")
        assertEquals(1, pending.size)
        assertEquals("P0351", pending[0].code)
    }
}
