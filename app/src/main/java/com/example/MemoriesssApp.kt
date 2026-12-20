package com.example

import android.app.Application
import com.example.data.db.MemoriesssDatabase
import com.example.data.media.MediaStorageManager
import com.example.data.prefs.PreferencesManager
import com.example.data.printer.DigitalOnlyPrinterBridge
import com.example.data.printer.InstantPrinterService
import com.example.data.repository.MemoriesssRepository

class MemoriesssApp : Application() {
    lateinit var repository: MemoriesssRepository
        private set

    lateinit var printerService: InstantPrinterService
        private set

    override fun onCreate() {
        super.onCreate()
        val database = MemoriesssDatabase.getInstance(this)
        val mediaStorage = MediaStorageManager(this)
        val prefs = PreferencesManager(this)
        repository = MemoriesssRepository(database.dao(), mediaStorage, prefs)
        printerService = DigitalOnlyPrinterBridge()
    }
}
