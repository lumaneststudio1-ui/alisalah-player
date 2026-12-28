package com.alisalah.player

import android.app.Application
import com.alisalah.player.data.db.PlaybackDatabase
import com.alisalah.player.data.settings.SettingsRepository

class PlayerApplication : Application() {
    lateinit var database: PlaybackDatabase
        private set

    lateinit var settings: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = PlaybackDatabase.getInstance(this)
        settings = SettingsRepository(this)
    }
}
