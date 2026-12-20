package com.example.data.printer

/**
 * Extensible hardware bridge interface for future optional Bluetooth instant photo printers
 * (e.g., Instax Link, Polaroid Hi-Print, Zink BT printers).
 *
 * Memoriesss is currently a pure digital instant-camera experience and does NOT simulate
 * physical printing.
 */
sealed interface PrinterConnectionState {
    data object Unavailable : PrinterConnectionState
    data object Disconnected : PrinterConnectionState
    data class Ready(val deviceName: String) : PrinterConnectionState
}

interface InstantPrinterService {
    val state: PrinterConnectionState
    val statusMessage: String
}

class DigitalOnlyPrinterBridge : InstantPrinterService {
    override val state: PrinterConnectionState = PrinterConnectionState.Unavailable
    override val statusMessage: String =
        "Digital instant film mode active. Ready for future Bluetooth printer plugin support."
}
