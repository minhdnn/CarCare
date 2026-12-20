package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ExpenseLabelEntity
import com.example.data.model.ExpenseTagDefaultMappingEntity
import com.example.data.model.ExpenseTagEntity
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceScheduleRule
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.RecordSecondaryLabelCrossRef
import com.example.data.model.RecordTaskCrossRef
import com.example.data.model.Vehicle
import com.example.data.model.VehicleChecklistLog

@Database(
    entities = [
        Vehicle::class,
        MaintenanceTaskTemplate::class,
        MaintenanceRecord::class,
        MaintenanceScheduleRule::class,
        VehicleChecklistLog::class,
        ExpenseTagEntity::class,
        ExpenseLabelEntity::class,
        RecordSecondaryLabelCrossRef::class,
        ExpenseTagDefaultMappingEntity::class,
        OdoCheckpointEntity::class,
        RecordTaskCrossRef::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun maintenanceTaskDao(): MaintenanceTaskDao
    abstract fun maintenanceRecordDao(): MaintenanceRecordDao
    abstract fun maintenanceScheduleRuleDao(): MaintenanceScheduleRuleDao
    abstract fun vehicleChecklistLogDao(): VehicleChecklistLogDao
    abstract fun expenseTagDao(): ExpenseTagDao
    abstract fun expenseLabelDao(): ExpenseLabelDao
    abstract fun expenseTagDefaultMappingDao(): ExpenseTagDefaultMappingDao
    abstract fun odoCheckpointDao(): OdoCheckpointDao
    abstract fun recordTaskCrossRefDao(): RecordTaskCrossRefDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private fun hasColumn(db: SupportSQLiteDatabase, tableName: String, columnName: String): Boolean {
            db.query("PRAGMA table_info(`$tableName`)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIndex >= 0 && cursor.getString(nameIndex) == columnName) {
                        return true
                    }
                }
            }
            return false
        }

        private fun ensureV6Schema(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `expense_tags` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `normalizedName` TEXT NOT NULL,
                    `colorKey` TEXT NOT NULL,
                    `iconKey` TEXT NOT NULL,
                    `sortOrder` INTEGER NOT NULL,
                    `isArchived` INTEGER NOT NULL,
                    `systemKey` TEXT,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_expense_tags_normalizedName` ON `expense_tags` (`normalizedName`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_expense_tags_systemKey` ON `expense_tags` (`systemKey`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_tags_sortOrder` ON `expense_tags` (`sortOrder`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `expense_labels` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `normalizedName` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_expense_labels_normalizedName` ON `expense_labels` (`normalizedName`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `record_secondary_label_cross_ref` (
                    `recordId` INTEGER NOT NULL,
                    `labelId` INTEGER NOT NULL,
                    PRIMARY KEY(`recordId`, `labelId`),
                    FOREIGN KEY(`recordId`) REFERENCES `maintenance_records`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`labelId`) REFERENCES `expense_labels`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_secondary_label_cross_ref_recordId` ON `record_secondary_label_cross_ref` (`recordId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_secondary_label_cross_ref_labelId` ON `record_secondary_label_cross_ref` (`labelId`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `expense_tag_default_mappings` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `scopeType` TEXT NOT NULL,
                    `scopeKey` TEXT NOT NULL,
                    `tagId` INTEGER NOT NULL,
                    `vehicleId` INTEGER,
                    `vehicleScopeId` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    FOREIGN KEY(`tagId`) REFERENCES `expense_tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
            """.trimIndent())
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_expense_tag_default_mappings_scopeType_scopeKey_vehicleScopeId` ON `expense_tag_default_mappings` (`scopeType`, `scopeKey`, `vehicleScopeId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_tag_default_mappings_tagId` ON `expense_tag_default_mappings` (`tagId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_tag_default_mappings_vehicleId` ON `expense_tag_default_mappings` (`vehicleId`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `odo_checkpoints` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `vehicleId` INTEGER NOT NULL,
                    `odometer` INTEGER NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `title` TEXT,
                    `note` TEXT,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    FOREIGN KEY(`vehicleId`) REFERENCES `vehicles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_odo_checkpoints_vehicleId` ON `odo_checkpoints` (`vehicleId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_odo_checkpoints_timestamp` ON `odo_checkpoints` (`timestamp`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_odo_checkpoints_odometer` ON `odo_checkpoints` (`odometer`)")

            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `record_task_cross_ref` (
                    `recordId` INTEGER NOT NULL,
                    `taskTemplateId` INTEGER NOT NULL,
                    `allocatedCost` REAL,
                    PRIMARY KEY(`recordId`, `taskTemplateId`),
                    FOREIGN KEY(`recordId`) REFERENCES `maintenance_records`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_task_cross_ref_recordId` ON `record_task_cross_ref` (`recordId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_task_cross_ref_taskTemplateId` ON `record_task_cross_ref` (`taskTemplateId`)")

            if (!hasColumn(db, "maintenance_records", "primaryExpenseTagId")) {
                db.execSQL("ALTER TABLE `maintenance_records` ADD COLUMN `primaryExpenseTagId` INTEGER")
            }
            if (!hasColumn(db, "maintenance_task_templates", "groupKey")) {
                db.execSQL("ALTER TABLE `maintenance_task_templates` ADD COLUMN `groupKey` TEXT NOT NULL DEFAULT 'EXTERIOR'")
            }
            if (!hasColumn(db, "maintenance_task_templates", "isReminderEnabled")) {
                db.execSQL("ALTER TABLE `maintenance_task_templates` ADD COLUMN `isReminderEnabled` INTEGER NOT NULL DEFAULT 1")
            }
            if (!hasColumn(db, "maintenance_task_templates", "isArchived")) {
                db.execSQL("ALTER TABLE `maintenance_task_templates` ADD COLUMN `isArchived` INTEGER NOT NULL DEFAULT 0")
            }
            if (!hasColumn(db, "maintenance_schedule_rules", "linkedRecordId")) {
                db.execSQL("ALTER TABLE `maintenance_schedule_rules` ADD COLUMN `linkedRecordId` INTEGER")
            }
        }

        private fun ensureV7SchemaAndNormalizeLegacy(db: SupportSQLiteDatabase) {
            if (!hasColumn(db, "vehicles", "currencyCode")) {
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `currencyCode` TEXT NOT NULL DEFAULT 'VND'")
            }
            if (!hasColumn(db, "vehicles", "distanceUnit")) {
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `distanceUnit` TEXT NOT NULL DEFAULT 'KM'")
            }
            if (!hasColumn(db, "vehicles", "volumeUnit")) {
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `volumeUnit` TEXT NOT NULL DEFAULT 'LITERS'")
            }
            if (!hasColumn(db, "maintenance_records", "deletedAt")) {
                db.execSQL("ALTER TABLE `maintenance_records` ADD COLUMN `deletedAt` INTEGER")
            }
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_maintenance_records_deletedAt` ON `maintenance_records` (`deletedAt`)")

            // One-time safe normalization of legacy "DIY" values to "CAR_CARE" while preserving all existing records
            db.execSQL("UPDATE `maintenance_records` SET `type` = 'CAR_CARE' WHERE UPPER(`type`) = 'DIY'")
            db.execSQL("UPDATE `maintenance_task_templates` SET `category` = 'CAR_CARE' WHERE UPPER(`category`) = 'DIY'")
        }

        private fun ensureV8EvPowertrain(db: SupportSQLiteDatabase) {
            if (!hasColumn(db, "vehicles", "powertrain")) {
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `powertrain` TEXT NOT NULL DEFAULT 'GAS'")
            }
            db.execSQL(
                "UPDATE `vehicles` SET `powertrain` = 'EV' " +
                    "WHERE UPPER(`volumeUnit`) = 'KWH' " +
                    "OR LOWER(`fuelType`) LIKE '%điện%' " +
                    "OR LOWER(`fuelType`) LIKE '%electric%' " +
                    "OR LOWER(TRIM(`fuelType`)) = 'ev'"
            )
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                ensureV6Schema(db)
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                ensureV7SchemaAndNormalizeLegacy(db)
            }
        }

        val MIGRATION_5_7 = object : Migration(5, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                ensureV6Schema(db)
                ensureV7SchemaAndNormalizeLegacy(db)
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                ensureV8EvPowertrain(db)
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "car_care_database"
                )
                    .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_5_7, MIGRATION_7_8)
                    .fallbackToDestructiveMigration(false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
