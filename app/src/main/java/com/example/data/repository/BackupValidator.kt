package com.example.data.repository

import com.example.data.model.CenterSettingsRecord
import com.example.data.model.ChargeRecord
import com.example.data.model.CreditRecord
import com.example.data.model.DigitalReceiptPayload
import com.example.data.model.FullBackupPayload
import com.example.data.model.OperationsLedger
import com.example.data.model.PaymentRecord
import com.example.data.model.StudentRecord
import com.example.domain.CapSavoirConstants
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import java.time.Instant
import java.time.OffsetDateTime

object BackupValidator {

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun computeIntegrityFingerprint(payload: FullBackupPayload): String {
        val ledger = payload.operations
        val summary = listOf(
            payload.application,
            payload.version.toString(),
            payload.exportedAt,
            payload.students.size.toString(),
            payload.attendance.size.toString(),
            ledger.charges.size.toString(),
            ledger.payments.sumOf { if (it.cancelled) 0L else it.amount.toLong() }.toString(),
            ledger.refunds.sumOf { it.amount.toLong() }.toString(),
            ledger.expenses.sumOf { it.amount.toLong() }.toString(),
            ledger.inflows.sumOf { it.amount.toLong() }.toString(),
            ledger.prospects.size.toString()
        ).joinToString("|")
        return CapSavoirConstants.sha256Hex(summary)
    }

    fun chargeBalance(ledger: OperationsLedger, charge: ChargeRecord): Int {
        if (charge.cancelled) return 0
        val applied = ledger.payments
            .filter { it.chargeId == charge.id && !it.cancelled }
            .sumOf { it.appliedAmount ?: it.amount }
        val chargeRefunds = ledger.refunds
            .filter { it.chargeId == charge.id }
            .sumOf { it.chargeAmount ?: it.amount }
        val credits = ledger.creditApplications
            .filter { it.chargeId == charge.id }
            .sumOf { it.amount }
        return maxOf(0, charge.amount - applied + chargeRefunds - credits)
    }

    fun creditBalance(ledger: OperationsLedger, credit: CreditRecord): Int {
        val sourcePayment = ledger.payments.firstOrNull { it.id == credit.paymentId }
        if (sourcePayment?.cancelled == true) return 0
        val applied = ledger.creditApplications
            .filter { it.creditId == credit.id }
            .sumOf { it.amount }
        val refunded = ledger.refunds
            .filter { it.creditId == credit.id }
            .sumOf { it.creditAmount ?: 0 }
        return maxOf(0, credit.amount - applied - refunded)
    }

    fun parseAndValidate(rawJson: String): FullBackupPayload {
        val rootElement = runCatching { json.parseToJsonElement(rawJson) }.getOrElse {
            throw IllegalArgumentException("Le fichier de sauvegarde ne contient pas un JSON valide.")
        }
        val rootObj = rootElement as? JsonObject
            ?: throw IllegalArgumentException("Sauvegarde incomplète ou version non prise en charge. Aucun registre n'a été modifié.")

        val opsElement = rootObj["operations"] as? JsonObject
            ?: throw IllegalArgumentException("Sauvegarde incomplète ou version non prise en charge. Aucun registre n'a été modifié.")

        if (rootObj["students"] !is JsonArray || rootObj["attendance"] !is JsonArray) {
            throw IllegalArgumentException("Sauvegarde incomplète ou version non prise en charge. Aucun registre n'a été modifié.")
        }

        val backup = runCatching { json.decodeFromString<FullBackupPayload>(rawJson) }.getOrElse {
            throw IllegalArgumentException("Structure de sauvegarde invalide : ${it.message ?: "format incorrect"}.")
        }

        if (backup.application != "CAP SAVOIR MANAGER" || backup.version !in listOf(3, 4, 5)) {
            throw IllegalArgumentException("Sauvegarde incomplète ou version non prise en charge. Aucun registre n'a été modifié.")
        }

        val coreKeys = listOf(
            "charges", "payments", "refunds", "credits", "creditApplications",
            "expenses", "inflows", "prospects", "billingBaselines"
        )
        for (key in coreKeys) {
            val value = opsElement[key]
            if (value == null) {
                if (backup.version != 3) {
                    throw IllegalArgumentException("Le registre $key de la sauvegarde est invalide.")
                }
            } else if (value !is JsonArray) {
                throw IllegalArgumentException("Le registre $key de la sauvegarde est invalide.")
            }
        }

        validatePayload(backup)
        return backup
    }

    fun validatePayload(backup: FullBackupPayload) {
        if (backup.application != "CAP SAVOIR MANAGER" || backup.version !in listOf(3, 4, 5)) {
            throw IllegalArgumentException("Sauvegarde incomplète ou version non prise en charge. Aucun registre n'a été modifié.")
        }
        if (backup.checksumSha256 != null) {
            val expected = computeIntegrityFingerprint(backup)
            if (!backup.checksumSha256.equals(expected, ignoreCase = true)) {
                throw IllegalArgumentException("L'empreinte d'intégrité de la sauvegarde est invalide ou le fichier a été altéré.")
            }
        }

        val studentIds = HashSet<String>()
        for (student in backup.students) {
            if (student.id.isBlank() || !studentIds.add(student.id) ||
                !CapSavoirConstants.isValidIsoDate(student.startDate)
            ) {
                throw IllegalArgumentException("La liste des élèves de la sauvegarde est invalide.")
            }
        }

        val sessionIds = HashSet<String>()
        val sessionKeys = HashSet<String>()
        val validSessionStatuses = setOf("planned", "completed", "cancelled")
        val validAttendanceStatuses = setOf("present", "absent", "late", "excused")

        for (session in backup.attendance) {
            if (session.id.isBlank() || !sessionIds.add(session.id) ||
                !CapSavoirConstants.isValidIsoDate(session.date) ||
                session.sessionStatus !in validSessionStatuses
            ) {
                throw IllegalArgumentException("L'historique des présences de la sauvegarde est invalide.")
            }
            val sessionKey = "${session.date}\u0000${session.group}"
            if (!sessionKeys.add(sessionKey)) {
                throw IllegalArgumentException("La sauvegarde contient deux fiches pour la même séance.")
            }
            val entryIds = HashSet<String>()
            for (entry in session.entries) {
                if (entry.studentId !in studentIds ||
                    entry.status !in validAttendanceStatuses ||
                    !entryIds.add(entry.studentId)
                ) {
                    throw IllegalArgumentException("Une présence dans la sauvegarde est invalide.")
                }
            }
        }

        val ledger = backup.operations
        val paymentIds = HashSet<String>()
        val paymentsById = HashMap<String, PaymentRecord>()
        val paperReceiptIds = HashSet<String>()
        val mobileReferences = HashSet<String>()
        val mobileRefundReferences = HashSet<String>()
        val refundIds = HashSet<String>()

        for (payment in ledger.payments) {
            if (payment.id.isBlank() || !paymentIds.add(payment.id) ||
                payment.amount <= 0 || !CapSavoirConstants.isValidIsoDate(payment.date)
            ) {
                throw IllegalArgumentException("Un paiement de la sauvegarde est invalide ou dupliqué.")
            }
            val hasApplied = payment.appliedAmount != null
            val hasCredit = payment.creditAmount != null
            if (hasApplied != hasCredit) {
                throw IllegalArgumentException("La ventilation d'un paiement est incomplète.")
            }
            if (hasApplied) {
                val applied = payment.appliedAmount!!
                val credit = payment.creditAmount!!
                if (applied < 0 || credit < 0 || applied + credit != payment.amount) {
                    throw IllegalArgumentException("La ventilation d'un paiement doit correspondre exactement au montant reçu.")
                }
            } else if (ledger.credits.any { it.paymentId == payment.id }) {
                throw IllegalArgumentException("Un paiement historique lié à un crédit n'a pas de ventilation non ambiguë.")
            }
            if (payment.paperReceipt.isNotEmpty()) {
                if (payment.paperReceipt == "009" &&
                    !(payment.studentName == "Kuya Marie Imelda" && payment.amount == 5000 && payment.date == "2026-10-29")
                ) {
                    throw IllegalArgumentException("Le reçu papier 009 ne correspond pas au paiement historique identifié.")
                }
                if (!paperReceiptIds.add(payment.paperReceipt)) {
                    throw IllegalArgumentException("La sauvegarde réutilise un numéro de reçu papier.")
                }
            }
            paymentsById[payment.id] = payment
            if (!payment.cancelled && payment.method in CapSavoirConstants.MOBILE_MONEY_METHODS && payment.reference.isNotEmpty()) {
                val refKey = "${payment.method}\u0000${payment.reference.lowercase()}"
                if (!mobileReferences.add(refKey)) {
                    throw IllegalArgumentException("La sauvegarde contient une référence mobile en double.")
                }
            }
        }

        val chargeIds = HashSet<String>()
        val chargesById = HashMap<String, ChargeRecord>()
        for (charge in ledger.charges) {
            if (charge.id.isBlank() || !chargeIds.add(charge.id) ||
                charge.studentId !in studentIds || charge.amount <= 0
            ) {
                throw IllegalArgumentException("Une échéance de la sauvegarde est invalide.")
            }
            chargesById[charge.id] = charge
        }

        for (payment in ledger.payments) {
            val charge = chargesById[payment.chargeId]
            if (charge == null || charge.studentId != payment.studentId || payment.studentId !in studentIds) {
                throw IllegalArgumentException("Un paiement de la sauvegarde ne correspond pas à une échéance et un élève existants.")
            }
        }

        val creditIds = HashSet<String>()
        val creditAmountsByPayment = HashMap<String, Int>()
        for (credit in ledger.credits) {
            if (credit.id.isBlank() || !creditIds.add(credit.id) ||
                credit.paymentId !in paymentIds || credit.amount <= 0
            ) {
                throw IllegalArgumentException("Un crédit de la sauvegarde est invalide.")
            }
            val payment = paymentsById.getValue(credit.paymentId)
            if (payment.studentId != credit.studentId || payment.creditAmount == null || credit.amount > payment.creditAmount) {
                throw IllegalArgumentException("Le crédit ne correspond pas au paiement source.")
            }
            creditAmountsByPayment[credit.paymentId] = (creditAmountsByPayment[credit.paymentId] ?: 0) + credit.amount
        }

        for (payment in ledger.payments) {
            val expectedCredit = payment.creditAmount ?: 0
            if ((creditAmountsByPayment[payment.id] ?: 0) != expectedCredit) {
                throw IllegalArgumentException("Les crédits associés à un paiement ne correspondent pas à sa ventilation.")
            }
        }

        val applicationIds = HashSet<String>()
        for (application in ledger.creditApplications) {
            val validInstant = runCatching {
                Instant.parse(application.appliedAt)
            }.recoverCatching {
                OffsetDateTime.parse(application.appliedAt).toInstant()
            }.isSuccess

            if (application.id.isBlank() || !applicationIds.add(application.id) ||
                application.creditId !in creditIds || application.chargeId !in chargeIds ||
                application.amount <= 0 || !validInstant
            ) {
                throw IllegalArgumentException("Une application de crédit de la sauvegarde est invalide ou dupliquée.")
            }
            val credit = ledger.credits.first { it.id == application.creditId }
            val charge = chargesById.getValue(application.chargeId)
            if (credit.studentId != application.studentId || charge.studentId != application.studentId) {
                throw IllegalArgumentException("Le crédit appliqué et l'échéance ne correspondent pas au même élève.")
            }
        }

        val chargeRefundsByPayment = HashMap<String, Int>()
        for (refund in ledger.refunds) {
            if (refund.id.isBlank() || !refundIds.add(refund.id) ||
                refund.paymentId !in paymentIds || refund.amount <= 0 ||
                !CapSavoirConstants.isValidIsoDate(refund.date) ||
                (refund.chargeId != null && refund.chargeId !in chargeIds) ||
                (refund.creditId != null && refund.creditId !in creditIds)
            ) {
                throw IllegalArgumentException("Un remboursement de la sauvegarde est invalide.")
            }
            val payment = paymentsById.getValue(refund.paymentId)
            if (payment.cancelled) {
                throw IllegalArgumentException("Un remboursement référence un paiement annulé.")
            }
            val hasChargeAmount = refund.chargeAmount != null
            val hasCreditRefund = refund.creditAmount != null
            if (hasChargeAmount != hasCreditRefund) {
                throw IllegalArgumentException("La ventilation d'un remboursement est incomplète.")
            }
            val chargeAmount: Int
            val creditRefundAmount: Int
            if (hasChargeAmount) {
                chargeAmount = refund.chargeAmount!!
                creditRefundAmount = refund.creditAmount!!
                if (chargeAmount < 0 || creditRefundAmount < 0 || chargeAmount + creditRefundAmount != refund.amount) {
                    throw IllegalArgumentException("La ventilation d'un remboursement ne correspond pas exactement au montant remboursé.")
                }
            } else {
                val paymentHasCredit = (payment.creditAmount ?: 0) > 0 || ledger.credits.any { it.paymentId == payment.id }
                if (paymentHasCredit || refund.creditId != null) {
                    throw IllegalArgumentException("Un ancien remboursement lié à un crédit a une ventilation ambiguë.")
                }
                chargeAmount = refund.amount
                creditRefundAmount = 0
            }
            if (creditRefundAmount > 0 && refund.creditId == null) {
                throw IllegalArgumentException("Un remboursement de crédit doit référencer son crédit source.")
            }
            if (chargeAmount > 0 && refund.chargeId != payment.chargeId) {
                throw IllegalArgumentException("Un remboursement imputé à une échéance doit référencer celle du paiement.")
            }
            if (refund.studentId != null && refund.studentId != payment.studentId) {
                throw IllegalArgumentException("Le remboursement ne correspond pas à l'élève du paiement.")
            }
            if (refund.method in CapSavoirConstants.MOBILE_MONEY_METHODS) {
                val ref = refund.reference.trim()
                if (ref.isEmpty()) {
                    throw IllegalArgumentException("Un remboursement mobile de la sauvegarde n'a pas de référence opérateur.")
                }
                val refKey = "${refund.method}\u0000${ref.lowercase()}"
                if (!mobileRefundReferences.add(refKey)) {
                    throw IllegalArgumentException("La sauvegarde contient une référence de remboursement mobile en double.")
                }
            }
            if (refund.chargeId != null && refund.chargeId != payment.chargeId) {
                throw IllegalArgumentException("Le remboursement référence une autre échéance que son paiement.")
            }
            if (refund.creditId != null && ledger.credits.firstOrNull { it.id == refund.creditId }?.paymentId != refund.paymentId) {
                throw IllegalArgumentException("Le crédit remboursé ne correspond pas au paiement.")
            }
            chargeRefundsByPayment[refund.paymentId] = (chargeRefundsByPayment[refund.paymentId] ?: 0) + chargeAmount
        }

        for (payment in ledger.payments) {
            val refunded = ledger.refunds.filter { it.paymentId == payment.id }.sumOf { it.amount }
            if (refunded > payment.amount) {
                throw IllegalArgumentException("Les remboursements dépassent le paiement d'origine.")
            }
            if ((chargeRefundsByPayment[payment.id] ?: 0) > (payment.appliedAmount ?: payment.amount)) {
                throw IllegalArgumentException("Les remboursements imputés à l'échéance dépassent la part affectée du paiement.")
            }
        }

        for (credit in ledger.credits) {
            val applied = ledger.creditApplications.filter { it.creditId == credit.id }.sumOf { it.amount }
            val refunded = ledger.refunds.filter { it.creditId == credit.id }.sumOf { it.creditAmount ?: 0 }
            if (applied + refunded > credit.amount) {
                throw IllegalArgumentException("Les utilisations du crédit dépassent son montant initial.")
            }
        }

        for (charge in ledger.charges) {
            if (charge.cancelled) continue
            val payments = ledger.payments.filter { it.chargeId == charge.id && !it.cancelled }.sumOf { it.appliedAmount ?: it.amount }
            val refunds = ledger.refunds.filter { it.chargeId == charge.id }.sumOf { it.chargeAmount ?: it.amount }
            val creditsApplied = ledger.creditApplications.filter { it.chargeId == charge.id }.sumOf { it.amount }
            if (payments + creditsApplied - refunds > charge.amount) {
                throw IllegalArgumentException("Les paiements et crédits appliqués dépassent le montant de l'échéance.")
            }
        }

        for (baseline in ledger.billingBaselines) {
            if (baseline.id.isBlank() || baseline.studentId !in studentIds ||
                !CapSavoirConstants.isValidIsoDate(baseline.firstBillPeriod) ||
                baseline.registrationStatus !in listOf("paid", "due", "exempted") ||
                baseline.openingBalance < 0
            ) {
                throw IllegalArgumentException("Un rapprochement tarifaire de la sauvegarde est invalide.")
            }
        }

        for (expense in ledger.expenses) {
            if (expense.id.isBlank() || expense.amount <= 0 || !CapSavoirConstants.isValidIsoDate(expense.date)) {
                throw IllegalArgumentException("Une opération de trésorerie de la sauvegarde est invalide.")
            }
        }

        for (inflow in ledger.inflows) {
            if (inflow.id.isBlank() || inflow.amount <= 0 || !CapSavoirConstants.isValidIsoDate(inflow.date)) {
                throw IllegalArgumentException("Une opération de trésorerie de la sauvegarde est invalide.")
            }
        }

        for (prospect in ledger.prospects) {
            if (prospect.id.isBlank() || prospect.name.isBlank()) {
                throw IllegalArgumentException("Un prospect de la sauvegarde est invalide.")
            }
        }
    }

    fun buildCsvExport(students: List<StudentRecord>): String {
        val columns = listOf(
            "Nom complet",
            "Niveau",
            "Parent",
            "Téléphone",
            "Groupe",
            "Date de début",
            "Statut",
            "Date de création"
        )
        val header = columns.joinToString(";") { CapSavoirConstants.sanitizeCsvCell(it) }
        val rows = students.map { s ->
            listOf(
                s.name,
                s.level,
                s.parent,
                s.phone,
                s.group,
                CapSavoirConstants.formatDate(s.startDate),
                if (s.archived) "Archivé" else "Actif",
                CapSavoirConstants.formatDate(s.createdAt)
            ).joinToString(";") { CapSavoirConstants.sanitizeCsvCell(it) }
        }
        return "\uFEFF" + (listOf(header) + rows).joinToString("\r\n")
    }

    fun buildFinancialJournalCsv(ledger: OperationsLedger): String {
        val columns = listOf("Date", "Type", "Sujet / Libellé", "Moyen", "Référence", "Montant (FCFA)", "Statut")
        val header = columns.joinToString(";") { CapSavoirConstants.sanitizeCsvCell(it) }
        val lines = buildList {
            ledger.payments.forEach { p ->
                add(
                    Triple(p.date, "Paiement", p.studentName) to listOf(
                        CapSavoirConstants.formatDate(p.date),
                        "Paiement reçu",
                        p.studentName,
                        p.method,
                        p.reference.ifBlank { p.paperReceipt.ifBlank { p.digitalReceiptNumber } },
                        p.amount.toString(),
                        if (p.cancelled) "Annulé (${p.cancellationReason.orEmpty()})" else "Validé"
                    )
                )
            }
            ledger.refunds.forEach { r ->
                add(
                    Triple(r.date, "Remboursement", r.studentName) to listOf(
                        CapSavoirConstants.formatDate(r.date),
                        "Remboursement",
                        r.studentName,
                        r.method.orEmpty(),
                        r.reference,
                        "-${r.amount}",
                        r.reason.orEmpty()
                    )
                )
            }
            ledger.expenses.forEach { e ->
                add(
                    Triple(e.date, "Dépense", e.label) to listOf(
                        CapSavoirConstants.formatDate(e.date),
                        "Dépense (${e.category})",
                        e.label,
                        e.method,
                        e.reference.ifBlank { e.evidence },
                        "-${e.amount}",
                        "Validé"
                    )
                )
            }
            ledger.inflows.forEach { i ->
                add(
                    Triple(i.date, "Autre entrée", i.label) to listOf(
                        CapSavoirConstants.formatDate(i.date),
                        "Autre entrée",
                        i.label,
                        i.source,
                        "",
                        i.amount.toString(),
                        "Validé"
                    )
                )
            }
        }.sortedByDescending { it.first.first }.map { row ->
            row.second.joinToString(";") { CapSavoirConstants.sanitizeCsvCell(it) }
        }
        return "\uFEFF" + (listOf(header) + lines).joinToString("\r\n")
    }

    fun buildUnpaidChargesCsv(ledger: OperationsLedger, students: List<StudentRecord>): String {
        val columns = listOf("Élève", "Niveau", "Groupe", "Échéance", "Date limite", "Montant dû (FCFA)")
        val header = columns.joinToString(";") { CapSavoirConstants.sanitizeCsvCell(it) }
        val rows = ledger.charges.mapNotNull { charge ->
            val bal = chargeBalance(ledger, charge)
            if (bal <= 0) return@mapNotNull null
            val stu = students.firstOrNull { it.id == charge.studentId }
            listOf(
                charge.studentName.ifBlank { stu?.name.orEmpty() },
                charge.level ?: stu?.level.orEmpty(),
                stu?.group.orEmpty(),
                charge.label,
                CapSavoirConstants.formatDate(charge.dueDate),
                bal.toString()
            ).joinToString(";") { CapSavoirConstants.sanitizeCsvCell(it) }
        }
        return "\uFEFF" + (listOf(header) + rows).joinToString("\r\n")
    }

    fun buildDigitalReceiptJson(payment: PaymentRecord): String {
        val payload = DigitalReceiptPayload(
            receiptId = "DIG-${payment.id}",
            sequentialNumber = payment.digitalReceiptNumber.ifBlank { null },
            student = payment.studentName,
            amountXOF = payment.amount,
            appliedToChargeXOF = payment.appliedAmount ?: payment.amount,
            creditedXOF = payment.creditAmount ?: 0,
            chargeId = payment.chargeId,
            receivedOn = payment.date,
            method = payment.method,
            operatorReference = payment.reference.ifBlank { null },
            paperReceiptNumber = payment.paperReceipt.ifBlank { null },
            cancelled = payment.cancelled,
            generatedAt = CapSavoirConstants.nowIsoUtc()
        )
        return json.encodeToString(payload)
    }

    fun buildReceiptHtml(
        payment: PaymentRecord,
        settings: CenterSettingsRecord = CenterSettingsRecord()
    ): String {
        fun esc(value: String): String = buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    else -> append(ch)
                }
            }
        }
        val seqPart = if (payment.digitalReceiptNumber.isNotBlank()) "${settings.receiptPrefix}-${payment.digitalReceiptNumber}" else "DIG-${payment.id.take(8)}"
        val student = payment.studentName.ifBlank { "Élève non renseigné" }
        val amount = CapSavoirConstants.formatMoney(payment.amount)
        val date = CapSavoirConstants.formatDate(payment.date)
        val method = payment.method.ifBlank { "Moyen non renseigné" }
        val reference = payment.reference.ifBlank { "Sans référence opérateur" }
        val paperNumber = payment.paperReceipt.ifBlank { "Aucun numéro papier renseigné" }
        val cancelledBanner = if (payment.cancelled) {
            "<div class=\"cancelled\">ANNULÉ — ${esc(payment.cancellationReason ?: "Écriture compensatoire")}</div>"
        } else ""

        return """
            <!doctype html>
            <html lang="fr">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width,initial-scale=1">
              <title>Reçu ${esc(seqPart)}</title>
              <style>
                @page{size:80mm auto;margin:5mm}
                *{box-sizing:border-box}
                body{margin:0;color:#172B46;font:14px/1.45 Arial,sans-serif;background:#FFFFFF}
                .receipt{width:100%;max-width:70mm;margin:0 auto;padding:3mm 0}
                .brand{padding-bottom:12px;border-bottom:2px solid #F28A45}
                .brand strong{display:block;font-size:18px;letter-spacing:.04em}
                .brand span{font-size:11px;letter-spacing:.14em;color:#64748B}
                .title{margin:16px 0 4px;font-size:18px}
                .muted{color:#64748B;font-size:11px}
                .cancelled{margin:12px 0;padding:8px;border:1px solid #C94F55;color:#C94F55;background:#FDECEC;font-weight:bold;text-align:center;border-radius:6px}
                .amount{margin:14px 0;padding:13px;border-radius:8px;background:#F5F4F0;text-align:center}
                .amount strong{font-size:20px;color:#172B46}
                .line{padding:8px 0;border-bottom:1px solid #DCE8F0;overflow-wrap:anywhere}
                .line span{display:block;color:#64748B;font-size:11px}
                .footer{margin-top:18px;padding-top:10px;border-top:1px solid #DCE8F0;color:#64748B;font-size:10px;text-align:center}
              </style>
            </head>
            <body>
              <main class="receipt">
                <header class="brand"><strong>${esc(settings.centerName)}</strong><span>${esc(settings.centerSubtitle)}${if (settings.phone.isNotBlank()) " · ${esc(settings.phone)}" else ""}</span></header>
                <h1 class="title">Reçu numérique</h1>
                <p class="muted">Reçu N° ${esc(seqPart)} · ID ${esc(payment.id.take(8))}</p>
                $cancelledBanner
                <div class="amount"><span>Montant reçu</span><br><strong>${esc(amount)}</strong></div>
                <div class="line"><span>Élève</span>${esc(student)}</div>
                <div class="line"><span>Date d’encaissement</span>${esc(date)}</div>
                <div class="line"><span>Moyen de paiement</span>${esc(method)}</div>
                <div class="line"><span>Référence opérateur</span>${esc(reference)}</div>
                <div class="line"><span>Numéro du reçu papier</span>${esc(paperNumber)}</div>
                <footer class="footer">Document généré depuis le registre local de CAP SAVOIR MANAGER.</footer>
              </main>
            </body>
            </html>
        """.trimIndent()
    }
}
