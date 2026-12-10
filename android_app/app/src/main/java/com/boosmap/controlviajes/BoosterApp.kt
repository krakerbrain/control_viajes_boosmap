package com.boosmap.controlviajes

import android.app.Application
import com.boosmap.controlviajes.data.AppDatabase
import com.boosmap.controlviajes.data.AssetDataLoader
import com.boosmap.controlviajes.data.BoosterRepository

class BoosterApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: BoosterRepository by lazy {
        BoosterRepository(
            dao = database.boosterDao(),
            assetLoader = AssetDataLoader(this)
        )
    }
}
