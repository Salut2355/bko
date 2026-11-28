package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students")
    suspend fun getAllOnce(): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(students: List<StudentEntity>)

    @Query("DELETE FROM students")
    suspend fun clearAll()
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_sessions ORDER BY date DESC")
    fun observeAll(): Flow<List<AttendanceSessionEntity>>

    @Query("SELECT * FROM attendance_sessions")
    suspend fun getAllOnce(): List<AttendanceSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: AttendanceSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<AttendanceSessionEntity>)

    @Query("DELETE FROM attendance_sessions")
    suspend fun clearAll()
}

@Dao
interface OperationsDao {
    @Query("SELECT * FROM charges")
    fun observeCharges(): Flow<List<ChargeEntity>>

    @Query("SELECT * FROM payments")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM refunds")
    fun observeRefunds(): Flow<List<RefundEntity>>

    @Query("SELECT * FROM credits")
    fun observeCredits(): Flow<List<CreditEntity>>

    @Query("SELECT * FROM credit_applications")
    fun observeCreditApplications(): Flow<List<CreditApplicationEntity>>

    @Query("SELECT * FROM expenses")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM inflows")
    fun observeInflows(): Flow<List<InflowEntity>>

    @Query("SELECT * FROM prospects")
    fun observeProspects(): Flow<List<ProspectEntity>>

    @Query("SELECT * FROM prospect_notes ORDER BY createdAt DESC")
    fun observeProspectNotes(): Flow<List<ProspectNoteEntity>>

    @Query("SELECT * FROM billing_baselines")
    fun observeBillingBaselines(): Flow<List<BillingBaselineEntity>>

    @Query("SELECT * FROM group_assignments ORDER BY effectiveFrom DESC, recordedAt DESC")
    fun observeGroupAssignments(): Flow<List<GroupAssignmentEntity>>

    @Query("SELECT * FROM audit_events ORDER BY timestamp DESC")
    fun observeAuditEvents(): Flow<List<AuditEventEntity>>

    @Query("SELECT * FROM charges")
    suspend fun getChargesOnce(): List<ChargeEntity>

    @Query("SELECT * FROM payments")
    suspend fun getPaymentsOnce(): List<PaymentEntity>

    @Query("SELECT * FROM refunds")
    suspend fun getRefundsOnce(): List<RefundEntity>

    @Query("SELECT * FROM credits")
    suspend fun getCreditsOnce(): List<CreditEntity>

    @Query("SELECT * FROM credit_applications")
    suspend fun getCreditApplicationsOnce(): List<CreditApplicationEntity>

    @Query("SELECT * FROM expenses")
    suspend fun getExpensesOnce(): List<ExpenseEntity>

    @Query("SELECT * FROM inflows")
    suspend fun getInflowsOnce(): List<InflowEntity>

    @Query("SELECT * FROM prospects")
    suspend fun getProspectsOnce(): List<ProspectEntity>

    @Query("SELECT * FROM prospect_notes")
    suspend fun getProspectNotesOnce(): List<ProspectNoteEntity>

    @Query("SELECT * FROM billing_baselines")
    suspend fun getBillingBaselinesOnce(): List<BillingBaselineEntity>

    @Query("SELECT * FROM group_assignments")
    suspend fun getGroupAssignmentsOnce(): List<GroupAssignmentEntity>

    @Query("SELECT * FROM audit_events ORDER BY timestamp DESC")
    suspend fun getAuditEventsOnce(): List<AuditEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharge(item: ChargeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharges(items: List<ChargeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(item: PaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayments(items: List<PaymentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRefund(item: RefundEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRefunds(items: List<RefundEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCredit(item: CreditEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCredits(items: List<CreditEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCreditApplication(item: CreditApplicationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCreditApplications(items: List<CreditApplicationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(item: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenses(items: List<ExpenseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInflow(item: InflowEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInflows(items: List<InflowEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProspect(item: ProspectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProspects(items: List<ProspectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProspectNote(item: ProspectNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProspectNotes(items: List<ProspectNoteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBillingBaseline(item: BillingBaselineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBillingBaselines(items: List<BillingBaselineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroupAssignment(item: GroupAssignmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroupAssignments(items: List<GroupAssignmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAuditEvent(item: AuditEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAuditEvents(items: List<AuditEventEntity>)

    @Query("DELETE FROM charges")
    suspend fun clearCharges()

    @Query("DELETE FROM payments")
    suspend fun clearPayments()

    @Query("DELETE FROM refunds")
    suspend fun clearRefunds()

    @Query("DELETE FROM credits")
    suspend fun clearCredits()

    @Query("DELETE FROM credit_applications")
    suspend fun clearCreditApplications()

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    @Query("DELETE FROM inflows")
    suspend fun clearInflows()

    @Query("DELETE FROM prospects")
    suspend fun clearProspects()

    @Query("DELETE FROM prospect_notes")
    suspend fun clearProspectNotes()

    @Query("DELETE FROM billing_baselines")
    suspend fun clearBillingBaselines()

    @Query("DELETE FROM group_assignments")
    suspend fun clearGroupAssignments()

    @Query("DELETE FROM audit_events")
    suspend fun clearAuditEvents()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM center_settings WHERE id = 'default' LIMIT 1")
    fun observeSettings(): Flow<CenterSettingsEntity?>

    @Query("SELECT * FROM center_settings WHERE id = 'default' LIMIT 1")
    suspend fun getSettingsOnce(): CenterSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: CenterSettingsEntity)

    @Query("SELECT * FROM group_configs ORDER BY code COLLATE NOCASE ASC")
    fun observeGroupConfigs(): Flow<List<GroupConfigEntity>>

    @Query("SELECT * FROM group_configs ORDER BY code COLLATE NOCASE ASC")
    suspend fun getGroupConfigsOnce(): List<GroupConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroupConfig(config: GroupConfigEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroupConfigs(configs: List<GroupConfigEntity>)

    @Query("DELETE FROM group_configs")
    suspend fun clearGroupConfigs()
}
