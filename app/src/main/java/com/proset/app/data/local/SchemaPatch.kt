package com.proset.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Sobe o banco antigo até o esquema atual sem apagar treino, carga ou comida.
 * CREATE TABLE IF NOT EXISTS para quem veio de uma versão vazia;
 * ADD COLUMN só se a coluna ainda não existir.
 */
object SchemaPatch {

    val MIGRATION_1_4 = object : Migration(1, 4) {
        override fun migrate(db: SupportSQLiteDatabase) = toCurrent(db)
    }
    val MIGRATION_2_4 = object : Migration(2, 4) {
        override fun migrate(db: SupportSQLiteDatabase) = toCurrent(db)
    }
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) = toCurrent(db)
    }

    fun toCurrent(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `users` (
                `id` INTEGER NOT NULL, `age` INTEGER NOT NULL, `sex` TEXT NOT NULL,
                `weightKg` REAL NOT NULL, `heightCm` REAL NOT NULL, `experience` TEXT NOT NULL,
                `trainingDays` TEXT NOT NULL, `goal` TEXT NOT NULL, `splitType` TEXT NOT NULL,
                `avoided` TEXT NOT NULL, `adapted` TEXT NOT NULL, `goals` TEXT NOT NULL,
                `circumferences` TEXT NOT NULL, `autoRest` INTEGER NOT NULL, `mealCount` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `diet_plans` (
                `id` INTEGER NOT NULL, `userId` INTEGER NOT NULL, `bmi` REAL NOT NULL,
                `bmiClass` TEXT NOT NULL, `bmr` INTEGER NOT NULL, `tdee` INTEGER NOT NULL,
                `calories` INTEGER NOT NULL, `proteinG` INTEGER NOT NULL, `carbsG` INTEGER NOT NULL,
                `fatG` INTEGER NOT NULL, `weeklySets` INTEGER NOT NULL, `intensityNote` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `diet_meals` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `planId` INTEGER NOT NULL,
                `mealIndex` INTEGER NOT NULL, `title` TEXT NOT NULL, `calories` INTEGER NOT NULL,
                `proteinG` INTEGER NOT NULL, `carbsG` INTEGER NOT NULL, `fatG` INTEGER NOT NULL,
                `suggestions` TEXT NOT NULL,
                FOREIGN KEY(`planId`) REFERENCES `diet_plans`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_diet_meals_planId` ON `diet_meals` (`planId`)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `food_logs` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL,
                `food` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `timeLabel` TEXT NOT NULL,
                `proteinG` INTEGER NOT NULL, `carbsG` INTEGER NOT NULL, `fatG` INTEGER NOT NULL,
                `calories` INTEGER NOT NULL, `mealIndex` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `workout_days` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `epochDay` INTEGER NOT NULL,
                `letter` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL,
                `splitType` TEXT NOT NULL, `completed` INTEGER NOT NULL, `finishedAtMillis` INTEGER
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `workout_exercises` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workoutDayId` INTEGER NOT NULL,
                `exerciseId` TEXT NOT NULL, `name` TEXT NOT NULL, `muscleGroup` TEXT NOT NULL,
                `equipment` TEXT NOT NULL, `setsCount` INTEGER NOT NULL, `reps` TEXT NOT NULL,
                `restSeconds` INTEGER NOT NULL, `technique` TEXT, `pairedExerciseId` TEXT,
                `notes` TEXT NOT NULL, `gifUri` TEXT NOT NULL, `executionTips` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL, `completed` INTEGER NOT NULL,
                FOREIGN KEY(`workoutDayId`) REFERENCES `workout_days`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_exercises_workoutDayId` ON `workout_exercises` (`workoutDayId`)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `workout_sets` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `exerciseRowId` INTEGER NOT NULL,
                `setIndex` INTEGER NOT NULL, `targetReps` TEXT NOT NULL, `loadKg` REAL,
                `completed` INTEGER NOT NULL,
                FOREIGN KEY(`exerciseRowId`) REFERENCES `workout_exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sets_exerciseRowId` ON `workout_sets` (`exerciseRowId`)")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `load_history` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `exerciseId` TEXT NOT NULL,
                `epochDay` INTEGER NOT NULL, `loadKg` REAL NOT NULL, `reps` TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_load_history_exerciseId` ON `load_history` (`exerciseId`)")

        ensureColumn(db, "users", "adapted", "TEXT NOT NULL DEFAULT ''")
        ensureColumn(db, "users", "goals", "TEXT NOT NULL DEFAULT ''")
        ensureColumn(db, "users", "circumferences", "TEXT NOT NULL DEFAULT ''")
        ensureColumn(db, "workout_days", "finishedAtMillis", "INTEGER")
        ensureColumn(db, "workout_exercises", "pairedExerciseId", "TEXT")
        ensureColumn(db, "workout_exercises", "technique", "TEXT")
        ensureColumn(db, "load_history", "reps", "TEXT NOT NULL DEFAULT ''")
    }

    private fun ensureColumn(db: SupportSQLiteDatabase, table: String, column: String, spec: String) {
        val cursor = db.query("PRAGMA table_info(`$table`)")
        val names = mutableSetOf<String>()
        cursor.use {
            val idx = it.getColumnIndex("name")
            while (it.moveToNext()) {
                if (idx >= 0) names += it.getString(idx)
            }
        }
        if (column !in names) {
            db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $spec")
        }
    }
}
