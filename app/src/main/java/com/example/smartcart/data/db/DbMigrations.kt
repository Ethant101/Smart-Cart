package com.example.smartcart.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE runs ADD COLUMN runName TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Normalize blanks first.
        db.execSQL("UPDATE runs SET runName = 'Run ' || id WHERE TRIM(runName) = ''")
        // Make duplicate names unique without deleting history.
        // Any row that shares a name gets a stable unique suffix based on its row id.
        db.execSQL(
            """
            UPDATE runs
            SET runName = runName || ' #' || id
            WHERE id IN (
                SELECT r1.id
                FROM runs r1
                INNER JOIN runs r2
                    ON r1.runName = r2.runName
                    AND r1.id <> r2.id
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_runs_runName_unique ON runs(runName)")
    }
}
