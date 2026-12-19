package com.example

import android.app.Application
import com.example.data.db.FrameCraftDatabase
import com.example.data.repository.PhotoRepository
import com.example.data.repository.SettingsRepository
import com.example.data.storage.PhotoStorageManager

class AppContainer(application: Application) {
    val database: FrameCraftDatabase = FrameCraftDatabase.getInstance(application)
    val storageManager: PhotoStorageManager = PhotoStorageManager(application)
    val photoRepository: PhotoRepository = PhotoRepository(
        photoDao = database.photoDao(),
        challengeDao = database.challengeDao(),
        customPresetDao = database.customPresetDao(),
        storage = storageManager
    )
    val settingsRepository: SettingsRepository = SettingsRepository(application)
}

class FrameCraftApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
