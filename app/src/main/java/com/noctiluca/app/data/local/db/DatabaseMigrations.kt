package com.noctiluca.app.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE expeditions ADD COLUMN bortle_estimate INTEGER NOT NULL DEFAULT 4"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_expeditions_owner_user_id ON expeditions(owner_user_id)"
            )
        }
    }
}
