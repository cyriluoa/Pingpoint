package com.cyril.pingpoint.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object RoomMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Add new table only; existing places table remains untouched.
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS history_events (
                    id TEXT NOT NULL,
                    type TEXT NOT NULL,
                    placeId TEXT,
                    taskId TEXT,
                    message TEXT NOT NULL,
                    createdAt INTEGER NOT NULL,
                    PRIMARY KEY(id)
                )
                """.trimIndent()
            )

            // Optional but recommended indexes (match your @Entity indices)
            db.execSQL("CREATE INDEX IF NOT EXISTS index_history_events_placeId ON history_events(placeId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_history_events_createdAt ON history_events(createdAt)")
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {

            // 1) New groups table (quoted because table name is `groups`)
            db.execSQL(
                """
            CREATE TABLE IF NOT EXISTS `groups` (
                id TEXT NOT NULL,
                name TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                PRIMARY KEY(id)
            )
            """.trimIndent()
            )

            // 2) New join table
            db.execSQL(
                """
            CREATE TABLE IF NOT EXISTS place_group_cross_ref (
                placeId TEXT NOT NULL,
                groupId TEXT NOT NULL,
                PRIMARY KEY(placeId, groupId),
                FOREIGN KEY(placeId) REFERENCES places(id) ON DELETE CASCADE,
                FOREIGN KEY(groupId) REFERENCES `groups`(id) ON DELETE CASCADE
            )
            """.trimIndent()
            )

            db.execSQL("CREATE INDEX IF NOT EXISTS index_place_group_cross_ref_placeId ON place_group_cross_ref(placeId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_place_group_cross_ref_groupId ON place_group_cross_ref(groupId)")

            // 3) Recreate places table WITHOUT groupId
            db.execSQL(
                """
            CREATE TABLE places_new (
                id TEXT NOT NULL,
                name TEXT NOT NULL,
                lat REAL NOT NULL,
                lng REAL NOT NULL,
                radiusMeters INTEGER NOT NULL,
                createdAt INTEGER NOT NULL,
                keepHistory INTEGER NOT NULL,
                PRIMARY KEY(id)
            )
            """.trimIndent()
            )

            // 4) Copy old place rows into new table (dropping groupId)
            db.execSQL(
                """
            INSERT INTO places_new (id, name, lat, lng, radiusMeters, createdAt, keepHistory)
            SELECT id, name, lat, lng, radiusMeters, createdAt, keepHistory
            FROM places
            """.trimIndent()
            )

            // 5) Replace old places table
            db.execSQL("DROP TABLE places")
            db.execSQL("ALTER TABLE places_new RENAME TO places")
        }
    }


    // data/local/db/RoomMigrations.kt (add MIGRATION_3_4)
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
            CREATE TABLE IF NOT EXISTS visits (
                id TEXT NOT NULL,
                placeId TEXT NOT NULL,
                enterAt INTEGER NOT NULL,
                exitAt INTEGER,
                status TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL,
                needsSync INTEGER NOT NULL,
                PRIMARY KEY(id)
            )
            """.trimIndent()
            )

            db.execSQL("CREATE INDEX IF NOT EXISTS index_visits_placeId ON visits(placeId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_visits_status ON visits(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_visits_needsSync ON visits(needsSync)")
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {

            // 1) tasks table
            db.execSQL(
                """
            CREATE TABLE IF NOT EXISTS tasks (
                id TEXT NOT NULL,
                title TEXT NOT NULL,
                description TEXT,
                createdAt INTEGER NOT NULL,
                completedAt INTEGER,
                status TEXT NOT NULL,
                PRIMARY KEY(id)
            )
            """.trimIndent()
            )

            db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_status ON tasks(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_createdAt ON tasks(createdAt)")

            // 2) join table: task <-> place
            db.execSQL(
                """
            CREATE TABLE IF NOT EXISTS task_place_cross_ref (
                taskId TEXT NOT NULL,
                placeId TEXT NOT NULL,
                PRIMARY KEY(taskId, placeId),
                FOREIGN KEY(taskId) REFERENCES tasks(id) ON DELETE CASCADE,
                FOREIGN KEY(placeId) REFERENCES places(id) ON DELETE CASCADE
            )
            """.trimIndent()
            )

            db.execSQL("CREATE INDEX IF NOT EXISTS index_task_place_cross_ref_taskId ON task_place_cross_ref(taskId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_task_place_cross_ref_placeId ON task_place_cross_ref(placeId)")
        }
    }
}