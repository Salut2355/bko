package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AttendanceEntry
import com.example.data.model.AttendanceRevision
import com.example.data.model.AttendanceSessionRecord
import com.example.data.model.AuditEventRecord
import com.example.data.model.BillingBaselineRecord
import com.example.data.model.CenterSettingsRecord
import com.example.data.model.ChargeRecord
import com.example.data.model.CreditApplicationRecord
import com.example.data.model.CreditRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.GroupAssignmentRecord
import com.example.data.model.GroupConfigRecord
import com.example.data.model.InflowRecord
import com.example.data.model.LevelHistoryEntry
import com.example.data.model.PaymentRecord
import com.example.data.model.ProspectNoteRecord
import com.example.data.model.ProspectRecord
import com.example.data.model.RefundRecord
import com.example.data.model.StudentRecord
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val entityJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val level: String,
    val parent: String,
    val phone: String,
    val groupName: String,
    val startDate: String,
    val createdAt: String,
    val levelHistoryJson: String,
    val billingHistoryVerified: Boolean,
    val archived: Boolean,
    val archivedAt: String?,
    val registrationExempted: Boolean
)

@Entity(tableName = "attendance_sessions")
data class AttendanceSessionEntity(
    @PrimaryKey val id: String,
    val date: String,
    val groupName: String,
    val sessionStatus: String,
    val entriesJson: String,
    val createdAt: String,
    val updatedAt: String,
    val revisionsJson: String
)

@Entity(tableName = "charges")
data class ChargeEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentName: String,
    val kind: String,
    val label: String,
    val amount: Int,
    val periodStart: String,
    val dueDate: String,
    val graceUntil: String,
    val level: String?,
    val evidence: String?,
    val createdAt: String,
    val cancelled: Boolean = false
)

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey val id: String,
    val chargeId: String,
    val studentId: String,
    val studentName: String,
    val amount: Int,
    val appliedAmount: Int?,
    val creditAmount: Int?,
    val date: String,
    val method: String,
    val reference: String,
    val paperReceipt: String,
    val receivedAt: String,
    val digitalReceiptNumber: String = "",
    val cancelled: Boolean = false,
    val cancelledAt: String? = null,
    val cancellationReason: String? = null
)

@Entity(tableName = "refunds")
data class RefundEntity(
    @PrimaryKey val id: String,
    val paymentId: String,
    val creditId: String?,
    val chargeId: String?,
    val studentId: String?,
    val studentName: String,
    val amount: Int,
    val creditAmount: Int?,
    val chargeAmount: Int?,
    val date: String,
    val method: String?,
    val reference: String,
    val reason: String?,
    val createdAt: String
)

@Entity(tableName = "credits")
data class CreditEntity(
    @PrimaryKey val id: String,
    val paymentId: String,
    val studentId: String,
    val studentName: String,
    val amount: Int,
    val createdAt: String
)

@Entity(tableName = "credit_applications")
data class CreditApplicationEntity(
    @PrimaryKey val id: String,
    val creditId: String,
    val studentId: String,
    val chargeId: String,
    val amount: Int,
    val appliedAt: String
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val label: String,
    val category: String,
    val amount: Int,
    val date: String,
    val method: String,
    val reference: String,
    val evidence: String,
    val createdAt: String
)

@Entity(tableName = "inflows")
data class InflowEntity(
    @PrimaryKey val id: String,
    val label: String,
    val amount: Int,
    val date: String,
    val source: String,
    val createdAt: String
)

@Entity(tableName = "prospects")
data class ProspectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val level: String,
    val groupName: String,
    val status: String,
    val createdAt: String,
    val updatedAt: String,
    val convertedStudentId: String? = null,
    val notesSummary: String = ""
)

@Entity(tableName = "prospect_notes")
data class ProspectNoteEntity(
    @PrimaryKey val id: String,
    val prospectId: String,
    val note: String,
    val createdAt: String,
    val actor: String
)

@Entity(tableName = "billing_baselines")
data class BillingBaselineEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentName: String,
    val anchorDate: String,
    val firstBillPeriod: String,
    val level: String,
    val registrationStatus: String,
    val openingBalance: Int,
    val evidence: String?,
    val reconciledAt: String
)

@Entity(tableName = "group_assignments")
data class GroupAssignmentEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentName: String,
    val groupCode: String,
    val effectiveFrom: String,
    val reason: String,
    val recordedAt: String
)

@Entity(tableName = "group_configs")
data class GroupConfigEntity(
    @PrimaryKey val id: String,
    val code: String,
    val legacyKeysJson: String,
    val label: String,
    val scheduleDaysJson: String,
    val scheduleText: String,
    val hours: String,
    val teacherName: String,
    val capacity: Int,
    val active: Boolean
)

@Entity(tableName = "center_settings")
data class CenterSettingsEntity(
    @PrimaryKey val id: String,
    val centerName: String,
    val centerSubtitle: String,
    val phone: String,
    val receiptPrefix: String,
    val registrationFee: Int,
    val primaryMonthlyFee: Int,
    val collegeMonthlyFee: Int,
    val graceDays: Int,
    val nextReceiptSequence: Int,
    val pinHash: String,
    val pinEnabled: Boolean,
    val activeRole: String,
    val activeActorName: String
)

@Entity(tableName = "audit_events")
data class AuditEventEntity(
    @PrimaryKey val id: String,
    val timestamp: String,
    val actor: String,
    val role: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val beforeJson: String?,
    val afterJson: String?,
    val reason: String
)

fun StudentEntity.toRecord() = StudentRecord(
    id = id,
    name = name,
    level = level,
    parent = parent,
    phone = phone,
    group = groupName,
    startDate = startDate,
    createdAt = createdAt,
    levelHistory = runCatching { entityJson.decodeFromString<List<LevelHistoryEntry>>(levelHistoryJson) }.getOrDefault(emptyList()),
    billingHistoryVerified = billingHistoryVerified,
    archived = archived,
    archivedAt = archivedAt,
    registrationExempted = registrationExempted
)

fun StudentRecord.toEntity() = StudentEntity(
    id = id,
    name = name,
    level = level,
    parent = parent,
    phone = phone,
    groupName = group,
    startDate = startDate,
    createdAt = createdAt,
    levelHistoryJson = entityJson.encodeToString(levelHistory),
    billingHistoryVerified = billingHistoryVerified,
    archived = archived,
    archivedAt = archivedAt,
    registrationExempted = registrationExempted
)

fun AttendanceSessionEntity.toRecord() = AttendanceSessionRecord(
    id = id,
    date = date,
    group = groupName,
    sessionStatus = sessionStatus,
    entries = runCatching { entityJson.decodeFromString<List<AttendanceEntry>>(entriesJson) }.getOrDefault(emptyList()),
    createdAt = createdAt,
    updatedAt = updatedAt,
    revisions = runCatching { entityJson.decodeFromString<List<AttendanceRevision>>(revisionsJson) }.getOrDefault(emptyList())
)

fun AttendanceSessionRecord.toEntity() = AttendanceSessionEntity(
    id = id,
    date = date,
    groupName = group,
    sessionStatus = sessionStatus,
    entriesJson = entityJson.encodeToString(entries),
    createdAt = createdAt,
    updatedAt = updatedAt,
    revisionsJson = entityJson.encodeToString(revisions)
)

fun ChargeEntity.toRecord() = ChargeRecord(id, studentId, studentName, kind, label, amount, periodStart, dueDate, graceUntil, level, evidence, createdAt, cancelled)
fun ChargeRecord.toEntity() = ChargeEntity(id, studentId, studentName, kind, label, amount, periodStart, dueDate, graceUntil, level, evidence, createdAt, cancelled)

fun PaymentEntity.toRecord() = PaymentRecord(id, chargeId, studentId, studentName, amount, appliedAmount, creditAmount, date, method, reference, paperReceipt, receivedAt, digitalReceiptNumber, cancelled, cancelledAt, cancellationReason)
fun PaymentRecord.toEntity() = PaymentEntity(id, chargeId, studentId, studentName, amount, appliedAmount, creditAmount, date, method, reference, paperReceipt, receivedAt, digitalReceiptNumber, cancelled, cancelledAt, cancellationReason)

fun RefundEntity.toRecord() = RefundRecord(id, paymentId, creditId, chargeId, studentId, studentName, amount, creditAmount, chargeAmount, date, method, reference, reason, createdAt)
fun RefundRecord.toEntity() = RefundEntity(id, paymentId, creditId, chargeId, studentId, studentName, amount, creditAmount, chargeAmount, date, method, reference, reason, createdAt)

fun CreditEntity.toRecord() = CreditRecord(id, paymentId, studentId, studentName, amount, createdAt)
fun CreditRecord.toEntity() = CreditEntity(id, paymentId, studentId, studentName, amount, createdAt)

fun CreditApplicationEntity.toRecord() = CreditApplicationRecord(id, creditId, studentId, chargeId, amount, appliedAt)
fun CreditApplicationRecord.toEntity() = CreditApplicationEntity(id, creditId, studentId, chargeId, amount, appliedAt)

fun ExpenseEntity.toRecord() = ExpenseRecord(id, label, category, amount, date, method, reference, evidence, createdAt)
fun ExpenseRecord.toEntity() = ExpenseEntity(id, label, category, amount, date, method, reference, evidence, createdAt)

fun InflowEntity.toRecord() = InflowRecord(id, label, amount, date, source, createdAt)
fun InflowRecord.toEntity() = InflowEntity(id, label, amount, date, source, createdAt)

fun ProspectEntity.toRecord() = ProspectRecord(id, name, phone, level, groupName, status, createdAt, updatedAt, convertedStudentId, notesSummary)
fun ProspectRecord.toEntity() = ProspectEntity(id, name, phone, level, group, status, createdAt, updatedAt, convertedStudentId, notesSummary)

fun ProspectNoteEntity.toRecord() = ProspectNoteRecord(id, prospectId, note, createdAt, actor)
fun ProspectNoteRecord.toEntity() = ProspectNoteEntity(id, prospectId, note, createdAt, actor)

fun BillingBaselineEntity.toRecord() = BillingBaselineRecord(id, studentId, studentName, anchorDate, firstBillPeriod, level, registrationStatus, openingBalance, evidence, reconciledAt)
fun BillingBaselineRecord.toEntity() = BillingBaselineEntity(id, studentId, studentName, anchorDate, firstBillPeriod, level, registrationStatus, openingBalance, evidence, reconciledAt)

fun GroupAssignmentEntity.toRecord() = GroupAssignmentRecord(id, studentId, studentName, groupCode, effectiveFrom, reason, recordedAt)
fun GroupAssignmentRecord.toEntity() = GroupAssignmentEntity(id, studentId, studentName, groupCode, effectiveFrom, reason, recordedAt)

fun GroupConfigEntity.toRecord() = GroupConfigRecord(
    id = id,
    code = code,
    legacyKeys = runCatching { entityJson.decodeFromString<List<String>>(legacyKeysJson) }.getOrDefault(emptyList()),
    label = label,
    scheduleDays = runCatching { entityJson.decodeFromString<List<Int>>(scheduleDaysJson) }.getOrDefault(emptyList()),
    scheduleText = scheduleText,
    hours = hours,
    teacherName = teacherName,
    capacity = capacity,
    active = active
)

fun GroupConfigRecord.toEntity() = GroupConfigEntity(
    id = id,
    code = code,
    legacyKeysJson = entityJson.encodeToString(legacyKeys),
    label = label,
    scheduleDaysJson = entityJson.encodeToString(scheduleDays),
    scheduleText = scheduleText,
    hours = hours,
    teacherName = teacherName,
    capacity = capacity,
    active = active
)

fun CenterSettingsEntity.toRecord() = CenterSettingsRecord(
    id = id,
    centerName = centerName,
    centerSubtitle = centerSubtitle,
    phone = phone,
    receiptPrefix = receiptPrefix,
    registrationFee = registrationFee,
    primaryMonthlyFee = primaryMonthlyFee,
    collegeMonthlyFee = collegeMonthlyFee,
    graceDays = graceDays,
    nextReceiptSequence = nextReceiptSequence,
    pinHash = pinHash,
    pinEnabled = pinEnabled,
    activeRole = activeRole,
    activeActorName = activeActorName
)

fun CenterSettingsRecord.toEntity() = CenterSettingsEntity(
    id = id,
    centerName = centerName,
    centerSubtitle = centerSubtitle,
    phone = phone,
    receiptPrefix = receiptPrefix,
    registrationFee = registrationFee,
    primaryMonthlyFee = primaryMonthlyFee,
    collegeMonthlyFee = collegeMonthlyFee,
    graceDays = graceDays,
    nextReceiptSequence = nextReceiptSequence,
    pinHash = pinHash,
    pinEnabled = pinEnabled,
    activeRole = activeRole,
    activeActorName = activeActorName
)

fun AuditEventEntity.toRecord() = AuditEventRecord(id, timestamp, actor, role, action, entityType, entityId, summary, beforeJson, afterJson, reason)
fun AuditEventRecord.toEntity() = AuditEventEntity(id, timestamp, actor, role, action, entityType, entityId, summary, beforeJson, afterJson, reason)
