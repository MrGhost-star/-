package com.example

import android.app.Application
import com.example.data.db.SukkariDatabase
import com.example.data.prefs.PreferencesManager
import com.example.data.repository.SukkariRepository
import com.example.domain.sensor.BleScannerHelper
import com.example.domain.sensor.JugglucoLocalBridge
import com.example.domain.sensor.Libre3OfficialConnector
import com.example.util.NotificationHelper
import com.example.util.ReminderScheduler

class SukkariApplication : Application() {
    lateinit var database: SukkariDatabase
        private set
    lateinit var repository: SukkariRepository
        private set
    lateinit var preferences: PreferencesManager
        private set
    lateinit var sensorConnector: Libre3OfficialConnector
        private set
    lateinit var bleScanner: BleScannerHelper
        private set
    lateinit var directBridge: JugglucoLocalBridge
        private set
    lateinit var reminderScheduler: ReminderScheduler
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        database = SukkariDatabase.getInstance(this)
        repository = SukkariRepository(database.dao())
        preferences = PreferencesManager(this)
        sensorConnector = Libre3OfficialConnector()
        bleScanner = BleScannerHelper(this)
        directBridge = JugglucoLocalBridge(this, repository, preferences)
        reminderScheduler = ReminderScheduler(this)
    }
}
