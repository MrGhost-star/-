package com.example.domain.sensor

/**
 * Explicit lifecycle for the in-app Libre 3 engine.
 *
 * Device discovery is deliberately not a connected state. The engine may only publish
 * glucose after authentication and packet validation have completed.
 */
enum class Libre3EnginePhase {
    IDLE,
    SCANNING,
    DEVICE_FOUND,
    CONNECTING_GATT,
    AUTHENTICATING,
    AWAITING_FIRST_READING,
    STREAMING,
    STALE,
    DISCONNECTED,
    ERROR,
}

data class Libre3EngineStatus(
    val phase: Libre3EnginePhase = Libre3EnginePhase.IDLE,
    val deviceAddress: String? = null,
    val lastValidReadingAtMillis: Long? = null,
    val detail: String? = null,
) {
    val isActuallyStreaming: Boolean
        get() = phase == Libre3EnginePhase.STREAMING

    val mayPublishSensorReading: Boolean
        get() = phase == Libre3EnginePhase.STREAMING
}

/** Events emitted by the future GATT/authentication adapter. */
sealed interface Libre3EngineEvent {
    data object ScanStarted : Libre3EngineEvent
    data class DeviceDiscovered(val address: String) : Libre3EngineEvent
    data object GattConnected : Libre3EngineEvent
    data object AuthenticationStarted : Libre3EngineEvent
    data object AuthenticationSucceeded : Libre3EngineEvent
    data class ValidatedReadingReceived(val measuredAtMillis: Long) : Libre3EngineEvent
    data object ReadingTimedOut : Libre3EngineEvent
    data object LinkLost : Libre3EngineEvent
    data class Failed(val reason: String) : Libre3EngineEvent
    data object Reset : Libre3EngineEvent
}

/**
 * Pure state reducer, independently testable without Bluetooth hardware.
 * It does not implement Libre 3 cryptography or claim to establish a BLE connection.
 */
object Libre3EngineStateReducer {
    fun reduce(
        current: Libre3EngineStatus,
        event: Libre3EngineEvent,
    ): Libre3EngineStatus = when (event) {
        Libre3EngineEvent.Reset -> Libre3EngineStatus()
        Libre3EngineEvent.ScanStarted -> current.copy(
            phase = Libre3EnginePhase.SCANNING,
            deviceAddress = null,
            detail = null,
        )
        is Libre3EngineEvent.DeviceDiscovered -> if (current.phase == Libre3EnginePhase.SCANNING) {
            current.copy(
                phase = Libre3EnginePhase.DEVICE_FOUND,
                deviceAddress = event.address,
            )
        } else current
        Libre3EngineEvent.GattConnected -> if (current.phase == Libre3EnginePhase.DEVICE_FOUND) {
            current.copy(phase = Libre3EnginePhase.CONNECTING_GATT)
        } else current
        Libre3EngineEvent.AuthenticationStarted -> if (current.phase == Libre3EnginePhase.CONNECTING_GATT) {
            current.copy(phase = Libre3EnginePhase.AUTHENTICATING)
        } else current
        Libre3EngineEvent.AuthenticationSucceeded -> if (current.phase == Libre3EnginePhase.AUTHENTICATING) {
            current.copy(phase = Libre3EnginePhase.AWAITING_FIRST_READING)
        } else current
        is Libre3EngineEvent.ValidatedReadingReceived -> if (
            current.phase == Libre3EnginePhase.AWAITING_FIRST_READING ||
            current.phase == Libre3EnginePhase.STREAMING ||
            current.phase == Libre3EnginePhase.STALE
        ) {
            current.copy(
                phase = Libre3EnginePhase.STREAMING,
                lastValidReadingAtMillis = event.measuredAtMillis,
                detail = null,
            )
        } else current
        Libre3EngineEvent.ReadingTimedOut -> if (current.phase == Libre3EnginePhase.STREAMING) {
            current.copy(phase = Libre3EnginePhase.STALE, detail = "No recent validated sensor packet")
        } else current
        Libre3EngineEvent.LinkLost -> current.copy(
            phase = Libre3EnginePhase.DISCONNECTED,
            detail = "Bluetooth link lost",
        )
        is Libre3EngineEvent.Failed -> current.copy(
            phase = Libre3EnginePhase.ERROR,
            detail = event.reason,
        )
    }
}
