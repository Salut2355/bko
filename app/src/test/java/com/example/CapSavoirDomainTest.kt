package com.example

import com.example.data.model.AttendanceSessionRecord
import com.example.data.model.CenterSettingsRecord
import com.example.data.model.ChargeRecord
import com.example.data.model.FullBackupPayload
import com.example.data.model.GroupConfigRecord
import com.example.data.model.OperationsLedger
import com.example.data.model.PaymentRecord
import com.example.data.model.StudentRecord
import com.example.data.repository.BackupValidator
import com.example.domain.CapSavoirConstants
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapSavoirDomainTest {

    @Test
    fun `scheduled group days match default and custom group configs`() {
        // 2026-11-28 is Saturday, 2026-11-29 is Sunday, 2026-11-30 is Monday
        assertTrue(CapSavoirConstants.isScheduledGroupDay("G1", "2026-11-28")) // Saturday
        assertTrue(CapSavoirConstants.isScheduledGroupDay("G1", "2026-11-29")) // Sunday
        assertFalse(CapSavoirConstants.isScheduledGroupDay("G1", "2026-11-30")) // Monday

        assertTrue(CapSavoirConstants.isScheduledGroupDay("G2", "2026-11-30")) // Monday
        assertFalse(CapSavoirConstants.isScheduledGroupDay("G2", "2026-11-28")) // Saturday

        assertTrue(CapSavoirConstants.isScheduledGroupDay("G3", "2026-11-28")) // Saturday
        assertFalse(CapSavoirConstants.isScheduledGroupDay("G3", "2026-11-29")) // Sunday

        val customGroup = listOf(
            GroupConfigRecord(
                id = "group_g4",
                code = "G4",
                label = "Groupe G4",
                scheduleDays = listOf(2, 4) // Tuesday, Thursday
            )
        )
        // 2026-12-01 is Tuesday, 2026-12-02 is Wednesday
        assertTrue(CapSavoirConstants.isScheduledGroupDay("G4", "2026-12-01", customGroup))
        assertFalse(CapSavoirConstants.isScheduledGroupDay("G4", "2026-12-02", customGroup))
    }

    @Test
    fun `cycleStart clamps month end dates cleanly`() {
        assertEquals("2026-02-28", CapSavoirConstants.cycleStart("2026-01-31", 1))
        assertEquals("2026-03-31", CapSavoirConstants.cycleStart("2026-01-31", 2))
    }

    @Test
    fun `dates format strictly as dd-MM-yyyy for Côte d'Ivoire`() {
        assertEquals("28-11-2026", CapSavoirConstants.formatDate("2026-11-28"))
        assertEquals("05-01-2026", CapSavoirConstants.formatDate("2026-01-05T14:20:00Z"))
    }

    @Test
    fun `sequential receipt formatting pads to 3 digits`() {
        assertEquals("010", CapSavoirConstants.formatReceiptNumber(10))
        assertEquals("125", CapSavoirConstants.formatReceiptNumber(125))
    }

    @Test
    fun `pin hashing is deterministic and salted`() {
        val h1 = CapSavoirConstants.hashPin("1234")
        val h2 = CapSavoirConstants.hashPin("1234")
        val h3 = CapSavoirConstants.hashPin("5678")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertNotEquals("1234", h1)
    }

    @Test
    fun `backup validator accepts valid payload and ignores cancelled payment in balance`() {
        val student = StudentRecord(
            id = "stu-1",
            name = "Awa Koné",
            level = "CM2",
            group = "G1",
            startDate = "2026-10-01"
        )
        val charge = ChargeRecord(
            id = "stu-1:tuition:2026-10-01",
            studentId = "stu-1",
            studentName = "Awa Koné",
            kind = "tuition",
            label = "Scolarité 2026-10",
            amount = 5000,
            periodStart = "2026-10-01",
            dueDate = "2026-10-01"
        )
        val payment = PaymentRecord(
            id = "pay-1",
            chargeId = charge.id,
            studentId = "stu-1",
            studentName = "Awa Koné",
            amount = 3000,
            appliedAmount = 3000,
            creditAmount = 0,
            date = "2026-10-02",
            method = "Espèces"
        )
        val cancelledPayment = PaymentRecord(
            id = "pay-2",
            chargeId = charge.id,
            studentId = "stu-1",
            studentName = "Awa Koné",
            amount = 2000,
            appliedAmount = 2000,
            creditAmount = 0,
            date = "2026-10-03",
            method = "Espèces",
            cancelled = true,
            cancelledAt = "2026-10-03T11:00:00Z",
            cancellationReason = "Erreur de saisie"
        )
        val ledger = OperationsLedger(
            charges = listOf(charge),
            payments = listOf(payment, cancelledPayment)
        )
        val payload = FullBackupPayload(
            application = "CAP SAVOIR MANAGER",
            version = 5,
            exportedAt = "2026-10-03T10:00:00Z",
            students = listOf(student),
            attendance = listOf(
                AttendanceSessionRecord(
                    id = "att-1",
                    date = "2026-10-03",
                    group = "G1",
                    sessionStatus = "completed"
                )
            ),
            operations = ledger,
            settings = CenterSettingsRecord()
        )

        val encoded = BackupValidator.json.encodeToString(payload)
        val parsed = BackupValidator.parseAndValidate(encoded)
        assertEquals(1, parsed.students.size)
        assertEquals(2000, BackupValidator.chargeBalance(parsed.operations, charge))

        val summary = CapSavoirConstants.computeStudentFinancialSummary(
            student = student,
            ledger = ledger,
            today = "2026-10-10",
            balanceForCharge = BackupValidator::chargeBalance,
            balanceForCredit = BackupValidator::creditBalance
        )
        assertEquals(5000L, summary.totalCharged)
        assertEquals(3000L, summary.totalPaidApplied)
        assertEquals(2000L, summary.totalRemainingDue)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `backup validator enforces paper receipt 009 restriction`() {
        val student = StudentRecord(
            id = "stu-1",
            name = "Autre Élève",
            level = "6e",
            group = "G2",
            startDate = "2026-10-01"
        )
        val charge = ChargeRecord(
            id = "chg-1",
            studentId = "stu-1",
            studentName = "Autre Élève",
            amount = 10000,
            dueDate = "2026-10-01"
        )
        val payment = PaymentRecord(
            id = "pay-1",
            chargeId = "chg-1",
            studentId = "stu-1",
            studentName = "Autre Élève",
            amount = 5000,
            appliedAmount = 5000,
            creditAmount = 0,
            date = "2026-10-29",
            method = "Espèces",
            paperReceipt = "009"
        )
        val payload = FullBackupPayload(
            application = "CAP SAVOIR MANAGER",
            version = 4,
            students = listOf(student),
            operations = OperationsLedger(charges = listOf(charge), payments = listOf(payment))
        )
        BackupValidator.validatePayload(payload)
    }

    @Test
    fun `csv export includes utf8 bom, semicolon separator, and neutralizes formula injection`() {
        assertEquals("\"'=cmd|'/C calc'!A0\"", CapSavoirConstants.sanitizeCsvCell("=cmd|'/C calc'!A0"))
        assertEquals("\"'+SUM(A1:A2)\"", CapSavoirConstants.sanitizeCsvCell("+SUM(A1:A2)"))
        assertEquals("\"'-1234\"", CapSavoirConstants.sanitizeCsvCell("-1234"))
        assertEquals("\"'@IMPORTXML\"", CapSavoirConstants.sanitizeCsvCell("@IMPORTXML"))

        val csv = BackupValidator.buildCsvExport(
            listOf(
                StudentRecord(
                    id = "1",
                    name = "Kouadio Jean",
                    level = "6e",
                    parent = "=MALICIOUS()",
                    phone = "0700000000",
                    group = "G2",
                    startDate = "2026-10-05"
                )
            )
        )
        assertTrue(csv.startsWith("\uFEFF\"Nom complet\";\"Niveau\""))
        assertTrue(csv.contains("\"Kouadio Jean\";\"6e\";\"'=MALICIOUS()\""))
        assertTrue(csv.contains("\"05-10-2026\""))
    }
}
