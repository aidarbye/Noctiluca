package com.noctiluca.app.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.noctiluca.app.data.local.dao.DarkSkySiteDao
import com.noctiluca.app.data.local.dao.ExpeditionDao
import com.noctiluca.app.data.local.dao.SpaceWeatherDao
import com.noctiluca.app.data.local.entity.DarkSkySiteEntity
import com.noctiluca.app.data.local.entity.ExpeditionEntity
import com.noctiluca.app.data.local.entity.HourlyForecastEntity
import com.noctiluca.app.data.local.entity.KpReadingEntity
import com.noctiluca.app.data.local.entity.SkyReportEntity
import com.noctiluca.app.data.local.entity.SpaceAlertEntity
import com.noctiluca.app.data.local.entity.TargetObservationEntity

@Database(
    entities = [
        KpReadingEntity::class,
        SpaceAlertEntity::class,
        DarkSkySiteEntity::class,
        HourlyForecastEntity::class,
        SkyReportEntity::class,
        ExpeditionEntity::class,
        TargetObservationEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class NoctilucaDatabase : RoomDatabase() {
    abstract fun spaceWeatherDao(): SpaceWeatherDao
    abstract fun darkSkySiteDao(): DarkSkySiteDao
    abstract fun expeditionDao(): ExpeditionDao

    companion object {
        fun build(context: Context): NoctilucaDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                NoctilucaDatabase::class.java,
                "noctiluca.db"
            )
                .addMigrations(DatabaseMigrations.MIGRATION_1_2)
                .build()
        }
    }
}
