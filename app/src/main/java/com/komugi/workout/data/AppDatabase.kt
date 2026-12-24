package com.komugi.workout.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SessionEntity::class,
        EntryEntity::class,
        SetEntity::class,
        BodyMetricEntity::class,
        ExerciseEntity::class,
        MenuEntity::class,
        MenuExerciseEntity::class,
        AppMetaEntity::class
    ],
    version = 14,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sets ADD COLUMN isBodyweight INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS custom_exercises (" +
                        "name TEXT NOT NULL PRIMARY KEY, " +
                        "addedAt INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE entries ADD COLUMN targetParts TEXT")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `exercises` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`parts` TEXT, " +
                        "`videoUrl` TEXT, " +
                        "`guideId` TEXT, " +
                        "`isCustom` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_exercises_name` " +
                        "ON `exercises` (`name`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `menus` (" +
                        "`id` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`subtitle` TEXT, " +
                        "`note` TEXT, " +
                        "`orderIndex` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `menu_exercises` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`menuId` TEXT NOT NULL, " +
                        "`exerciseId` INTEGER NOT NULL, " +
                        "`orderIndex` INTEGER NOT NULL, " +
                        "`equipment` TEXT, " +
                        "`targetSets` TEXT, " +
                        "`targetReps` TEXT, " +
                        "`restSec` TEXT, " +
                        "FOREIGN KEY(`menuId`) REFERENCES `menus`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_menu_exercises_menuId` " +
                        "ON `menu_exercises` (`menuId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_menu_exercises_exerciseId` " +
                        "ON `menu_exercises` (`exerciseId`)"
                )
                db.execSQL("ALTER TABLE `entries` ADD COLUMN `exerciseId` INTEGER")
                db.execSQL(
                    "INSERT OR IGNORE INTO `exercises` (`name`, `isCustom`, `createdAt`) " +
                        "SELECT `name`, 1, `addedAt` FROM `custom_exercises`"
                )
                db.execSQL("DROP TABLE IF EXISTS `custom_exercises`")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `app_meta` (" +
                        "`key` TEXT NOT NULL, " +
                        "`value` TEXT NOT NULL, " +
                        "PRIMARY KEY(`key`))"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `entries` ADD COLUMN `supersetKey` TEXT")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `equipment` TEXT")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `menus` ADD COLUMN `isCustom` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `menu_exercises` ADD COLUMN `supersetKey` TEXT"
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `location` TEXT")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `movementType` TEXT")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `difficulty` TEXT")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `instructions` TEXT")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `warning` TEXT")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `sessions` ADD COLUMN `startedAt` INTEGER")
                db.execSQL("ALTER TABLE `sessions` ADD COLUMN `finishedAt` INTEGER")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `body_metrics` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`dateEpochDay` INTEGER NOT NULL, " +
                        "`weightKg` REAL, " +
                        "`bodyFatPercent` REAL, " +
                        "`note` TEXT, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_body_metrics_dateEpochDay` " +
                        "ON `body_metrics` (`dateEpochDay`)"
                )
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `menus` ADD COLUMN `isTemplate` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL("ALTER TABLE `menu_exercises` ADD COLUMN `slotKey` TEXT")
                db.execSQL("ALTER TABLE `menu_exercises` ADD COLUMN `role` TEXT")
                db.execSQL("ALTER TABLE `menu_exercises` ADD COLUMN `laterality` TEXT")
                db.execSQL("ALTER TABLE `menu_exercises` ADD COLUMN `pattern` TEXT")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `menus` ADD COLUMN `isReference` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `sets` ADD COLUMN `loadCount` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `sets` ADD COLUMN `rightCount` INTEGER")
                db.execSQL("ALTER TABLE `sets` ADD COLUMN `steps` INTEGER")
                db.execSQL("ALTER TABLE `sets` ADD COLUMN `meters` REAL")
                db.execSQL("ALTER TABLE `sets` ADD COLUMN `resistance` TEXT")
                db.execSQL("ALTER TABLE `sets` ADD COLUMN `holdSec` INTEGER")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `favorite` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `defaultRestSec` INTEGER")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `personalNote` TEXT")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `aliases` TEXT")
            }
        }

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "komugi-workout.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14
                    )
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
