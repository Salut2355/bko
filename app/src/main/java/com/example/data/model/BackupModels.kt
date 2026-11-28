package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
data class LevelHistoryEntry(
    val level: String = "",
    val effectiveFrom: String = ""
)

@Serializable
data class StudentRecord(
    val id: String,
    val name: String,
    val level: String,
    val parent: String = "",
    val phone: String = "",
    val group: String,
    val startDate: String,
    val createdAt: String = "",
    val levelHistory: List<LevelHistoryEntry> = emptyList(),
    val billingHistoryVerified: Boolean = true,
    val archived: Boolean = false,
    val archivedAt: String? = null,
    val registrationExempted: Boolean = false
)

@Serializable
data class AttendanceEntry(
    val studentId: String,
    val studentName: String = "",
    val status: String,
    val reason: String = ""
)

@Serializable
data class AttendanceRevision(
    val changedAt: String,
    val sessionStatus: String = "completed",
    val entries: List<AttendanceEntry> = emptyList()
)

@Serializable
data class AttendanceSessionRecord(
    val id: String,
    val date: String,
    val group: String,
    val sessionStatus: String = "completed",
    val entries: List<AttendanceEntry> = emptyList(),
    val createdAt: String = "",
    val updatedAt: String = "",
    val revisions: List<AttendanceRevision> = emptyList()
)

@Serializable
data class ChargeRecord(
    val id: String,
    val studentId: String,
    val studentName: String = "",
    val kind: String = "tuition",
    val label: String = "",
    val amount: Int,
    val periodStart: String = "",
    val dueDate: String = "",
    val graceUntil: String = "",
    val level: String? = null,
    val evidence: String? = null,
    val createdAt: String = "",
    val cancelled: Boolean = false
)

@Serializable
data class PaymentRecord(
    val id: String,
    val chargeId: String,
    val studentId: String,
    val studentName: String = "",
    val amount: Int,
    val appliedAmount: Int? = null,
    val creditAmount: Int? = null,
    val date: String,
    val method: String,
    val reference: String = "",
    val paperReceipt: String = "",
    val receivedAt: String = "",
    val digitalReceiptNumber: String = "",
    val cancelled: Boolean = false,
    val cancelledAt: String? = null,
    val cancellationReason: String? = null
)

@Serializable
data class RefundRecord(
    val id: String,
    val paymentId: String,
    val creditId: String? = null,
    val chargeId: String? = null,
    val studentId: String? = null,
    val studentName: String = "",
    val amount: Int,
    val creditAmount: Int? = null,
    val chargeAmount: Int? = null,
    val date: String,
    val method: String? = null,
    val reference: String = "",
    val reason: String? = null,
    val createdAt: String = ""
)

@Serializable
data class CreditRecord(
    val id: String,
    val paymentId: String,
    val studentId: String,
    val studentName: String = "",
    val amount: Int,
    val createdAt: String = ""
)

@Serializable
data class CreditApplicationRecord(
    val id: String,
    val creditId: String,
    val studentId: String,
    val chargeId: String,
    val amount: Int,
    val appliedAt: String
)

@Serializable
data class ExpenseRecord(
    val id: String,
    val label: String = "",
    val category: String = "",
    val amount: Int,
    val date: String,
    val method: String = "",
    val reference: String = "",
    val evidence: String = "",
    val createdAt: String = ""
)

@Serializable
data class InflowRecord(
    val id: String,
    val label: String = "",
    val amount: Int,
    val date: String,
    val source: String = "",
    val createdAt: String = ""
)

@Serializable
data class ProspectRecord(
    val id: String,
    val name: String,
    val phone: String = "",
    val level: String = "",
    val group: String = "",
    val status: String = "À contacter",
    val createdAt: String = "",
    val updatedAt: String = "",
    val convertedStudentId: String? = null,
    val notesSummary: String = ""
)

@Serializable
data class ProspectNoteRecord(
    val id: String,
    val prospectId: String,
    val note: String,
    val createdAt: String,
    val actor: String = ""
)

@Serializable
data class BillingBaselineRecord(
    val id: String,
    val studentId: String,
    val studentName: String = "",
    val anchorDate: String = "",
    val firstBillPeriod: String,
    val level: String = "",
    val registrationStatus: String,
    val openingBalance: Int,
    val evidence: String? = null,
    val reconciledAt: String = ""
)

@Serializable
data class GroupAssignmentRecord(
    val id: String,
    val studentId: String,
    val studentName: String = "",
    val groupCode: String,
    val effectiveFrom: String,
    val reason: String = "",
    val recordedAt: String = ""
)

@Serializable
data class GroupConfigRecord(
    val id: String,
    val code: String,
    val legacyKeys: List<String> = emptyList(),
    val label: String,
    val scheduleDays: List<Int> = emptyList(),
    val scheduleText: String = "",
    val hours: String = "",
    val teacherName: String = "",
    val capacity: Int = 20,
    val active: Boolean = true
)

@Serializable
data class CenterSettingsRecord(
    val id: String = "default",
    val centerName: String = "CAP SAVOIR",
    val centerSubtitle: String = "Yopougon Siporex",
    val phone: String = "",
    val receiptPrefix: String = "REC",
    val registrationFee: Int = 2000,
    val primaryMonthlyFee: Int = 5000,
    val collegeMonthlyFee: Int = 10000,
    val graceDays: Int = 15,
    val nextReceiptSequence: Int = 10,
    val pinHash: String = "",
    val pinEnabled: Boolean = false,
    val activeRole: String = "admin",
    val activeActorName: String = "Direction"
)

@Serializable
data class AuditEventRecord(
    val id: String,
    val timestamp: String,
    val actor: String = "",
    val role: String = "admin",
    val action: String,
    val entityType: String,
    val entityId: String = "",
    val summary: String,
    val beforeJson: String? = null,
    val afterJson: String? = null,
    val reason: String = ""
)

@Serializable
data class OperationsLedger(
    val charges: List<ChargeRecord> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val refunds: List<RefundRecord> = emptyList(),
    val credits: List<CreditRecord> = emptyList(),
    val creditApplications: List<CreditApplicationRecord> = emptyList(),
    val expenses: List<ExpenseRecord> = emptyList(),
    val inflows: List<InflowRecord> = emptyList(),
    val prospects: List<ProspectRecord> = emptyList(),
    val billingBaselines: List<BillingBaselineRecord> = emptyList(),
    val groupAssignments: List<GroupAssignmentRecord> = emptyList(),
    val prospectNotes: List<ProspectNoteRecord> = emptyList(),
    val auditEvents: List<AuditEventRecord> = emptyList()
)

@Serializable
data class FullBackupPayload(
    val application: String,
    val version: Int,
    val exportedAt: String = "",
    val students: List<StudentRecord> = emptyList(),
    val attendance: List<AttendanceSessionRecord> = emptyList(),
    val operations: OperationsLedger = OperationsLedger(),
    val settings: CenterSettingsRecord? = null,
    val groupConfigs: List<GroupConfigRecord> = emptyList(),
    val checksumSha256: String? = null
)

@Serializable
data class DigitalReceiptPayload(
    val application: String = "CAP SAVOIR MANAGER",
    val type: String = "reçu numérique",
    val receiptId: String,
    val sequentialNumber: String? = null,
    val student: String,
    val amountXOF: Int,
    val appliedToChargeXOF: Int,
    val creditedXOF: Int,
    val chargeId: String,
    val receivedOn: String,
    val method: String,
    val operatorReference: String? = null,
    val paperReceiptNumber: String? = null,
    val cancelled: Boolean = false,
    val generatedAt: String
)
