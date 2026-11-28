package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        StudentEntity::class,
        AttendanceSessionEntity::class,
        ChargeEntity::class,
        PaymentEntity::class,
        RefundEntity::class,
        CreditEntity::class,
        CreditApplicationEntity::class,
        ExpenseEntity::class,
        InflowEntity::class,
        ProspectEntity::class,
        ProspectNoteEntity::class,
        BillingBaselineEntity::class,
        GroupAssignmentEntity::class,
        GroupConfigEntity::class,
        CenterSettingsEntity::class,
        AuditEventEntity::class,
        Student::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun studentProfileDao(): StudentProfileDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun operationsDao(): OperationsDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE charges ADD COLUMN cancelled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE payments ADD COLUMN digitalReceiptNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE payments ADD COLUMN cancelled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE payments ADD COLUMN cancelledAt TEXT")
                db.execSQL("ALTER TABLE payments ADD COLUMN cancellationReason TEXT")
                db.execSQL("ALTER TABLE prospects ADD COLUMN convertedStudentId TEXT")
                db.execSQL("ALTER TABLE prospects ADD COLUMN notesSummary TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS prospect_notes (
                        id TEXT NOT NULL PRIMARY KEY,
                        prospectId TEXT NOT NULL,
                        note TEXT NOT NULL,
                        createdAt TEXT NOT NULL,
                        actor TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS group_assignments (
                        id TEXT NOT NULL PRIMARY KEY,
                        studentId TEXT NOT NULL,
                        studentName TEXT NOT NULL,
                        groupCode TEXT NOT NULL,
                        effectiveFrom TEXT NOT NULL,
                        reason TEXT NOT NULL,
                        recordedAt TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS group_configs (
                        id TEXT NOT NULL PRIMARY KEY,
                        code TEXT NOT NULL,
                        legacyKeysJson TEXT NOT NULL,
                        label TEXT NOT NULL,
                        scheduleDaysJson TEXT NOT NULL,
                        scheduleText TEXT NOT NULL,
                        hours TEXT NOT NULL,
                        teacherName TEXT NOT NULL,
                        capacity INTEGER NOT NULL,
                        active INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS center_settings (
                        id TEXT NOT NULL PRIMARY KEY,
                        centerName TEXT NOT NULL,
                        centerSubtitle TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        receiptPrefix TEXT NOT NULL,
                        registrationFee INTEGER NOT NULL,
                        primaryMonthlyFee INTEGER NOT NULL,
                        collegeMonthlyFee INTEGER NOT NULL,
                        graceDays INTEGER NOT NULL,
                        nextReceiptSequence INTEGER NOT NULL,
                        pinHash TEXT NOT NULL,
                        pinEnabled INTEGER NOT NULL,
                        activeRole TEXT NOT NULL,
                        activeActorName TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS audit_events (
                        id TEXT NOT NULL PRIMARY KEY,
                        timestamp TEXT NOT NULL,
                        actor TEXT NOT NULL,
                        role TEXT NOT NULL,
                        action TEXT NOT NULL,
                        entityType TEXT NOT NULL,
                        entityId TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        beforeJson TEXT,
                        afterJson TEXT,
                        reason TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS student_profiles (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        nom TEXT NOT NULL,
                        prenom TEXT NOT NULL,
                        dateNaissance TEXT NOT NULL,
                        niveauScolaire TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cap_savoir_manager.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
