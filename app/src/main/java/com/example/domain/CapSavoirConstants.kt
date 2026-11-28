package com.example.domain

import com.example.data.model.CenterSettingsRecord
import com.example.data.model.ChargeRecord
import com.example.data.model.GroupConfigRecord
import com.example.data.model.OperationsLedger
import com.example.data.model.StudentRecord
import java.security.MessageDigest
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class GroupDefinition(
    val keys: List<String>,
    val name: String,
    val schedule: String,
    val hours: String
)

data class StudentFinancialSummary(
    val totalCharged: Long,
    val totalPaidApplied: Long,
    val totalCreditsAvailable: Long,
    val totalRemainingDue: Long,
    val overdueCount: Int
)

object CapSavoirConstants {
    val ABIDJAN_ZONE: ZoneId = ZoneId.of("Africa/Abidjan")
    private val CI_LOCALE: Locale = Locale.forLanguageTag("fr-CI")
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy", CI_LOCALE)
    private val DATE_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm", CI_LOCALE)

    val LEVELS = listOf("CP1", "CP2", "CE1", "CE2", "CM1", "CM2", "6e", "5e", "4e")
    val PRIMARY_LEVELS = setOf("CP1", "CP2", "CE1", "CE2", "CM1", "CM2")
    val COLLEGE_LEVELS = setOf("6e", "5e", "4e")

    val ROLES = listOf(
        "admin" to "Direction (Admin)",
        "finance" to "Comptabilité (Finance)",
        "teacher" to "Enseignant"
    )

    val DEFAULT_GROUP_CONFIGS = listOf(
        GroupConfigRecord(
            id = "group_g1",
            code = "G1",
            legacyKeys = listOf("G1", "Groupe 1"),
            label = "Groupe G1",
            scheduleDays = listOf(3, 6, 7),
            scheduleText = "Mercredi, samedi et dimanche",
            hours = "16 h – 18 h",
            teacherName = "",
            capacity = 20,
            active = true
        ),
        GroupConfigRecord(
            id = "group_g2",
            code = "G2",
            legacyKeys = listOf("G2", "Groupe 2"),
            label = "Groupe G2",
            scheduleDays = listOf(1, 3, 5),
            scheduleText = "Lundi, mercredi et vendredi",
            hours = "19 h – 21 h",
            teacherName = "",
            capacity = 20,
            active = true
        ),
        GroupConfigRecord(
            id = "group_g3",
            code = "G3",
            legacyKeys = listOf("G3", "Groupe 3"),
            label = "Groupe G3",
            scheduleDays = listOf(6),
            scheduleText = "Samedi",
            hours = "19 h – 21 h",
            teacherName = "",
            capacity = 20,
            active = true
        )
    )

    val GROUP_DEFINITIONS = listOf(
        GroupDefinition(
            keys = listOf("G1", "Groupe 1"),
            name = "G1",
            schedule = "Mercredi, samedi et dimanche",
            hours = "16 h – 18 h"
        ),
        GroupDefinition(
            keys = listOf("G2", "Groupe 2"),
            name = "G2",
            schedule = "Lundi, mercredi et vendredi",
            hours = "19 h – 21 h"
        ),
        GroupDefinition(
            keys = listOf("G3", "Groupe 3"),
            name = "G3",
            schedule = "Samedi",
            hours = "19 h – 21 h"
        )
    )

    val STUDENT_GROUP_OPTIONS = listOf(
        "G1" to "G1 · mercredi, samedi, dimanche · 16 h–18 h",
        "G2" to "G2 · lundi, mercredi, vendredi · 19 h–21 h",
        "G3" to "G3 · samedi · 19 h–21 h",
        "Groupe 1" to "G1 · ancien libellé (Groupe 1)",
        "Groupe 2" to "G2 · ancien libellé (Groupe 2)"
    )

    val PROSPECT_GROUP_OPTIONS = listOf(
        "G1" to "G1 · mercredi, samedi, dimanche · 16 h–18 h",
        "G2" to "G2 · lundi, mercredi, vendredi · 19 h–21 h",
        "G3" to "G3 · samedi · 19 h–21 h"
    )

    val PAYMENT_METHODS = listOf(
        "Espèces",
        "Orange Money",
        "MTN Money",
        "Wave",
        "Moov Money"
    )

    val MOBILE_MONEY_METHODS = setOf(
        "Orange Money",
        "MTN Money",
        "Wave",
        "Moov Money"
    )

    val SESSION_STATUSES = listOf(
        "planned" to "Prévue",
        "completed" to "Réalisée",
        "cancelled" to "Annulée"
    )

    val ATTENDANCE_STATUSES = listOf(
        "present" to "Présent",
        "absent" to "Absent",
        "late" to "Retard",
        "excused" to "Excusé"
    )

    val ATTENDANCE_REASONS = listOf(
        "" to "Motif facultatif",
        "illness" to "Maladie",
        "travel" to "Voyage",
        "family" to "Raison familiale",
        "appointment" to "Rendez-vous",
        "other" to "Autre",
        "undisclosed" to "Non communiqué"
    )

    val PROSPECT_STATUSES = listOf(
        "À contacter",
        "Contacté",
        "Inscrit",
        "Non retenu"
    )

    val RECONCILIATION_REGISTRATION_OPTIONS = listOf(
        "paid" to "Déjà réglés — vérifié",
        "due" to "À facturer : 2 000 FCFA",
        "exempted" to "Exonérés — vérifié"
    )

    fun todayAbidjanDate(): String = LocalDate.now(ABIDJAN_ZONE).toString()

    fun nowIsoUtc(): String = Instant.now().toString()

    fun isValidIsoDate(value: String?): Boolean {
        if (value == null || !Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(value)) return false
        return runCatching { LocalDate.parse(value).toString() == value }.getOrDefault(false)
    }

    fun validateOperationDate(value: String) {
        if (!isValidIsoDate(value)) {
            throw IllegalArgumentException("La date saisie est invalide.")
        }
        if (value > todayAbidjanDate()) {
            throw IllegalArgumentException("Une opération ne peut pas être enregistrée à une date future.")
        }
    }

    fun addCalendarDays(dateText: String, days: Int): String {
        return LocalDate.parse(dateText).plusDays(days.toLong()).toString()
    }

    fun cycleStart(startDate: String, offsetMonths: Int): String {
        val anchor = LocalDate.parse(startDate)
        val targetMonth = YearMonth.from(anchor).plusMonths(offsetMonths.toLong())
        val clampedDay = minOf(anchor.dayOfMonth, targetMonth.lengthOfMonth())
        return targetMonth.atDay(clampedDay).toString()
    }

    fun nextCycleOnOrAfter(startDate: String, today: String): String {
        for (offset in 0 until 600) {
            val value = cycleStart(startDate, offset)
            if (value >= today) return value
        }
        throw IllegalStateException("Impossible de calculer le prochain cycle à partir de la date de début.")
    }

    fun feeForLevel(level: String, settings: CenterSettingsRecord = CenterSettingsRecord()): Int? = when (level) {
        in PRIMARY_LEVELS -> settings.primaryMonthlyFee
        in COLLEGE_LEVELS -> settings.collegeMonthlyFee
        else -> null
    }

    fun isScheduledGroupDay(
        group: String,
        dateValue: String,
        groupConfigs: List<GroupConfigRecord> = emptyList()
    ): Boolean {
        if (!isValidIsoDate(dateValue)) return false
        val day = LocalDate.parse(dateValue).dayOfWeek
        val matchedConfig = groupConfigs.firstOrNull { cfg ->
            cfg.code == group || group in cfg.legacyKeys
        }
        if (matchedConfig != null && matchedConfig.scheduleDays.isNotEmpty()) {
            return day.value in matchedConfig.scheduleDays
        }
        return when (group) {
            "G1", "Groupe 1" -> day in setOf(DayOfWeek.SUNDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY)
            "G2", "Groupe 2" -> day in setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
            "G3", "Groupe 3" -> day == DayOfWeek.SATURDAY
            else -> false
        }
    }

    fun buildStudentGroupOptions(groupConfigs: List<GroupConfigRecord>): List<Pair<String, String>> {
        val configs = groupConfigs.ifEmpty { DEFAULT_GROUP_CONFIGS }.filter { it.active }
        val base = configs.map { cfg ->
            val desc = listOf(cfg.scheduleText.lowercase(), cfg.hours).filter { it.isNotBlank() }.joinToString(" · ")
            cfg.code to if (desc.isNotBlank()) "${cfg.code} · $desc" else cfg.code
        }
        val legacy = listOf(
            "Groupe 1" to "G1 · ancien libellé (Groupe 1)",
            "Groupe 2" to "G2 · ancien libellé (Groupe 2)"
        )
        return base + legacy.filter { leg -> base.none { it.first == leg.first } }
    }

    fun buildProspectGroupOptions(groupConfigs: List<GroupConfigRecord>): List<Pair<String, String>> {
        val configs = groupConfigs.ifEmpty { DEFAULT_GROUP_CONFIGS }.filter { it.active }
        return configs.map { cfg ->
            val desc = listOf(cfg.scheduleText.lowercase(), cfg.hours).filter { it.isNotBlank() }.joinToString(" · ")
            cfg.code to if (desc.isNotBlank()) "${cfg.code} · $desc" else cfg.code
        }
    }

    fun scheduleTextForDays(days: List<Int>): String {
        val names = listOf(
            1 to "Lundi",
            2 to "Mardi",
            3 to "Mercredi",
            4 to "Jeudi",
            5 to "Vendredi",
            6 to "Samedi",
            7 to "Dimanche"
        )
        val picked = names.filter { it.first in days }.map { it.second }
        return when {
            picked.isEmpty() -> "Jours non définis"
            picked.size == 1 -> picked.first()
            else -> picked.dropLast(1).joinToString(", ") + " et " + picked.last().lowercase()
        }
    }

    fun formatNumber(value: Long): String {
        return NumberFormat.getIntegerInstance(CI_LOCALE).format(value)
    }

    fun formatMoney(value: Long): String = "${formatNumber(value)} FCFA"

    fun formatMoney(value: Int): String = formatMoney(value.toLong())

    fun formatDate(value: String?): String {
        if (value.isNullOrBlank()) return "Date non renseignée"
        val prefix = value.take(10)
        return runCatching { LocalDate.parse(prefix).format(DATE_FORMATTER) }.getOrDefault(value)
    }

    fun formatDateTime(iso: String?): String {
        if (iso.isNullOrBlank()) return "Date non renseignée"
        return runCatching {
            Instant.parse(iso).atZone(ABIDJAN_ZONE).format(DATE_TIME_FORMATTER)
        }.getOrDefault(iso)
    }

    fun formatReceiptNumber(sequence: Int): String = sequence.toString().padStart(3, '0')

    fun roleLabel(role: String): String =
        ROLES.firstOrNull { it.first == role }?.second ?: role

    fun sessionStatusLabel(status: String): String = when (status) {
        "planned" -> "Prévue"
        "completed" -> "Réalisée"
        "cancelled" -> "Annulée"
        else -> status
    }

    fun attendanceStatusLabel(status: String): String = when (status) {
        "present" -> "Présent"
        "absent" -> "Absent"
        "late" -> "Retard"
        "excused" -> "Excusé"
        else -> status
    }

    fun attendanceReasonLabel(reason: String): String =
        ATTENDANCE_REASONS.firstOrNull { it.first == reason }?.second ?: reason

    fun sanitizeCsvCell(value: String): String {
        val trimmedStart = value.trimStart()
        val dangerous = trimmedStart.isNotEmpty() && trimmedStart[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')
        val safe = if (dangerous || value.startsWith("\t") || value.startsWith("\r")) {
            "'$value"
        } else {
            value
        }
        return "\"${safe.replace("\"", "\"\"")}\""
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String): String {
        return sha256Hex("cap-savoir-ci-pin::$pin")
    }

    fun computeStudentFinancialSummary(
        student: StudentRecord,
        ledger: OperationsLedger,
        today: String = todayAbidjanDate(),
        balanceForCharge: (OperationsLedger, ChargeRecord) -> Int,
        balanceForCredit: (OperationsLedger, com.example.data.model.CreditRecord) -> Int
    ): StudentFinancialSummary {
        val activeCharges = ledger.charges.filter { it.studentId == student.id && !it.cancelled }
        val totalCharged = activeCharges.sumOf { it.amount.toLong() }
        val remainingDue = activeCharges.sumOf { balanceForCharge(ledger, it).toLong() }
        val totalPaidApplied = ledger.payments
            .filter { it.studentId == student.id && !it.cancelled }
            .sumOf { (it.appliedAmount ?: it.amount).toLong() }
        val creditsAvailable = ledger.credits
            .filter { it.studentId == student.id }
            .sumOf { balanceForCredit(ledger, it).toLong() }
        val overdueCount = activeCharges.count {
            balanceForCharge(ledger, it) > 0 && it.graceUntil.isNotBlank() && it.graceUntil < today
        }
        return StudentFinancialSummary(
            totalCharged = totalCharged,
            totalPaidApplied = totalPaidApplied,
            totalCreditsAvailable = creditsAvailable,
            totalRemainingDue = remainingDue,
            overdueCount = overdueCount
        )
    }
}
