package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProjectEntity::class,
        ClipEntity::class,
        OverlayClipEntity::class,
        TextOverlayEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class RaistarDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    companion object {
        private const val DB_NAME = "raistar_studio.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN lastPlayheadMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE projects ADD COLUMN selectedClipId TEXT")
                db.execSQL("ALTER TABLE projects ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE projects ADD COLUMN createdAtMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE projects SET createdAtMs = updatedAtMs WHERE createdAtMs = 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clips ADD COLUMN transitionOutPresetId TEXT NOT NULL DEFAULT 'none'")
                db.execSQL("ALTER TABLE clips ADD COLUMN transitionOutDurationMs INTEGER NOT NULL DEFAULT 600")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN bgmVolumeKeyframesData TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE clips ADD COLUMN volumeKeyframesData TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clips ADD COLUMN stabilizationEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE clips ADD COLUMN stabilizationPresetId TEXT NOT NULL DEFAULT 'balanced'")
                db.execSQL("ALTER TABLE clips ADD COLUMN stabilizationStrength REAL NOT NULL DEFAULT 0.72")
                db.execSQL("ALTER TABLE clips ADD COLUMN stabilizationMaxCrop REAL NOT NULL DEFAULT 0.10")
                db.execSQL("ALTER TABLE clips ADD COLUMN stabilizationLockHorizon INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE clips ADD COLUMN stabilizationSamplesData TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE clips ADD COLUMN stabilizationReductionPct INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN audioStartOffsetMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE clips ADD COLUMN transformKeyframesData TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `overlay_clips` (
                        `id` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        `uriString` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `isImage` INTEGER NOT NULL,
                        `sourceDurationMs` INTEGER NOT NULL,
                        `trimStartMs` INTEGER NOT NULL,
                        `trimEndMs` INTEGER NOT NULL,
                        `timelineStartMs` INTEGER NOT NULL,
                        `scale` REAL NOT NULL,
                        `positionX` REAL NOT NULL,
                        `positionY` REAL NOT NULL,
                        `opacity` REAL NOT NULL,
                        `cornerRadius` REAL NOT NULL,
                        `volume` REAL NOT NULL,
                        `isMuted` INTEGER NOT NULL,
                        `transformKeyframesData` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_overlay_clips_projectId` ON `overlay_clips` (`projectId`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE clips ADD COLUMN chromaCustomColorHex INTEGER NOT NULL DEFAULT 4279556394")
                db.execSQL("ALTER TABLE clips ADD COLUMN chromaSpillSuppression REAL NOT NULL DEFAULT 0.35")
                db.execSQL("ALTER TABLE clips ADD COLUMN transitionOutEasingId TEXT NOT NULL DEFAULT 'smooth'")
                db.execSQL("ALTER TABLE clips ADD COLUMN transitionOutIntensity REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE clips ADD COLUMN transitionOutSoftness REAL NOT NULL DEFAULT 0.06")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `text_overlays` (
                        `id` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        `text` TEXT NOT NULL,
                        `fontId` TEXT NOT NULL,
                        `fontSizeSp` REAL NOT NULL,
                        `textColorHex` INTEGER NOT NULL,
                        `outlineColorHex` INTEGER NOT NULL,
                        `outlineWidthDp` REAL NOT NULL,
                        `backgroundColorHex` INTEGER NOT NULL,
                        `positionX` REAL NOT NULL,
                        `positionY` REAL NOT NULL,
                        `startTimeMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `entryAnimationId` TEXT NOT NULL,
                        `exitAnimationId` TEXT NOT NULL,
                        `animationDurationMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_text_overlays_projectId` ON `text_overlays` (`projectId`)")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN autoEnhanceExport INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE projects ADD COLUMN studioPayloadJson TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: RaistarDatabase? = null

        fun getInstance(context: Context): RaistarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext)
                    .also { INSTANCE = it }
            }
        }

        fun resetDatabase(context: Context): RaistarDatabase {
            return synchronized(this) {
                runCatching { INSTANCE?.close() }
                INSTANCE = null
                runCatching { context.applicationContext.deleteDatabase(DB_NAME) }
                buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): RaistarDatabase {
            return Room.databaseBuilder(
                appContext,
                RaistarDatabase::class.java,
                DB_NAME
            )
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8
                )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                .build()
        }

        fun createInMemory(context: Context): RaistarDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                RaistarDatabase::class.java
            )
                .allowMainThreadQueries()
                .build()
        }
    }
}
