package com.example.data.remote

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
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

object CloudSyncMapper {

    fun toFirestoreDocId(recordId: String): String {
        val sanitized = recordId
            .replace(":", "_")
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(128)
        return sanitized.ifBlank { "doc_default" }
    }

    private fun DocumentSnapshot.recordIdOrDocId(): String =
        getString("recordId")?.takeIf { it.isNotBlank() } ?: id

    @Suppress("UNCHECKED_CAST")
    private fun mapList(raw: Any?): List<Map<String, Any?>> =
        (raw as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()

    private fun numInt(map: Map<String, Any?>, key: String, default: Int = 0): Int =
        (map[key] as? Number)?.toInt() ?: default

    private fun str(map: Map<String, Any?>, key: String, default: String = ""): String =
        (map[key] as? String) ?: default

    @Suppress("UNCHECKED_CAST")
    private fun filterNonNull(raw: Map<String, Any?>): Map<String, Any> =
        raw.filterValues { it != null } as Map<String, Any>

    // --- User Account ---
    fun userAccountCreateMap(userId: String, displayName: String?, email: String?): Map<String, Any> =
        filterNonNull(
            mapOf(
                "userId" to userId,
                "displayName" to displayName?.take(120),
                "email" to email?.take(160),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

    fun userAccountUpdateMap(displayName: String?, email: String?): Map<String, Any> =
        mapOf(
            "displayName" to (displayName?.take(120) ?: FieldValue.delete()),
            "email" to (email?.take(160) ?: FieldValue.delete()),
            "updatedAt" to FieldValue.serverTimestamp()
        )

    // --- Student ---
    fun StudentRecord.toCreateMap(): Map<String, Any> = filterNonNull(
        mapOf(
            "recordId" to id.take(160),
            "name" to name.take(150),
            "level" to level.take(40),
            "parent" to parent.take(150),
            "phone" to phone.take(60),
            "group" to group.take(80),
            "startDate" to startDate.take(20),
            "createdAtIso" to createdAt.take(40),
            "levelHistory" to levelHistory.take(50).map { mapOf("level" to it.level, "effectiveFrom" to it.effectiveFrom) },
            "billingHistoryVerified" to billingHistoryVerified,
            "archived" to archived,
            "archivedAt" to archivedAt?.take(40),
            "registrationExempted" to registrationExempted,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun StudentRecord.toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.take(150),
        "level" to level.take(40),
        "parent" to parent.take(150),
        "phone" to phone.take(60),
        "group" to group.take(80),
        "startDate" to startDate.take(20),
        "levelHistory" to levelHistory.take(50).map { mapOf("level" to it.level, "effectiveFrom" to it.effectiveFrom) },
        "billingHistoryVerified" to billingHistoryVerified,
        "archived" to archived,
        "archivedAt" to (archivedAt?.take(40) ?: FieldValue.delete()),
        "registrationExempted" to registrationExempted,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toStudentRecord(): StudentRecord? {
        val studentName = getString("name") ?: return null
        val level = getString("level") ?: return null
        val group = getString("group") ?: return null
        val history = mapList(get("levelHistory")).map {
            LevelHistoryEntry(
                level = str(it, "level"),
                effectiveFrom = str(it, "effectiveFrom")
            )
        }
        return StudentRecord(
            id = recordIdOrDocId(),
            name = studentName,
            level = level,
            parent = getString("parent") ?: "",
            phone = getString("phone") ?: "",
            group = group,
            startDate = getString("startDate") ?: "",
            createdAt = getString("createdAtIso") ?: "",
            levelHistory = history,
            billingHistoryVerified = getBoolean("billingHistoryVerified") ?: true,
            archived = getBoolean("archived") ?: false,
            archivedAt = getString("archivedAt"),
            registrationExempted = getBoolean("registrationExempted") ?: false
        )
    }

    // --- Attendance Session ---
    private fun AttendanceEntry.toMap(): Map<String, Any> = mapOf(
        "studentId" to studentId,
        "studentName" to studentName,
        "status" to status,
        "reason" to reason
    )

    private fun AttendanceRevision.toMap(): Map<String, Any> = mapOf(
        "changedAt" to changedAt,
        "sessionStatus" to sessionStatus,
        "entries" to entries.take(200).map { it.toMap() }
    )

    fun AttendanceSessionRecord.toCreateMap(): Map<String, Any> = mapOf(
        "recordId" to id.take(160),
        "date" to date.take(20),
        "group" to group.take(80),
        "sessionStatus" to sessionStatus,
        "entries" to entries.take(200).map { it.toMap() },
        "createdAtIso" to createdAt.take(40),
        "updatedAtIso" to updatedAt.take(40),
        "revisions" to revisions.take(100).map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun AttendanceSessionRecord.toUpdateMap(): Map<String, Any> = mapOf(
        "sessionStatus" to sessionStatus,
        "entries" to entries.take(200).map { it.toMap() },
        "updatedAtIso" to updatedAt.take(40),
        "revisions" to revisions.take(100).map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toAttendanceSessionRecord(): AttendanceSessionRecord? {
        val date = getString("date") ?: return null
        val group = getString("group") ?: return null
        val entries = mapList(get("entries")).map {
            AttendanceEntry(
                studentId = str(it, "studentId"),
                studentName = str(it, "studentName"),
                status = str(it, "status"),
                reason = str(it, "reason")
            )
        }
        val revisions = mapList(get("revisions")).map { revMap ->
            AttendanceRevision(
                changedAt = str(revMap, "changedAt"),
                sessionStatus = str(revMap, "sessionStatus", "completed"),
                entries = mapList(revMap["entries"]).map { e ->
                    AttendanceEntry(
                        studentId = str(e, "studentId"),
                        studentName = str(e, "studentName"),
                        status = str(e, "status"),
                        reason = str(e, "reason")
                    )
                }
            )
        }
        return AttendanceSessionRecord(
            id = recordIdOrDocId(),
            date = date,
            group = group,
            sessionStatus = getString("sessionStatus") ?: "completed",
            entries = entries,
            createdAt = getString("createdAtIso") ?: "",
            updatedAt = getString("updatedAtIso") ?: "",
            revisions = revisions
        )
    }

    // --- Charge ---
    fun ChargeRecord.toCreateMap(): Map<String, Any> = filterNonNull(
        mapOf(
            "recordId" to id.take(160),
            "studentId" to studentId.take(160),
            "studentName" to studentName.take(150),
            "kind" to kind.take(40),
            "label" to label.take(200),
            "amount" to amount,
            "periodStart" to periodStart.take(20),
            "dueDate" to dueDate.take(20),
            "graceUntil" to graceUntil.take(20),
            "level" to level?.take(40),
            "evidence" to evidence?.take(300),
            "createdAtIso" to createdAt.take(40),
            "cancelled" to cancelled,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun ChargeRecord.toUpdateMap(): Map<String, Any> = mapOf(
        "studentName" to studentName.take(150),
        "label" to label.take(200),
        "amount" to amount,
        "dueDate" to dueDate.take(20),
        "graceUntil" to graceUntil.take(20),
        "level" to (level?.take(40) ?: FieldValue.delete()),
        "evidence" to (evidence?.take(300) ?: FieldValue.delete()),
        "cancelled" to cancelled,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toChargeRecord(): ChargeRecord? {
        val studentId = getString("studentId") ?: return null
        val amount = getLong("amount")?.toInt() ?: return null
        return ChargeRecord(
            id = recordIdOrDocId(),
            studentId = studentId,
            studentName = getString("studentName") ?: "",
            kind = getString("kind") ?: "tuition",
            label = getString("label") ?: "",
            amount = amount,
            periodStart = getString("periodStart") ?: "",
            dueDate = getString("dueDate") ?: "",
            graceUntil = getString("graceUntil") ?: "",
            level = getString("level"),
            evidence = getString("evidence"),
            createdAt = getString("createdAtIso") ?: "",
            cancelled = getBoolean("cancelled") ?: false
        )
    }

    // --- Payment ---
    fun PaymentRecord.toCreateMap(): Map<String, Any> = filterNonNull(
        mapOf(
            "recordId" to id.take(160),
            "chargeId" to chargeId.take(160),
            "studentId" to studentId.take(160),
            "studentName" to studentName.take(150),
            "amount" to amount,
            "appliedAmount" to appliedAmount,
            "creditAmount" to creditAmount,
            "date" to date.take(20),
            "method" to method.take(60),
            "reference" to reference.take(120),
            "paperReceipt" to paperReceipt.take(60),
            "receivedAt" to receivedAt.take(40),
            "digitalReceiptNumber" to digitalReceiptNumber.take(40),
            "cancelled" to cancelled,
            "cancelledAt" to cancelledAt?.take(40),
            "cancellationReason" to cancellationReason?.take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun PaymentRecord.toCancelUpdateMap(): Map<String, Any> = mapOf(
        "cancelled" to true,
        "cancelledAt" to (cancelledAt?.take(40) ?: ""),
        "cancellationReason" to (cancellationReason?.take(300) ?: ""),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toPaymentRecord(): PaymentRecord? {
        val chargeId = getString("chargeId") ?: return null
        val studentId = getString("studentId") ?: return null
        val amount = getLong("amount")?.toInt() ?: return null
        val date = getString("date") ?: return null
        val method = getString("method") ?: return null
        return PaymentRecord(
            id = recordIdOrDocId(),
            chargeId = chargeId,
            studentId = studentId,
            studentName = getString("studentName") ?: "",
            amount = amount,
            appliedAmount = getLong("appliedAmount")?.toInt(),
            creditAmount = getLong("creditAmount")?.toInt(),
            date = date,
            method = method,
            reference = getString("reference") ?: "",
            paperReceipt = getString("paperReceipt") ?: "",
            receivedAt = getString("receivedAt") ?: "",
            digitalReceiptNumber = getString("digitalReceiptNumber") ?: "",
            cancelled = getBoolean("cancelled") ?: false,
            cancelledAt = getString("cancelledAt"),
            cancellationReason = getString("cancellationReason")
        )
    }

    // --- Refund ---
    fun RefundRecord.toCreateMap(): Map<String, Any> = filterNonNull(
        mapOf(
            "recordId" to id.take(160),
            "paymentId" to paymentId.take(160),
            "creditId" to creditId?.take(160),
            "chargeId" to chargeId?.take(160),
            "studentId" to studentId?.take(160),
            "studentName" to studentName.take(150),
            "amount" to amount,
            "creditAmount" to creditAmount,
            "chargeAmount" to chargeAmount,
            "date" to date.take(20),
            "method" to method?.take(60),
            "reference" to reference.take(120),
            "reason" to reason?.take(300),
            "createdAtIso" to createdAt.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun DocumentSnapshot.toRefundRecord(): RefundRecord? {
        val paymentId = getString("paymentId") ?: return null
        val amount = getLong("amount")?.toInt() ?: return null
        val date = getString("date") ?: return null
        return RefundRecord(
            id = recordIdOrDocId(),
            paymentId = paymentId,
            creditId = getString("creditId"),
            chargeId = getString("chargeId"),
            studentId = getString("studentId"),
            studentName = getString("studentName") ?: "",
            amount = amount,
            creditAmount = getLong("creditAmount")?.toInt(),
            chargeAmount = getLong("chargeAmount")?.toInt(),
            date = date,
            method = getString("method"),
            reference = getString("reference") ?: "",
            reason = getString("reason"),
            createdAt = getString("createdAtIso") ?: ""
        )
    }

    // --- Credit ---
    fun CreditRecord.toCreateMap(): Map<String, Any> = mapOf(
        "recordId" to id.take(160),
        "paymentId" to paymentId.take(160),
        "studentId" to studentId.take(160),
        "studentName" to studentName.take(150),
        "amount" to amount,
        "createdAtIso" to createdAt.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toCreditRecord(): CreditRecord? {
        val paymentId = getString("paymentId") ?: return null
        val studentId = getString("studentId") ?: return null
        val amount = getLong("amount")?.toInt() ?: return null
        return CreditRecord(
            id = recordIdOrDocId(),
            paymentId = paymentId,
            studentId = studentId,
            studentName = getString("studentName") ?: "",
            amount = amount,
            createdAt = getString("createdAtIso") ?: ""
        )
    }

    // --- CreditApplication ---
    fun CreditApplicationRecord.toCreateMap(): Map<String, Any> = mapOf(
        "recordId" to id.take(160),
        "creditId" to creditId.take(160),
        "studentId" to studentId.take(160),
        "chargeId" to chargeId.take(160),
        "amount" to amount,
        "appliedAt" to appliedAt.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toCreditApplicationRecord(): CreditApplicationRecord? {
        val creditId = getString("creditId") ?: return null
        val studentId = getString("studentId") ?: return null
        val chargeId = getString("chargeId") ?: return null
        val amount = getLong("amount")?.toInt() ?: return null
        return CreditApplicationRecord(
            id = recordIdOrDocId(),
            creditId = creditId,
            studentId = studentId,
            chargeId = chargeId,
            amount = amount,
            appliedAt = getString("appliedAt") ?: ""
        )
    }

    // --- Expense ---
    fun ExpenseRecord.toCreateMap(): Map<String, Any> = mapOf(
        "recordId" to id.take(160),
        "label" to label.take(200),
        "category" to category.take(100),
        "amount" to amount,
        "date" to date.take(20),
        "method" to method.take(60),
        "reference" to reference.take(120),
        "evidence" to evidence.take(300),
        "createdAtIso" to createdAt.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toExpenseRecord(): ExpenseRecord? {
        val amount = getLong("amount")?.toInt() ?: return null
        val date = getString("date") ?: return null
        return ExpenseRecord(
            id = recordIdOrDocId(),
            label = getString("label") ?: "",
            category = getString("category") ?: "",
            amount = amount,
            date = date,
            method = getString("method") ?: "",
            reference = getString("reference") ?: "",
            evidence = getString("evidence") ?: "",
            createdAt = getString("createdAtIso") ?: ""
        )
    }

    // --- Inflow ---
    fun InflowRecord.toCreateMap(): Map<String, Any> = mapOf(
        "recordId" to id.take(160),
        "label" to label.take(200),
        "amount" to amount,
        "date" to date.take(20),
        "source" to source.take(120),
        "createdAtIso" to createdAt.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toInflowRecord(): InflowRecord? {
        val amount = getLong("amount")?.toInt() ?: return null
        val date = getString("date") ?: return null
        return InflowRecord(
            id = recordIdOrDocId(),
            label = getString("label") ?: "",
            amount = amount,
            date = date,
            source = getString("source") ?: "",
            createdAt = getString("createdAtIso") ?: ""
        )
    }

    // --- Prospect ---
    fun ProspectRecord.toCreateMap(): Map<String, Any> = filterNonNull(
        mapOf(
            "recordId" to id.take(160),
            "name" to name.take(150),
            "phone" to phone.take(60),
            "level" to level.take(40),
            "group" to group.take(80),
            "status" to status.take(40),
            "createdAtIso" to createdAt.take(40),
            "updatedAtIso" to updatedAt.take(40),
            "convertedStudentId" to convertedStudentId?.take(160),
            "notesSummary" to notesSummary.take(500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun ProspectRecord.toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.take(150),
        "phone" to phone.take(60),
        "level" to level.take(40),
        "group" to group.take(80),
        "status" to status.take(40),
        "updatedAtIso" to updatedAt.take(40),
        "convertedStudentId" to (convertedStudentId?.take(160) ?: FieldValue.delete()),
        "notesSummary" to notesSummary.take(500),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toProspectRecord(): ProspectRecord? {
        val name = getString("name") ?: return null
        return ProspectRecord(
            id = recordIdOrDocId(),
            name = name,
            phone = getString("phone") ?: "",
            level = getString("level") ?: "",
            group = getString("group") ?: "",
            status = getString("status") ?: "À contacter",
            createdAt = getString("createdAtIso") ?: "",
            updatedAt = getString("updatedAtIso") ?: "",
            convertedStudentId = getString("convertedStudentId"),
            notesSummary = getString("notesSummary") ?: ""
        )
    }

    // --- ProspectNote ---
    fun ProspectNoteRecord.toCreateMap(): Map<String, Any> = mapOf(
        "recordId" to id.take(160),
        "prospectId" to prospectId.take(160),
        "note" to note.take(1000),
        "createdAtIso" to createdAt.take(40),
        "actor" to actor.take(120),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toProspectNoteRecord(): ProspectNoteRecord? {
        val prospectId = getString("prospectId") ?: return null
        val note = getString("note") ?: return null
        return ProspectNoteRecord(
            id = recordIdOrDocId(),
            prospectId = prospectId,
            note = note,
            createdAt = getString("createdAtIso") ?: "",
            actor = getString("actor") ?: ""
        )
    }

    // --- BillingBaseline ---
    fun BillingBaselineRecord.toCreateMap(): Map<String, Any> = filterNonNull(
        mapOf(
            "recordId" to id.take(160),
            "studentId" to studentId.take(160),
            "studentName" to studentName.take(150),
            "anchorDate" to anchorDate.take(20),
            "firstBillPeriod" to firstBillPeriod.take(20),
            "level" to level.take(40),
            "registrationStatus" to registrationStatus,
            "openingBalance" to openingBalance,
            "evidence" to evidence?.take(300),
            "reconciledAt" to reconciledAt.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun DocumentSnapshot.toBillingBaselineRecord(): BillingBaselineRecord? {
        val studentId = getString("studentId") ?: return null
        val regStatus = getString("registrationStatus") ?: return null
        val openingBalance = getLong("openingBalance")?.toInt() ?: 0
        return BillingBaselineRecord(
            id = recordIdOrDocId(),
            studentId = studentId,
            studentName = getString("studentName") ?: "",
            anchorDate = getString("anchorDate") ?: "",
            firstBillPeriod = getString("firstBillPeriod") ?: "",
            level = getString("level") ?: "",
            registrationStatus = regStatus,
            openingBalance = openingBalance,
            evidence = getString("evidence"),
            reconciledAt = getString("reconciledAt") ?: ""
        )
    }

    // --- GroupAssignment ---
    fun GroupAssignmentRecord.toCreateMap(): Map<String, Any> = mapOf(
        "recordId" to id.take(160),
        "studentId" to studentId.take(160),
        "studentName" to studentName.take(150),
        "groupCode" to groupCode.take(80),
        "effectiveFrom" to effectiveFrom.take(20),
        "reason" to reason.take(300),
        "recordedAt" to recordedAt.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toGroupAssignmentRecord(): GroupAssignmentRecord? {
        val studentId = getString("studentId") ?: return null
        val groupCode = getString("groupCode") ?: return null
        return GroupAssignmentRecord(
            id = recordIdOrDocId(),
            studentId = studentId,
            studentName = getString("studentName") ?: "",
            groupCode = groupCode,
            effectiveFrom = getString("effectiveFrom") ?: "",
            reason = getString("reason") ?: "",
            recordedAt = getString("recordedAt") ?: ""
        )
    }

    // --- GroupConfig ---
    fun GroupConfigRecord.toCreateMap(): Map<String, Any> = mapOf(
        "recordId" to id.take(160),
        "code" to code.take(40),
        "legacyKeys" to legacyKeys.take(20),
        "label" to label.take(120),
        "scheduleDays" to scheduleDays.take(7),
        "scheduleText" to scheduleText.take(120),
        "hours" to hours.take(80),
        "teacherName" to teacherName.take(120),
        "capacity" to capacity.coerceAtLeast(1),
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun GroupConfigRecord.toUpdateMap(): Map<String, Any> = mapOf(
        "code" to code.take(40),
        "legacyKeys" to legacyKeys.take(20),
        "label" to label.take(120),
        "scheduleDays" to scheduleDays.take(7),
        "scheduleText" to scheduleText.take(120),
        "hours" to hours.take(80),
        "teacherName" to teacherName.take(120),
        "capacity" to capacity.coerceAtLeast(1),
        "active" to active,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toGroupConfigRecord(): GroupConfigRecord? {
        val code = getString("code") ?: return null
        val label = getString("label") ?: return null
        val legacyKeys = (get("legacyKeys") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val scheduleDays = (get("scheduleDays") as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
        return GroupConfigRecord(
            id = recordIdOrDocId(),
            code = code,
            legacyKeys = legacyKeys,
            label = label,
            scheduleDays = scheduleDays,
            scheduleText = getString("scheduleText") ?: "",
            hours = getString("hours") ?: "",
            teacherName = getString("teacherName") ?: "",
            capacity = (getLong("capacity") ?: 20L).toInt().coerceAtLeast(1),
            active = getBoolean("active") ?: true
        )
    }

    // --- CenterSettings (PIN remains device-local) ---
    fun CenterSettingsRecord.toCreateMap(): Map<String, Any> = mapOf(
        "recordId" to id.take(160),
        "centerName" to centerName.take(120),
        "centerSubtitle" to centerSubtitle.take(120),
        "phone" to phone.take(60),
        "receiptPrefix" to receiptPrefix.ifBlank { "REC" }.take(20),
        "registrationFee" to registrationFee.coerceAtLeast(0),
        "primaryMonthlyFee" to primaryMonthlyFee.coerceAtLeast(1),
        "collegeMonthlyFee" to collegeMonthlyFee.coerceAtLeast(1),
        "graceDays" to graceDays.coerceIn(0, 60),
        "nextReceiptSequence" to nextReceiptSequence.coerceAtLeast(10),
        "activeRole" to (activeRole.takeIf { it in setOf("admin", "finance", "teacher") } ?: "admin"),
        "activeActorName" to activeActorName.take(120),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun CenterSettingsRecord.toUpdateMap(): Map<String, Any> = mapOf(
        "centerName" to centerName.take(120),
        "centerSubtitle" to centerSubtitle.take(120),
        "phone" to phone.take(60),
        "receiptPrefix" to receiptPrefix.ifBlank { "REC" }.take(20),
        "registrationFee" to registrationFee.coerceAtLeast(0),
        "primaryMonthlyFee" to primaryMonthlyFee.coerceAtLeast(1),
        "collegeMonthlyFee" to collegeMonthlyFee.coerceAtLeast(1),
        "graceDays" to graceDays.coerceIn(0, 60),
        "nextReceiptSequence" to nextReceiptSequence.coerceAtLeast(10),
        "activeRole" to (activeRole.takeIf { it in setOf("admin", "finance", "teacher") } ?: "admin"),
        "activeActorName" to activeActorName.take(120),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toCenterSettingsRecord(
        localPinHash: String,
        localPinEnabled: Boolean
    ): CenterSettingsRecord? {
        val centerName = getString("centerName") ?: return null
        return CenterSettingsRecord(
            id = recordIdOrDocId(),
            centerName = centerName,
            centerSubtitle = getString("centerSubtitle") ?: "",
            phone = getString("phone") ?: "",
            receiptPrefix = getString("receiptPrefix") ?: "REC",
            registrationFee = (getLong("registrationFee") ?: 2000L).toInt(),
            primaryMonthlyFee = (getLong("primaryMonthlyFee") ?: 5000L).toInt(),
            collegeMonthlyFee = (getLong("collegeMonthlyFee") ?: 10000L).toInt(),
            graceDays = (getLong("graceDays") ?: 15L).toInt(),
            nextReceiptSequence = (getLong("nextReceiptSequence") ?: 10L).toInt(),
            pinHash = localPinHash,
            pinEnabled = localPinEnabled,
            activeRole = getString("activeRole") ?: "admin",
            activeActorName = getString("activeActorName") ?: "Direction"
        )
    }

    // --- AuditEvent ---
    fun AuditEventRecord.toCreateMap(): Map<String, Any> = filterNonNull(
        mapOf(
            "recordId" to id.take(160),
            "timestampIso" to timestamp.take(40),
            "actor" to actor.take(120),
            "role" to role.take(40),
            "action" to action.take(80),
            "entityType" to entityType.take(60),
            "entityId" to entityId.take(160),
            "summary" to summary.take(500),
            "beforeJson" to beforeJson?.take(10000),
            "afterJson" to afterJson?.take(10000),
            "reason" to reason.take(500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    fun DocumentSnapshot.toAuditEventRecord(): AuditEventRecord? {
        val ts = getString("timestampIso") ?: return null
        val action = getString("action") ?: return null
        return AuditEventRecord(
            id = recordIdOrDocId(),
            timestamp = ts,
            actor = getString("actor") ?: "",
            role = getString("role") ?: "admin",
            action = action,
            entityType = getString("entityType") ?: "",
            entityId = getString("entityId") ?: "",
            summary = getString("summary") ?: "",
            beforeJson = getString("beforeJson"),
            afterJson = getString("afterJson"),
            reason = getString("reason") ?: ""
        )
    }
}
