package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.toEntity
import com.example.data.local.toRecord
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
import com.example.data.model.FullBackupPayload
import com.example.data.model.GroupAssignmentRecord
import com.example.data.model.GroupConfigRecord
import com.example.data.model.InflowRecord
import com.example.data.model.LevelHistoryEntry
import com.example.data.model.OperationsLedger
import com.example.data.model.PaymentRecord
import com.example.data.model.ProspectNoteRecord
import com.example.data.model.ProspectRecord
import com.example.data.model.RefundRecord
import com.example.data.model.StudentRecord
import com.example.data.remote.CloudSyncManager
import com.example.domain.CapSavoirConstants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import java.util.UUID

class CapSavoirRepository(
    private val database: AppDatabase,
    private val cloudSync: CloudSyncManager? = null
) {

    private val studentDao = database.studentDao()
    private val attendanceDao = database.attendanceDao()
    private val operationsDao = database.operationsDao()
    private val settingsDao = database.settingsDao()

    val studentsFlow: Flow<List<StudentRecord>> = studentDao.observeAll().map { list ->
        list.map { it.toRecord() }
    }

    val attendanceFlow: Flow<List<AttendanceSessionRecord>> = attendanceDao.observeAll().map { list ->
        list.map { it.toRecord() }
    }

    val settingsFlow: Flow<CenterSettingsRecord> = settingsDao.observeSettings().map { entity ->
        entity?.toRecord() ?: CenterSettingsRecord()
    }

    val groupConfigsFlow: Flow<List<GroupConfigRecord>> = settingsDao.observeGroupConfigs().map { list ->
        if (list.isEmpty()) CapSavoirConstants.DEFAULT_GROUP_CONFIGS else list.map { it.toRecord() }
    }

    private val coreLedgerFlow: Flow<OperationsLedger> = combine(
        operationsDao.observeCharges(),
        operationsDao.observePayments(),
        operationsDao.observeRefunds(),
        operationsDao.observeCredits(),
        operationsDao.observeCreditApplications(),
        operationsDao.observeExpenses(),
        operationsDao.observeInflows(),
        operationsDao.observeProspects(),
        operationsDao.observeBillingBaselines()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        OperationsLedger(
            charges = (values[0] as List<com.example.data.local.ChargeEntity>).map { it.toRecord() },
            payments = (values[1] as List<com.example.data.local.PaymentEntity>).map { it.toRecord() },
            refunds = (values[2] as List<com.example.data.local.RefundEntity>).map { it.toRecord() },
            credits = (values[3] as List<com.example.data.local.CreditEntity>).map { it.toRecord() },
            creditApplications = (values[4] as List<com.example.data.local.CreditApplicationEntity>).map { it.toRecord() },
            expenses = (values[5] as List<com.example.data.local.ExpenseEntity>).map { it.toRecord() },
            inflows = (values[6] as List<com.example.data.local.InflowEntity>).map { it.toRecord() },
            prospects = (values[7] as List<com.example.data.local.ProspectEntity>).map { it.toRecord() },
            billingBaselines = (values[8] as List<com.example.data.local.BillingBaselineEntity>).map { it.toRecord() }
        )
    }

    val ledgerFlow: Flow<OperationsLedger> = combine(
        coreLedgerFlow,
        operationsDao.observeGroupAssignments(),
        operationsDao.observeProspectNotes(),
        operationsDao.observeAuditEvents()
    ) { core, assignments, notes, audits ->
        core.copy(
            groupAssignments = assignments.map { it.toRecord() },
            prospectNotes = notes.map { it.toRecord() },
            auditEvents = audits.map { it.toRecord() }
        )
    }

    suspend fun ensureDefaultsSeeded() {
        database.withTransaction {
            if (settingsDao.getSettingsOnce() == null) {
                settingsDao.upsertSettings(CenterSettingsRecord().toEntity())
            }
            if (settingsDao.getGroupConfigsOnce().isEmpty()) {
                settingsDao.upsertGroupConfigs(CapSavoirConstants.DEFAULT_GROUP_CONFIGS.map { it.toEntity() })
            }
        }
    }

    private suspend fun currentSettingsOrDefault(): CenterSettingsRecord {
        return settingsDao.getSettingsOnce()?.toRecord() ?: CenterSettingsRecord().also {
            settingsDao.upsertSettings(it.toEntity())
        }
    }

    private suspend fun currentGroupConfigsOrDefault(): List<GroupConfigRecord> {
        val existing = settingsDao.getGroupConfigsOnce().map { it.toRecord() }
        return if (existing.isEmpty()) {
            settingsDao.upsertGroupConfigs(CapSavoirConstants.DEFAULT_GROUP_CONFIGS.map { it.toEntity() })
            CapSavoirConstants.DEFAULT_GROUP_CONFIGS
        } else {
            existing
        }
    }

    private fun checkRole(settings: CenterSettingsRecord, allowed: Set<String>, actionName: String) {
        if (settings.activeRole !in allowed) {
            throw IllegalArgumentException(
                "Action refusée pour le rôle « ${CapSavoirConstants.roleLabel(settings.activeRole)} » : $actionName."
            )
        }
    }

    private suspend fun <T> runSyncedTransaction(
        block: suspend (enqueueCloud: (() -> Unit) -> Unit) -> T
    ): T {
        val tasks = mutableListOf<() -> Unit>()
        val result = database.withTransaction {
            block { task -> tasks.add(task) }
        }
        tasks.forEach { it() }
        return result
    }

    private suspend fun recordAudit(
        settings: CenterSettingsRecord,
        action: String,
        entityType: String,
        entityId: String,
        summary: String,
        beforeJson: String? = null,
        afterJson: String? = null,
        reason: String = ""
    ): AuditEventRecord {
        val event = AuditEventRecord(
            id = UUID.randomUUID().toString(),
            timestamp = CapSavoirConstants.nowIsoUtc(),
            actor = settings.activeActorName.ifBlank { "Direction" },
            role = settings.activeRole,
            action = action,
            entityType = entityType,
            entityId = entityId,
            summary = summary,
            beforeJson = beforeJson,
            afterJson = afterJson,
            reason = reason
        )
        operationsDao.upsertAuditEvent(event.toEntity())
        return event
    }

    suspend fun addStudent(
        name: String,
        level: String,
        parent: String,
        phone: String,
        group: String,
        startDate: String,
        registrationExempted: Boolean
    ): StudentRecord {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) throw IllegalArgumentException("Le nom complet de l'élève est obligatoire.")
        if (level.isBlank()) throw IllegalArgumentException("Le niveau scolaire est obligatoire.")
        if (group.isBlank()) throw IllegalArgumentException("Le groupe est obligatoire.")
        if (!CapSavoirConstants.isValidIsoDate(startDate)) throw IllegalArgumentException("La date de début est invalide.")

        return runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "création d'élève")
            val now = CapSavoirConstants.nowIsoUtc()
            val record = StudentRecord(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                level = level,
                parent = parent.trim(),
                phone = phone.trim(),
                group = group,
                startDate = startDate,
                createdAt = now,
                levelHistory = listOf(LevelHistoryEntry(level = level, effectiveFrom = startDate)),
                billingHistoryVerified = true,
                archived = false,
                archivedAt = null,
                registrationExempted = registrationExempted
            )
            studentDao.upsert(record.toEntity())
            val assignment = GroupAssignmentRecord(
                id = UUID.randomUUID().toString(),
                studentId = record.id,
                studentName = record.name,
                groupCode = record.group,
                effectiveFrom = startDate,
                reason = "Inscription initiale",
                recordedAt = now
            )
            operationsDao.upsertGroupAssignment(assignment.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = "CREATE_STUDENT",
                entityType = "student",
                entityId = record.id,
                summary = "Nouvel élève : ${record.name} (${record.level} · ${record.group})",
                afterJson = BackupValidator.json.encodeToString(record)
            )
            enqueue {
                cloudSync?.enqueueStudent(record)
                cloudSync?.enqueueGroupAssignment(assignment)
                cloudSync?.enqueueAuditEvent(audit)
            }
            record
        }
    }

    suspend fun updateStudent(
        id: String,
        name: String,
        level: String,
        parent: String,
        phone: String,
        group: String,
        groupChangeReason: String = ""
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) throw IllegalArgumentException("Le nom complet de l'élève est obligatoire.")
        if (level.isBlank()) throw IllegalArgumentException("Le niveau scolaire est obligatoire.")
        if (group.isBlank()) throw IllegalArgumentException("Le groupe est obligatoire.")

        return runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "modification d'élève")
            val existing = studentDao.getAllOnce().firstOrNull { it.id == id }?.toRecord() ?: return@runSyncedTransaction false
            val history = existing.levelHistory.ifEmpty {
                listOf(LevelHistoryEntry(level = existing.level, effectiveFrom = existing.startDate))
            }.toMutableList()

            val effectiveFrom = CapSavoirConstants.todayAbidjanDate()
            if (level != existing.level && history.none { it.effectiveFrom == effectiveFrom && it.level == level }) {
                history.add(LevelHistoryEntry(level = level, effectiveFrom = effectiveFrom))
            }

            val updated = existing.copy(
                name = cleanName,
                level = level,
                levelHistory = history,
                parent = parent.trim(),
                phone = phone.trim(),
                group = group
            )
            studentDao.upsert(updated.toEntity())

            val assignment = if (group != existing.group) {
                GroupAssignmentRecord(
                    id = UUID.randomUUID().toString(),
                    studentId = updated.id,
                    studentName = updated.name,
                    groupCode = group,
                    effectiveFrom = effectiveFrom,
                    reason = groupChangeReason.trim().ifBlank { "Changement de groupe (${existing.group} → $group)" },
                    recordedAt = CapSavoirConstants.nowIsoUtc()
                ).also { operationsDao.upsertGroupAssignment(it.toEntity()) }
            } else null

            val audit = recordAudit(
                settings = settings,
                action = "UPDATE_STUDENT",
                entityType = "student",
                entityId = updated.id,
                summary = "Mise à jour élève : ${updated.name} (${existing.level}/${existing.group} → ${updated.level}/${updated.group})",
                beforeJson = BackupValidator.json.encodeToString(existing),
                afterJson = BackupValidator.json.encodeToString(updated),
                reason = groupChangeReason.trim()
            )
            enqueue {
                cloudSync?.enqueueStudent(updated)
                assignment?.let { cloudSync?.enqueueGroupAssignment(it) }
                cloudSync?.enqueueAuditEvent(audit)
            }
            true
        }
    }

    suspend fun setStudentArchived(id: String, archived: Boolean) {
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "archivage d'élève")
            val existing = studentDao.getAllOnce().firstOrNull { it.id == id }?.toRecord() ?: return@runSyncedTransaction
            val updated = existing.copy(
                archived = archived,
                archivedAt = if (archived) CapSavoirConstants.nowIsoUtc() else null
            )
            studentDao.upsert(updated.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = if (archived) "ARCHIVE_STUDENT" else "RESTORE_STUDENT",
                entityType = "student",
                entityId = updated.id,
                summary = if (archived) "Élève archivé : ${updated.name}" else "Élève restauré : ${updated.name}"
            )
            enqueue {
                cloudSync?.enqueueStudent(updated)
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun saveAttendanceSession(
        date: String,
        group: String,
        sessionStatus: String,
        draftEntries: List<AttendanceEntry>
    ): String {
        if (date.isBlank() || group.isBlank()) {
            throw IllegalArgumentException("Choisis une date et un groupe.")
        }
        if (sessionStatus !in listOf("planned", "completed", "cancelled")) {
            throw IllegalArgumentException("Choisis l'état de la séance.")
        }
        if (sessionStatus == "completed" && (draftEntries.isEmpty() || draftEntries.any { it.status.isBlank() })) {
            throw IllegalArgumentException("Choisis un statut pour chaque élève.")
        }

        return runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            val groupConfigs = currentGroupConfigsOrDefault()
            if (!CapSavoirConstants.isScheduledGroupDay(group, date, groupConfigs)) {
                throw IllegalArgumentException("Enregistrement bloqué : cette date ne correspond pas aux jours prévus pour le groupe.")
            }

            val allStudents = studentDao.getAllOnce().map { it.toRecord() }
            val existing = attendanceDao.getAllOnce()
                .map { it.toRecord() }
                .firstOrNull { it.date == date && it.group == group }

            val previousEntries = existing?.entries ?: emptyList()
            val entriesById = LinkedHashMap<String, AttendanceEntry>()
            previousEntries.forEach { entriesById[it.studentId] = it }

            draftEntries.forEach { draft ->
                val student = allStudents.firstOrNull { it.id == draft.studentId }
                val previous = entriesById[draft.studentId]
                entriesById[draft.studentId] = AttendanceEntry(
                    studentId = draft.studentId,
                    studentName = student?.name ?: previous?.studentName ?: draft.studentName.ifBlank { "Élève inconnu" },
                    status = draft.status,
                    reason = draft.reason
                )
            }

            val now = CapSavoirConstants.nowIsoUtc()
            val finalEntries = if (sessionStatus == "completed") {
                entriesById.values.toList()
            } else {
                if (existing != null) previousEntries else emptyList()
            }

            val revisions = existing?.revisions?.toMutableList() ?: mutableListOf()
            if (existing != null) {
                val changed = existing.sessionStatus != sessionStatus || existing.entries != finalEntries
                if (changed) {
                    revisions.add(
                        AttendanceRevision(
                            changedAt = now,
                            sessionStatus = existing.sessionStatus,
                            entries = existing.entries
                        )
                    )
                }
            }

            val record = AttendanceSessionRecord(
                id = existing?.id ?: UUID.randomUUID().toString(),
                date = date,
                group = group,
                sessionStatus = sessionStatus,
                entries = finalEntries,
                createdAt = existing?.createdAt?.ifBlank { now } ?: now,
                updatedAt = now,
                revisions = revisions
            )
            attendanceDao.upsert(record.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = if (existing == null) "CREATE_ATTENDANCE" else "UPDATE_ATTENDANCE",
                entityType = "attendance",
                entityId = record.id,
                summary = "Séance ${record.group} du ${CapSavoirConstants.formatDate(record.date)} (${CapSavoirConstants.sessionStatusLabel(record.sessionStatus)})"
            )
            enqueue {
                cloudSync?.enqueueAttendanceSession(record)
                cloudSync?.enqueueAuditEvent(audit)
            }
            if (sessionStatus == "completed") {
                "Présences enregistrées avec succès."
            } else {
                "État de la séance enregistré avec succès."
            }
        }
    }

    private suspend fun readLedgerSnapshot(): OperationsLedger {
        return OperationsLedger(
            charges = operationsDao.getChargesOnce().map { it.toRecord() },
            payments = operationsDao.getPaymentsOnce().map { it.toRecord() },
            refunds = operationsDao.getRefundsOnce().map { it.toRecord() },
            credits = operationsDao.getCreditsOnce().map { it.toRecord() },
            creditApplications = operationsDao.getCreditApplicationsOnce().map { it.toRecord() },
            expenses = operationsDao.getExpensesOnce().map { it.toRecord() },
            inflows = operationsDao.getInflowsOnce().map { it.toRecord() },
            prospects = operationsDao.getProspectsOnce().map { it.toRecord() },
            billingBaselines = operationsDao.getBillingBaselinesOnce().map { it.toRecord() },
            groupAssignments = operationsDao.getGroupAssignmentsOnce().map { it.toRecord() },
            prospectNotes = operationsDao.getProspectNotesOnce().map { it.toRecord() },
            auditEvents = operationsDao.getAuditEventsOnce().map { it.toRecord() }
        )
    }

    suspend fun prepareCharges(): String {
        return runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "préparation des échéances")
            val students = studentDao.getAllOnce().map { it.toRecord() }.filter { !it.archived }
            val existingCharges = operationsDao.getChargesOnce().map { it.toRecord() }.toMutableList()
            val baselines = operationsDao.getBillingBaselinesOnce().map { it.toRecord() }
            val today = CapSavoirConstants.todayAbidjanDate()
            val createdAt = CapSavoirConstants.nowIsoUtc()
            val newCharges = mutableListOf<ChargeRecord>()
            var skippedUnverified = 0

            for (student in students) {
                if (!CapSavoirConstants.isValidIsoDate(student.startDate)) continue
                val baseline = if (student.billingHistoryVerified) null
                else baselines.firstOrNull { it.studentId == student.id }

                if (!student.billingHistoryVerified && baseline == null) {
                    skippedUnverified++
                    continue
                }

                fun levelAt(date: String): String {
                    if (baseline != null) {
                        val changes = student.levelHistory
                            .filter { it.effectiveFrom >= baseline.firstBillPeriod && it.effectiveFrom <= date }
                            .sortedBy { it.effectiveFrom }
                        return changes.lastOrNull()?.level?.ifBlank { baseline.level } ?: baseline.level
                    }
                    val history = student.levelHistory.ifEmpty {
                        listOf(LevelHistoryEntry(level = student.level, effectiveFrom = student.startDate))
                    }.sortedBy { it.effectiveFrom }
                    return history.filter { it.effectiveFrom <= date }.lastOrNull()?.level?.ifBlank { student.level }
                        ?: student.level
                }

                if (baseline == null && !student.registrationExempted &&
                    existingCharges.none { it.studentId == student.id && it.kind == "registration" && !it.cancelled }
                ) {
                    val regCharge = ChargeRecord(
                        id = "${student.id}:registration",
                        studentId = student.id,
                        studentName = student.name,
                        kind = "registration",
                        label = "Frais d'inscription",
                        amount = settings.registrationFee,
                        periodStart = student.startDate,
                        dueDate = student.startDate,
                        graceUntil = CapSavoirConstants.addCalendarDays(student.startDate, settings.graceDays),
                        createdAt = createdAt
                    )
                    existingCharges.add(regCharge)
                    newCharges.add(regCharge)
                }

                for (offset in 0 until 600) {
                    val periodStart = CapSavoirConstants.cycleStart(student.startDate, offset)
                    if (periodStart > today) break
                    if (baseline != null && periodStart < baseline.firstBillPeriod) continue
                    val id = "${student.id}:tuition:$periodStart"
                    if (existingCharges.none { it.id == id }) {
                        val level = levelAt(periodStart)
                        val monthlyFee = CapSavoirConstants.feeForLevel(level, settings) ?: continue
                        val tuitionCharge = ChargeRecord(
                            id = id,
                            studentId = student.id,
                            studentName = student.name,
                            kind = "tuition",
                            label = "Scolarité ${periodStart.take(7)}",
                            amount = monthlyFee,
                            periodStart = periodStart,
                            dueDate = periodStart,
                            graceUntil = CapSavoirConstants.addCalendarDays(periodStart, settings.graceDays),
                            level = level,
                            createdAt = createdAt
                        )
                        existingCharges.add(tuitionCharge)
                        newCharges.add(tuitionCharge)
                    }
                }
            }

            if (newCharges.isNotEmpty()) {
                operationsDao.upsertCharges(newCharges.map { it.toEntity() })
                val audit = recordAudit(
                    settings = settings,
                    action = "PREPARE_CHARGES",
                    entityType = "charge",
                    entityId = "batch",
                    summary = "${newCharges.size} échéance(s) préparée(s) selon les tarifs paramétrés."
                )
                enqueue {
                    cloudSync?.enqueueCharges(newCharges)
                    cloudSync?.enqueueAuditEvent(audit)
                }
            }
            val skippedNote = if (skippedUnverified > 0) {
                " $skippedUnverified ancien(s) élève(s) ignoré(s) : historique tarifaire à vérifier avant facturation."
            } else ""
            "Échéances préparées (${newCharges.size} créée(s)) et écriture vérifiée. Les tarifs restent figés.$skippedNote"
        }
    }

    suspend fun recordPayment(
        studentId: String,
        chargeId: String,
        amountText: String,
        date: String,
        method: String,
        reference: String,
        paperReceipt: String,
        receiptVerified: Boolean
    ) {
        val amount = parsePositiveAmount(amountText)
        CapSavoirConstants.validateOperationDate(date)
        if (method.isBlank()) throw IllegalArgumentException("Choisis un moyen de paiement.")

        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "enregistrement d'un paiement")

            val student = studentDao.getAllOnce().map { it.toRecord() }
                .firstOrNull { it.id == studentId && !it.archived }
                ?: throw IllegalArgumentException("Élève actif introuvable; paiement non enregistré.")

            val ledger = readLedgerSnapshot()
            val charge = ledger.charges.firstOrNull { it.id == chargeId && it.studentId == student.id && !it.cancelled }
                ?: throw IllegalArgumentException("Échéance introuvable. Prépare les échéances avant de saisir le paiement.")

            val balance = BackupValidator.chargeBalance(ledger, charge)
            val isMobile = method in CapSavoirConstants.MOBILE_MONEY_METHODS
            val cleanRef = reference.trim()
            if (isMobile && cleanRef.isEmpty()) {
                throw IllegalArgumentException("La référence opérateur est obligatoire pour un paiement mobile.")
            }
            if (isMobile && ledger.payments.any { !it.cancelled && it.method == method && it.reference.equals(cleanRef, ignoreCase = true) }) {
                throw IllegalArgumentException("Cette référence de paiement existe déjà.")
            }
            if (!isMobile && ledger.payments.any {
                    !it.cancelled && it.studentId == student.id && it.amount == amount && it.date == date && it.method == method
                }
            ) {
                throw IllegalArgumentException("Un encaissement identique existe déjà. Vérifie le cahier avant toute nouvelle saisie.")
            }

            val cleanReceipt = paperReceipt.trim()
            if (cleanReceipt.isNotEmpty() && !receiptVerified) {
                throw IllegalArgumentException("Confirme d'abord la vérification du numéro dans le cahier physique.")
            }
            if (cleanReceipt.isNotEmpty() && ledger.payments.any { it.paperReceipt == cleanReceipt }) {
                throw IllegalArgumentException("Ce numéro de reçu est déjà enregistré.")
            }
            if (cleanReceipt == "009" && !(student.name == "Kuya Marie Imelda" && amount == 5000 && date == "2026-10-29")) {
                throw IllegalArgumentException("Le reçu 009 est réservé au paiement historique identifié.")
            }

            val seqNumber = maxOf(10, settings.nextReceiptSequence)
            val digitalNumber = CapSavoirConstants.formatReceiptNumber(seqNumber)

            val appliedAmount = minOf(amount, balance)
            val creditAmount = amount - appliedAmount
            val now = CapSavoirConstants.nowIsoUtc()
            val payment = PaymentRecord(
                id = UUID.randomUUID().toString(),
                chargeId = charge.id,
                studentId = student.id,
                studentName = student.name,
                amount = amount,
                appliedAmount = appliedAmount,
                creditAmount = creditAmount,
                date = date,
                method = method,
                reference = cleanRef,
                paperReceipt = cleanReceipt,
                receivedAt = now,
                digitalReceiptNumber = digitalNumber,
                cancelled = false
            )
            val updatedSettings = settings.copy(nextReceiptSequence = seqNumber + 1)
            operationsDao.upsertPayment(payment.toEntity())
            settingsDao.upsertSettings(updatedSettings.toEntity())

            val credit = if (creditAmount > 0) {
                CreditRecord(
                    id = UUID.randomUUID().toString(),
                    paymentId = payment.id,
                    studentId = student.id,
                    studentName = student.name,
                    amount = creditAmount,
                    createdAt = now
                ).also { operationsDao.upsertCredit(it.toEntity()) }
            } else null

            val audit = recordAudit(
                settings = settings,
                action = "RECORD_PAYMENT",
                entityType = "payment",
                entityId = payment.id,
                summary = "Paiement ${settings.receiptPrefix}-$digitalNumber : ${student.name} · ${CapSavoirConstants.formatMoney(amount)} ($method)",
                afterJson = BackupValidator.json.encodeToString(payment)
            )
            enqueue {
                cloudSync?.enqueuePayment(payment)
                cloudSync?.enqueueCenterSettings(updatedSettings)
                credit?.let { cloudSync?.enqueueCredit(it) }
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun cancelPaymentCompensatory(paymentId: String, reason: String) {
        val cleanReason = reason.trim()
        if (cleanReason.isEmpty()) {
            throw IllegalArgumentException("Le motif d'annulation est obligatoire pour la traçabilité.")
        }
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "annulation compensatoire d'un paiement")
            val ledger = readLedgerSnapshot()
            val payment = ledger.payments.firstOrNull { it.id == paymentId }
                ?: throw IllegalArgumentException("Paiement introuvable.")
            if (payment.cancelled) {
                throw IllegalArgumentException("Ce paiement est déjà annulé.")
            }
            if (ledger.refunds.any { it.paymentId == payment.id }) {
                throw IllegalArgumentException("Impossible d'annuler ce paiement car un remboursement lui est déjà rattaché.")
            }
            val relatedCredits = ledger.credits.filter { it.paymentId == payment.id }
            if (relatedCredits.any { c -> ledger.creditApplications.any { it.creditId == c.id } }) {
                throw IllegalArgumentException("Impossible d'annuler ce paiement car son avoir a déjà été imputé sur une échéance.")
            }

            val now = CapSavoirConstants.nowIsoUtc()
            val cancelled = payment.copy(
                cancelled = true,
                cancelledAt = now,
                cancellationReason = cleanReason
            )
            operationsDao.upsertPayment(cancelled.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = "CANCEL_PAYMENT",
                entityType = "payment",
                entityId = payment.id,
                summary = "Annulation compensatoire du paiement de ${payment.studentName} (${CapSavoirConstants.formatMoney(payment.amount)})",
                beforeJson = BackupValidator.json.encodeToString(payment),
                afterJson = BackupValidator.json.encodeToString(cancelled),
                reason = cleanReason
            )
            enqueue {
                cloudSync?.enqueuePayment(cancelled)
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun recordRefund(
        paymentId: String,
        amountText: String,
        date: String,
        method: String,
        reference: String,
        reason: String
    ) {
        val amount = parsePositiveAmount(amountText)
        CapSavoirConstants.validateOperationDate(date)
        if (method.isBlank()) throw IllegalArgumentException("Choisis un moyen de remboursement.")
        val cleanReason = reason.trim()
        if (cleanReason.isEmpty()) throw IllegalArgumentException("Le motif du remboursement est obligatoire.")

        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "enregistrement d'un remboursement")
            val ledger = readLedgerSnapshot()
            val payment = ledger.payments.firstOrNull { it.id == paymentId && !it.cancelled }
                ?: throw IllegalArgumentException("Paiement actif introuvable.")
            val refunded = ledger.refunds.filter { it.paymentId == payment.id }.sumOf { it.amount }
            if (amount > payment.amount - refunded) {
                throw IllegalArgumentException("Le remboursement dépasse le montant disponible de ce paiement.")
            }
            val isMobile = method in CapSavoirConstants.MOBILE_MONEY_METHODS
            val cleanRef = reference.trim()
            if (isMobile && cleanRef.isEmpty()) {
                throw IllegalArgumentException("La référence opérateur est obligatoire pour un remboursement mobile.")
            }
            if (isMobile && ledger.refunds.any { it.method == method && it.reference.equals(cleanRef, ignoreCase = true) }) {
                throw IllegalArgumentException("Cette référence de remboursement existe déjà.")
            }
            if (ledger.refunds.any {
                    it.paymentId == payment.id && it.amount == amount && it.date == date && it.reason == cleanReason
                }
            ) {
                throw IllegalArgumentException("Un remboursement identique est déjà enregistré.")
            }

            val credit = ledger.credits.firstOrNull { it.paymentId == payment.id }
            val creditRefunded = if (credit != null) {
                ledger.refunds.filter { it.creditId == credit.id }.sumOf { it.creditAmount ?: it.amount }
            } else 0
            val creditApplied = if (credit != null) {
                ledger.creditApplications.filter { it.creditId == credit.id }.sumOf { it.amount }
            } else 0
            val refundableCredit = maxOf(0, (payment.creditAmount ?: 0) - creditRefunded - creditApplied)
            val creditAmount = minOf(amount, refundableCredit)
            val chargeAmount = amount - creditAmount
            val chargeRefunded = ledger.refunds
                .filter { it.paymentId == payment.id }
                .sumOf { it.chargeAmount ?: if (it.creditAmount == null) it.amount else 0 }
            val appliedAmount = payment.appliedAmount ?: payment.amount
            if (chargeAmount > appliedAmount - chargeRefunded) {
                throw IllegalArgumentException("Le remboursement dépasse le solde disponible du paiement.")
            }

            val refund = RefundRecord(
                id = UUID.randomUUID().toString(),
                paymentId = payment.id,
                creditId = credit?.id,
                chargeId = payment.chargeId,
                studentId = payment.studentId,
                studentName = payment.studentName,
                amount = amount,
                creditAmount = creditAmount,
                chargeAmount = chargeAmount,
                date = date,
                method = method,
                reference = cleanRef,
                reason = cleanReason,
                createdAt = CapSavoirConstants.nowIsoUtc()
            )
            operationsDao.upsertRefund(refund.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = "RECORD_REFUND",
                entityType = "refund",
                entityId = refund.id,
                summary = "Remboursement : ${payment.studentName} · ${CapSavoirConstants.formatMoney(amount)}",
                afterJson = BackupValidator.json.encodeToString(refund),
                reason = cleanReason
            )
            enqueue {
                cloudSync?.enqueueRefund(refund)
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun applyCredit(creditId: String, chargeId: String, amountText: String) {
        val amount = parsePositiveAmount(amountText)
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "application d'un crédit")
            val ledger = readLedgerSnapshot()
            val credit = ledger.credits.firstOrNull { it.id == creditId }
            val charge = ledger.charges.firstOrNull { it.id == chargeId && !it.cancelled }
            if (credit == null || charge == null || credit.studentId != charge.studentId) {
                throw IllegalArgumentException("Le crédit et l'échéance doivent appartenir au même élève.")
            }
            if (amount > BackupValidator.creditBalance(ledger, credit)) {
                throw IllegalArgumentException("Le montant dépasse le crédit encore disponible.")
            }
            if (amount > BackupValidator.chargeBalance(ledger, charge)) {
                throw IllegalArgumentException("Le montant dépasse le solde de l'échéance.")
            }
            val app = CreditApplicationRecord(
                id = UUID.randomUUID().toString(),
                creditId = credit.id,
                studentId = credit.studentId,
                chargeId = charge.id,
                amount = amount,
                appliedAt = CapSavoirConstants.nowIsoUtc()
            )
            operationsDao.upsertCreditApplication(app.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = "APPLY_CREDIT",
                entityType = "credit_application",
                entityId = app.id,
                summary = "Avoir appliqué : ${credit.studentName} · ${CapSavoirConstants.formatMoney(amount)} sur ${charge.label}"
            )
            enqueue {
                cloudSync?.enqueueCreditApplication(app)
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun recordExpense(
        label: String,
        category: String,
        amountText: String,
        date: String,
        method: String
    ) {
        val cleanLabel = label.trim()
        val cleanCategory = category.trim()
        val cleanMethod = method.trim()
        if (cleanLabel.isEmpty() || cleanCategory.isEmpty() || cleanMethod.isEmpty()) {
            throw IllegalArgumentException("Renseigne le libellé, la catégorie et le moyen de paiement.")
        }
        val amount = parsePositiveAmount(amountText)
        CapSavoirConstants.validateOperationDate(date)

        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "enregistrement d'une dépense")
            val existing = operationsDao.getExpensesOnce().map { it.toRecord() }
            if (existing.any {
                    it.label == cleanLabel && it.amount == amount && it.date == date && it.method == cleanMethod
                }
            ) {
                throw IllegalArgumentException("Une dépense identique est déjà enregistrée.")
            }
            val expense = ExpenseRecord(
                id = UUID.randomUUID().toString(),
                label = cleanLabel,
                category = cleanCategory,
                amount = amount,
                date = date,
                method = cleanMethod,
                createdAt = CapSavoirConstants.nowIsoUtc()
            )
            operationsDao.upsertExpense(expense.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = "RECORD_EXPENSE",
                entityType = "expense",
                entityId = expense.id,
                summary = "Dépense : $cleanLabel ($cleanCategory) · ${CapSavoirConstants.formatMoney(amount)}"
            )
            enqueue {
                cloudSync?.enqueueExpense(expense)
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun recordInflow(
        label: String,
        amountText: String,
        date: String,
        source: String
    ) {
        val cleanLabel = label.trim()
        val cleanSource = source.trim()
        if (cleanLabel.isEmpty() || cleanSource.isEmpty()) {
            throw IllegalArgumentException("Renseigne le libellé et l'origine de l'entrée.")
        }
        val amount = parsePositiveAmount(amountText)
        CapSavoirConstants.validateOperationDate(date)

        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "enregistrement d'une entrée")
            val existing = operationsDao.getInflowsOnce().map { it.toRecord() }
            if (existing.any {
                    it.label == cleanLabel && it.amount == amount && it.date == date && it.source == cleanSource
                }
            ) {
                throw IllegalArgumentException("Une autre entrée identique est déjà enregistrée.")
            }
            val inflow = InflowRecord(
                id = UUID.randomUUID().toString(),
                label = cleanLabel,
                amount = amount,
                date = date,
                source = cleanSource,
                createdAt = CapSavoirConstants.nowIsoUtc()
            )
            operationsDao.upsertInflow(inflow.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = "RECORD_INFLOW",
                entityType = "inflow",
                entityId = inflow.id,
                summary = "Autre entrée : $cleanLabel ($cleanSource) · ${CapSavoirConstants.formatMoney(amount)}"
            )
            enqueue {
                cloudSync?.enqueueInflow(inflow)
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun addProspect(
        name: String,
        phone: String,
        level: String,
        group: String,
        status: String,
        initialNote: String = ""
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) throw IllegalArgumentException("Le nom du prospect est obligatoire.")
        if (level.isBlank()) throw IllegalArgumentException("Le niveau souhaité est obligatoire.")
        if (group.isBlank()) throw IllegalArgumentException("Le groupe souhaité est obligatoire.")

        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            val now = CapSavoirConstants.nowIsoUtc()
            val cleanNote = initialNote.trim()
            val prospect = ProspectRecord(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                phone = phone.trim(),
                level = level,
                group = group,
                status = status.ifBlank { "À contacter" },
                createdAt = now,
                updatedAt = now,
                notesSummary = cleanNote
            )
            operationsDao.upsertProspect(prospect.toEntity())
            val noteRecord = if (cleanNote.isNotEmpty()) {
                ProspectNoteRecord(
                    id = UUID.randomUUID().toString(),
                    prospectId = prospect.id,
                    note = cleanNote,
                    createdAt = now,
                    actor = settings.activeActorName
                ).also { operationsDao.upsertProspectNote(it.toEntity()) }
            } else null
            val audit = recordAudit(
                settings = settings,
                action = "CREATE_PROSPECT",
                entityType = "prospect",
                entityId = prospect.id,
                summary = "Nouveau prospect : ${prospect.name} (${prospect.level} · ${prospect.group})"
            )
            enqueue {
                cloudSync?.enqueueProspect(prospect)
                noteRecord?.let { cloudSync?.enqueueProspectNote(it) }
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun updateProspect(
        prospectId: String,
        name: String,
        phone: String,
        level: String,
        group: String,
        status: String
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) throw IllegalArgumentException("Le nom du prospect est obligatoire.")
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            val existing = operationsDao.getProspectsOnce().firstOrNull { it.id == prospectId }?.toRecord()
                ?: throw IllegalArgumentException("Prospect introuvable.")
            val updated = existing.copy(
                name = cleanName,
                phone = phone.trim(),
                level = level.ifBlank { existing.level },
                group = group.ifBlank { existing.group },
                status = status.ifBlank { existing.status },
                updatedAt = CapSavoirConstants.nowIsoUtc()
            )
            operationsDao.upsertProspect(updated.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = "UPDATE_PROSPECT",
                entityType = "prospect",
                entityId = updated.id,
                summary = "Mise à jour prospect : ${updated.name} → ${updated.status}"
            )
            enqueue {
                cloudSync?.enqueueProspect(updated)
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun addProspectNote(prospectId: String, noteText: String) {
        val cleanNote = noteText.trim()
        if (cleanNote.isEmpty()) throw IllegalArgumentException("Saisis le contenu de la note de suivi.")
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            val existing = operationsDao.getProspectsOnce().firstOrNull { it.id == prospectId }?.toRecord()
                ?: throw IllegalArgumentException("Prospect introuvable.")
            val now = CapSavoirConstants.nowIsoUtc()
            val noteRecord = ProspectNoteRecord(
                id = UUID.randomUUID().toString(),
                prospectId = prospectId,
                note = cleanNote,
                createdAt = now,
                actor = settings.activeActorName
            )
            operationsDao.upsertProspectNote(noteRecord.toEntity())
            val updatedProspect = existing.copy(notesSummary = cleanNote, updatedAt = now)
            operationsDao.upsertProspect(updatedProspect.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = "ADD_PROSPECT_NOTE",
                entityType = "prospect",
                entityId = prospectId,
                summary = "Note ajoutée sur le prospect ${existing.name}"
            )
            enqueue {
                cloudSync?.enqueueProspectNote(noteRecord)
                cloudSync?.enqueueProspect(updatedProspect)
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun convertProspectToStudent(
        prospectId: String,
        parent: String,
        startDate: String,
        registrationExempted: Boolean
    ): StudentRecord {
        if (!CapSavoirConstants.isValidIsoDate(startDate)) {
            throw IllegalArgumentException("La date de début est invalide.")
        }
        return runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "conversion de prospect en élève")
            val prospect = operationsDao.getProspectsOnce().firstOrNull { it.id == prospectId }?.toRecord()
                ?: throw IllegalArgumentException("Prospect introuvable.")
            if (!prospect.convertedStudentId.isNullOrBlank()) {
                throw IllegalArgumentException("Ce prospect a déjà été converti en élève.")
            }
            val now = CapSavoirConstants.nowIsoUtc()
            val student = StudentRecord(
                id = UUID.randomUUID().toString(),
                name = prospect.name,
                level = prospect.level.ifBlank { "CM2" },
                parent = parent.trim(),
                phone = prospect.phone,
                group = prospect.group.ifBlank { "G1" },
                startDate = startDate,
                createdAt = now,
                levelHistory = listOf(LevelHistoryEntry(level = prospect.level.ifBlank { "CM2" }, effectiveFrom = startDate)),
                billingHistoryVerified = true,
                archived = false,
                archivedAt = null,
                registrationExempted = registrationExempted
            )
            studentDao.upsert(student.toEntity())
            val assignment = GroupAssignmentRecord(
                id = UUID.randomUUID().toString(),
                studentId = student.id,
                studentName = student.name,
                groupCode = student.group,
                effectiveFrom = startDate,
                reason = "Conversion depuis prospect",
                recordedAt = now
            )
            operationsDao.upsertGroupAssignment(assignment.toEntity())
            val updatedProspect = prospect.copy(
                status = "Inscrit",
                convertedStudentId = student.id,
                updatedAt = now
            )
            operationsDao.upsertProspect(updatedProspect.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = "CONVERT_PROSPECT",
                entityType = "prospect",
                entityId = prospect.id,
                summary = "Prospect converti en élève : ${student.name} (${student.level} · ${student.group})"
            )
            enqueue {
                cloudSync?.enqueueStudent(student)
                cloudSync?.enqueueGroupAssignment(assignment)
                cloudSync?.enqueueProspect(updatedProspect)
                cloudSync?.enqueueAuditEvent(audit)
            }
            student
        }
    }

    suspend fun reconcileLegacy(
        studentId: String,
        registrationStatus: String,
        openingBalanceAmount: Int,
        evidence: String,
        confirmed: Boolean
    ): String {
        if (!confirmed) throw IllegalArgumentException("Confirme le rapprochement avec les pièces du centre.")
        if (openingBalanceAmount < 0) throw IllegalArgumentException("Le solde d'ouverture doit être un montant entier positif ou nul.")
        val source = evidence.trim()
        if (source.isEmpty()) throw IllegalArgumentException("Indique la référence du cahier ou de la pièce vérifiée pour ce rapprochement.")
        if (registrationStatus !in listOf("paid", "due", "exempted")) {
            throw IllegalArgumentException("Indique l'état vérifié des frais d'inscription.")
        }

        return runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin", "finance"), "rapprochement des anciens élèves")
            val student = studentDao.getAllOnce().map { it.toRecord() }
                .firstOrNull { it.id == studentId && !it.archived }
                ?: throw IllegalArgumentException("Élève actif introuvable.")
            val baselines = operationsDao.getBillingBaselinesOnce().map { it.toRecord() }
            if (student.billingHistoryVerified || baselines.any { it.studentId == studentId }) {
                throw IllegalArgumentException("Cet élève a déjà un historique tarifaire vérifié.")
            }

            val today = CapSavoirConstants.todayAbidjanDate()
            val firstBillPeriod = CapSavoirConstants.nextCycleOnOrAfter(student.startDate, today)
            val id = UUID.randomUUID().toString()
            val now = CapSavoirConstants.nowIsoUtc()

            val baseline = BillingBaselineRecord(
                id = id,
                studentId = studentId,
                studentName = student.name,
                anchorDate = student.startDate,
                firstBillPeriod = firstBillPeriod,
                level = student.level,
                registrationStatus = registrationStatus,
                openingBalance = openingBalanceAmount,
                evidence = source,
                reconciledAt = now
            )
            operationsDao.upsertBillingBaseline(baseline.toEntity())

            val regCharge = if (registrationStatus == "due") {
                ChargeRecord(
                    id = "$id:registration",
                    studentId = studentId,
                    studentName = student.name,
                    kind = "registration",
                    label = "Frais d'inscription — rapprochement vérifié",
                    amount = settings.registrationFee,
                    periodStart = today,
                    dueDate = today,
                    graceUntil = CapSavoirConstants.addCalendarDays(today, settings.graceDays),
                    evidence = "État confirmé lors du rapprochement manuel",
                    createdAt = now
                ).also { operationsDao.upsertCharge(it.toEntity()) }
            } else null

            val openingCharge = if (openingBalanceAmount > 0) {
                ChargeRecord(
                    id = "$id:opening",
                    studentId = studentId,
                    studentName = student.name,
                    kind = "opening_balance",
                    label = "Solde antérieur saisi manuellement",
                    amount = openingBalanceAmount,
                    periodStart = today,
                    dueDate = today,
                    graceUntil = CapSavoirConstants.addCalendarDays(today, settings.graceDays),
                    evidence = source,
                    createdAt = now
                ).also { operationsDao.upsertCharge(it.toEntity()) }
            } else null

            val audit = recordAudit(
                settings = settings,
                action = "RECONCILE_LEGACY",
                entityType = "billing_baseline",
                entityId = id,
                summary = "Rapprochement vérifié : ${student.name} (inscription=$registrationStatus, ouverture=$openingBalanceAmount FCFA)",
                reason = source
            )
            enqueue {
                cloudSync?.enqueueBillingBaseline(baseline)
                val chargesToSync = listOfNotNull(regCharge, openingCharge)
                if (chargesToSync.isNotEmpty()) {
                    cloudSync?.enqueueCharges(chargesToSync)
                }
                cloudSync?.enqueueAuditEvent(audit)
            }
            "Rapprochement vérifié pour ${student.name}. Aucune ancienne échéance n'a été inventée; le prochain cycle sera ${CapSavoirConstants.formatDate(firstBillPeriod)}."
        }
    }

    // --- Settings, Groups Config & Security ---
    suspend fun updateCenterSettings(
        centerName: String,
        centerSubtitle: String,
        phone: String,
        receiptPrefix: String,
        registrationFee: Int,
        primaryMonthlyFee: Int,
        collegeMonthlyFee: Int,
        graceDays: Int,
        nextReceiptSequence: Int
    ) {
        if (centerName.isBlank()) throw IllegalArgumentException("Le nom du centre est obligatoire.")
        if (registrationFee < 0 || primaryMonthlyFee <= 0 || collegeMonthlyFee <= 0) {
            throw IllegalArgumentException("Les tarifs doivent être des montants valides.")
        }
        if (graceDays !in 0..60) throw IllegalArgumentException("Le délai de grâce doit être compris entre 0 et 60 jours.")
        if (nextReceiptSequence < 10) throw IllegalArgumentException("La séquence de reçu numérique doit être >= 10 (après 009).")

        runSyncedTransaction { enqueue ->
            val current = currentSettingsOrDefault()
            checkRole(current, setOf("admin"), "modification des paramètres du centre")
            val updated = current.copy(
                centerName = centerName.trim(),
                centerSubtitle = centerSubtitle.trim(),
                phone = phone.trim(),
                receiptPrefix = receiptPrefix.trim().ifBlank { "REC" },
                registrationFee = registrationFee,
                primaryMonthlyFee = primaryMonthlyFee,
                collegeMonthlyFee = collegeMonthlyFee,
                graceDays = graceDays,
                nextReceiptSequence = nextReceiptSequence
            )
            settingsDao.upsertSettings(updated.toEntity())
            val audit = recordAudit(
                settings = current,
                action = "UPDATE_SETTINGS",
                entityType = "settings",
                entityId = "default",
                summary = "Paramètres mis à jour (${updated.centerName}, Primaire=${updated.primaryMonthlyFee}, Collège=${updated.collegeMonthlyFee})"
            )
            enqueue {
                cloudSync?.enqueueCenterSettings(updated)
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun saveGroupConfig(config: GroupConfigRecord) {
        val cleanCode = config.code.trim()
        if (cleanCode.isEmpty()) throw IllegalArgumentException("Le code du groupe est obligatoire.")
        if (config.scheduleDays.isEmpty()) throw IllegalArgumentException("Sélectionne au moins un jour de cours.")
        if (config.capacity <= 0) throw IllegalArgumentException("La capacité doit être supérieure à 0.")

        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin"), "modification de la configuration des groupes")
            val normalized = config.copy(
                id = config.id.ifBlank { "group_${cleanCode.lowercase().replace(" ", "_")}" },
                code = cleanCode,
                label = config.label.trim().ifBlank { "Groupe $cleanCode" },
                scheduleText = CapSavoirConstants.scheduleTextForDays(config.scheduleDays),
                hours = config.hours.trim(),
                teacherName = config.teacherName.trim()
            )
            settingsDao.upsertGroupConfig(normalized.toEntity())
            val audit = recordAudit(
                settings = settings,
                action = "SAVE_GROUP_CONFIG",
                entityType = "group_config",
                entityId = normalized.id,
                summary = "Groupe configuré : ${normalized.code} (${normalized.scheduleText} · ${normalized.hours})"
            )
            enqueue {
                cloudSync?.enqueueGroupConfig(normalized)
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun updateSecurityPin(enable: Boolean, newPin: String, currentPinAttempt: String) {
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin"), "gestion du code PIN")
            if (settings.pinEnabled && settings.pinHash.isNotBlank()) {
                if (CapSavoirConstants.hashPin(currentPinAttempt) != settings.pinHash) {
                    throw IllegalArgumentException("Le code PIN actuel est incorrect.")
                }
            }
            val audit = if (enable) {
                if (!Regex("^\\d{4,6}$").matches(newPin)) {
                    throw IllegalArgumentException("Le code PIN doit contenir entre 4 et 6 chiffres.")
                }
                settingsDao.upsertSettings(
                    settings.copy(
                        pinEnabled = true,
                        pinHash = CapSavoirConstants.hashPin(newPin)
                    ).toEntity()
                )
                recordAudit(
                    settings = settings,
                    action = "ENABLE_PIN",
                    entityType = "security",
                    entityId = "pin",
                    summary = "Verrouillage PIN activé/modifié."
                )
            } else {
                settingsDao.upsertSettings(
                    settings.copy(
                        pinEnabled = false,
                        pinHash = ""
                    ).toEntity()
                )
                recordAudit(
                    settings = settings,
                    action = "DISABLE_PIN",
                    entityType = "security",
                    entityId = "pin",
                    summary = "Verrouillage PIN désactivé."
                )
            }
            // Local PIN hash/status never leaves this device; only the audit trail syncs.
            enqueue {
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun switchActiveOperator(role: String, actorName: String, pinAttempt: String) {
        if (role !in listOf("admin", "finance", "teacher")) {
            throw IllegalArgumentException("Rôle invalide.")
        }
        val cleanName = actorName.trim().ifBlank { CapSavoirConstants.roleLabel(role) }
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            if (settings.pinEnabled && settings.pinHash.isNotBlank() && role == "admin" && settings.activeRole != "admin") {
                if (CapSavoirConstants.hashPin(pinAttempt) != settings.pinHash) {
                    throw IllegalArgumentException("Code PIN requis pour passer en rôle Direction (Admin).")
                }
            }
            val updated = settings.copy(activeRole = role, activeActorName = cleanName)
            settingsDao.upsertSettings(updated.toEntity())
            val audit = recordAudit(
                settings = updated,
                action = "SWITCH_OPERATOR",
                entityType = "security",
                entityId = role,
                summary = "Changement d'opérateur actif : $cleanName (${CapSavoirConstants.roleLabel(role)})"
            )
            enqueue {
                cloudSync?.enqueueCenterSettings(updated)
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
    }

    suspend fun captureBackupPayload(): FullBackupPayload {
        val students = studentDao.getAllOnce().map { it.toRecord() }
        val attendance = attendanceDao.getAllOnce().map { it.toRecord() }
        val ledger = readLedgerSnapshot()
        val settings = currentSettingsOrDefault().copy(pinHash = "", pinEnabled = false)
        val groupConfigs = currentGroupConfigsOrDefault()
        val base = FullBackupPayload(
            application = "CAP SAVOIR MANAGER",
            version = 5,
            exportedAt = CapSavoirConstants.nowIsoUtc(),
            students = students,
            attendance = attendance,
            operations = ledger,
            settings = settings,
            groupConfigs = groupConfigs,
            checksumSha256 = null
        )
        return base.copy(checksumSha256 = BackupValidator.computeIntegrityFingerprint(base))
    }

    suspend fun exportBackupJson(): String {
        val payload = captureBackupPayload()
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            val audit = recordAudit(
                settings = settings,
                action = "EXPORT_JSON",
                entityType = "backup",
                entityId = "json",
                summary = "Export sauvegarde JSON (${payload.students.size} élèves, ${payload.operations.payments.size} paiements)"
            )
            enqueue {
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
        return BackupValidator.json.encodeToString(payload)
    }

    suspend fun exportStudentsCsv(): String {
        val students = studentDao.getAllOnce().map { it.toRecord() }
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            val audit = recordAudit(
                settings = settings,
                action = "EXPORT_STUDENTS_CSV",
                entityType = "report",
                entityId = "students_csv",
                summary = "Export CSV sécurisé des élèves (${students.size} fiches)"
            )
            enqueue {
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
        return BackupValidator.buildCsvExport(students)
    }

    suspend fun exportFinancialCsv(): String {
        val ledger = readLedgerSnapshot()
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            val audit = recordAudit(
                settings = settings,
                action = "EXPORT_FINANCE_CSV",
                entityType = "report",
                entityId = "finance_csv",
                summary = "Export CSV du journal financier"
            )
            enqueue {
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
        return BackupValidator.buildFinancialJournalCsv(ledger)
    }

    suspend fun exportUnpaidCsv(): String {
        val ledger = readLedgerSnapshot()
        val students = studentDao.getAllOnce().map { it.toRecord() }
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            val audit = recordAudit(
                settings = settings,
                action = "EXPORT_UNPAID_CSV",
                entityType = "report",
                entityId = "unpaid_csv",
                summary = "Export CSV des créances impayées"
            )
            enqueue {
                cloudSync?.enqueueAuditEvent(audit)
            }
        }
        return BackupValidator.buildUnpaidChargesCsv(ledger, students)
    }

    suspend fun restoreFullBackup(payload: FullBackupPayload) {
        BackupValidator.validatePayload(payload)
        runSyncedTransaction { enqueue ->
            val settings = currentSettingsOrDefault()
            checkRole(settings, setOf("admin"), "restauration complète d'une sauvegarde")
            studentDao.clearAll()
            attendanceDao.clearAll()
            operationsDao.clearCharges()
            operationsDao.clearPayments()
            operationsDao.clearRefunds()
            operationsDao.clearCredits()
            operationsDao.clearCreditApplications()
            operationsDao.clearExpenses()
            operationsDao.clearInflows()
            operationsDao.clearProspects()
            operationsDao.clearProspectNotes()
            operationsDao.clearBillingBaselines()
            operationsDao.clearGroupAssignments()
            operationsDao.clearAuditEvents()

            studentDao.insertAll(payload.students.map { it.toEntity() })
            attendanceDao.insertAll(payload.attendance.map { it.toEntity() })
            val ops = payload.operations
            operationsDao.upsertCharges(ops.charges.map { it.toEntity() })
            operationsDao.upsertPayments(ops.payments.map { it.toEntity() })
            operationsDao.upsertRefunds(ops.refunds.map { it.toEntity() })
            operationsDao.upsertCredits(ops.credits.map { it.toEntity() })
            operationsDao.upsertCreditApplications(ops.creditApplications.map { it.toEntity() })
            operationsDao.upsertExpenses(ops.expenses.map { it.toEntity() })
            operationsDao.upsertInflows(ops.inflows.map { it.toEntity() })
            operationsDao.upsertProspects(ops.prospects.map { it.toEntity() })
            operationsDao.upsertProspectNotes(ops.prospectNotes.map { it.toEntity() })
            operationsDao.upsertBillingBaselines(ops.billingBaselines.map { it.toEntity() })
            operationsDao.upsertGroupAssignments(ops.groupAssignments.map { it.toEntity() })
            operationsDao.upsertAuditEvents(ops.auditEvents.map { it.toEntity() })

            if (payload.groupConfigs.isNotEmpty()) {
                settingsDao.clearGroupConfigs()
                settingsDao.upsertGroupConfigs(payload.groupConfigs.map { it.toEntity() })
            }
            val restoredSettings = if (payload.settings != null) {
                payload.settings.copy(
                    pinHash = settings.pinHash,
                    pinEnabled = settings.pinEnabled,
                    activeRole = settings.activeRole,
                    activeActorName = settings.activeActorName
                ).also { settingsDao.upsertSettings(it.toEntity()) }
            } else null

            val audit = recordAudit(
                settings = settings,
                action = "RESTORE_BACKUP",
                entityType = "backup",
                entityId = "v${payload.version}",
                summary = "Restauration complète v${payload.version} (${payload.students.size} élèves, ${ops.payments.size} paiements)"
            )
            enqueue {
                val syncedPayload = payload.copy(
                    operations = ops.copy(auditEvents = ops.auditEvents + audit),
                    settings = restoredSettings ?: payload.settings
                )
                cloudSync?.enqueueReplaceCloudFromBackup(syncedPayload)
            }
        }
    }

    private fun parsePositiveAmount(raw: String): Int {
        val amount = raw.trim().toIntOrNull()
            ?: throw IllegalArgumentException("Saisis un montant positif entier en FCFA.")
        if (amount <= 0) throw IllegalArgumentException("Saisis un montant positif entier en FCFA.")
        return amount
    }
}
