package com.boosmap.controlviajes.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.boosmap.controlviajes.data.dao.BoosterDao
import com.boosmap.controlviajes.data.entity.ExtraEntity
import com.boosmap.controlviajes.data.entity.PeajeEntity
import com.boosmap.controlviajes.data.entity.RutaEntity
import com.boosmap.controlviajes.data.entity.TasaImpuestoEntity
import com.boosmap.controlviajes.data.entity.ViajeEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        RutaEntity::class,
        ViajeEntity::class,
        ExtraEntity::class,
        PeajeEntity::class,
        TasaImpuestoEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun boosterDao(): BoosterDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                val instance = Room.databaseBuilder(
                    appContext,
                    AppDatabase::class.java,
                    "booster_viajes.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            scope.launch {
                                val tasas = AssetDataLoader(appContext).loadDefaultTasas()
                                INSTANCE?.boosterDao()?.insertTasasIgnore(tasas)
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                // Garantizar que existan tasas si la BD fue creada vacía
                scope.launch {
                    if (instance.boosterDao().getAllTasasSync().isEmpty()) {
                        val tasas = AssetDataLoader(appContext).loadDefaultTasas()
                        instance.boosterDao().insertTasasIgnore(tasas)
                    }
                }
                instance
            }
        }
    }
}
