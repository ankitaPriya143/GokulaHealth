package com.gokula.health.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Local SQLite database (Room). Everything is stored on the phone - no server needed. */
@Database(
    entities = [
        Cattle::class,
        MilkYield::class,
        Vaccination::class,
        HealthEvent::class,
        HeatCycle::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GokulaDatabase : RoomDatabase() {
    abstract fun cattleDao(): CattleDao
    abstract fun milkDao(): MilkDao
    abstract fun vaccinationDao(): VaccinationDao
    abstract fun healthDao(): HealthDao
    abstract fun heatDao(): HeatDao

    companion object {
        @Volatile
        private var INSTANCE: GokulaDatabase? = null

        fun get(context: Context): GokulaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GokulaDatabase::class.java,
                    "gokula_health.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
