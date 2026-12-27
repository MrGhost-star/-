package com.example

import com.example.domain.sensor.Libre3EngineEvent
import com.example.domain.sensor.Libre3EnginePhase
import com.example.domain.sensor.Libre3EngineStateReducer
import com.example.domain.sensor.Libre3EngineStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Libre3EngineStateTest {
    @Test
    fun discoveryNeverMeansConnectedOrStreaming() {
        val scanning = Libre3EngineStateReducer.reduce(
            Libre3EngineStatus(),
            Libre3EngineEvent.ScanStarted,
        )
        val found = Libre3EngineStateReducer.reduce(
            scanning,
            Libre3EngineEvent.DeviceDiscovered("AA:BB:CC:DD:EE:FF"),
        )

        assertEquals(Libre3EnginePhase.DEVICE_FOUND, found.phase)
        assertFalse(found.isActuallyStreaming)
        assertFalse(found.mayPublishSensorReading)
        assertEquals(null, found.lastValidReadingAtMillis)
    }

    @Test
    fun onlyValidatedReadingAfterAuthenticationEnablesStreaming() {
        var status = Libre3EngineStatus()
        status = Libre3EngineStateReducer.reduce(status, Libre3EngineEvent.ScanStarted)
        status = Libre3EngineStateReducer.reduce(
            status,
            Libre3EngineEvent.DeviceDiscovered("AA:BB:CC:DD:EE:FF"),
        )
        status = Libre3EngineStateReducer.reduce(status, Libre3EngineEvent.GattConnected)
        status = Libre3EngineStateReducer.reduce(status, Libre3EngineEvent.AuthenticationStarted)
        status = Libre3EngineStateReducer.reduce(status, Libre3EngineEvent.AuthenticationSucceeded)

        assertEquals(Libre3EnginePhase.AWAITING_FIRST_READING, status.phase)
        assertFalse(status.mayPublishSensorReading)

        status = Libre3EngineStateReducer.reduce(
            status,
            Libre3EngineEvent.ValidatedReadingReceived(1234L),
        )
        assertEquals(Libre3EnginePhase.STREAMING, status.phase)
        assertTrue(status.isActuallyStreaming)
        assertEquals(1234L, status.lastValidReadingAtMillis)
    }

    @Test
    fun timeoutMarksDataStaleAndNextValidatedPacketRestoresStreaming() {
        var status = Libre3EngineStatus(phase = Libre3EnginePhase.STREAMING, lastValidReadingAtMillis = 100L)
        status = Libre3EngineStateReducer.reduce(status, Libre3EngineEvent.ReadingTimedOut)
        assertEquals(Libre3EnginePhase.STALE, status.phase)
        assertFalse(status.mayPublishSensorReading)

        status = Libre3EngineStateReducer.reduce(
            status,
            Libre3EngineEvent.ValidatedReadingReceived(200L),
        )
        assertEquals(Libre3EnginePhase.STREAMING, status.phase)
        assertEquals(200L, status.lastValidReadingAtMillis)
    }

    @Test
    fun outOfOrderEventsCannotSkipAuthentication() {
        val status = Libre3EngineStateReducer.reduce(
            Libre3EngineStatus(phase = Libre3EnginePhase.DEVICE_FOUND),
            Libre3EngineEvent.ValidatedReadingReceived(500L),
        )
        assertEquals(Libre3EnginePhase.DEVICE_FOUND, status.phase)
        assertFalse(status.mayPublishSensorReading)
    }
}
