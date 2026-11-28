package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.BackupValidator
import com.example.domain.CapSavoirConstants
import com.example.ui.CapSavoirUiState
import com.example.ui.CapSavoirViewModel
import com.example.ui.RestoreFlowState
import com.example.ui.components.AvatarMonogram
import com.example.ui.components.CapTextField
import com.example.ui.components.StatusPill
import com.example.ui.theme.CapArchivedBg
import com.example.ui.theme.CapArchivedText
import com.example.ui.theme.CapBorder
import com.example.ui.theme.CapCanvas
import com.example.ui.theme.CapDanger
import com.example.ui.theme.CapDangerBg
import com.example.ui.theme.CapDangerText
import com.example.ui.theme.CapGreenText
import com.example.ui.theme.CapLavender
import com.example.ui.theme.CapLavenderText
import com.example.ui.theme.CapMistBlue
import com.example.ui.theme.CapMuted
import com.example.ui.theme.CapNavy
import com.example.ui.theme.CapSuccessBg
import com.example.ui.theme.CapSuccessText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CapSavoirDialogs(
    uiState: CapSavoirUiState,
    viewModel: CapSavoirViewModel
) {
    // 1. Individual Student Details Dialog (with financial summary & group history)
    val selectedStudent = uiState.selectedStudentId?.let { id ->
        uiState.students.firstOrNull { it.id == id }
    }
    if (selectedStudent != null) {
        val levelHistory = selectedStudent.levelHistory.sortedBy { it.effectiveFrom }
        val groupHistory = uiState.ledger.groupAssignments
            .filter { it.studentId == selectedStudent.id }
            .sortedBy { it.effectiveFrom }

        val completedSessions = uiState.attendance.filter { record ->
            record.sessionStatus == "completed" && record.entries.any { it.studentId == selectedStudent.id }
        }
        val studentEntries = completedSessions.flatMap { rec ->
            rec.entries.filter { it.studentId == selectedStudent.id }
        }
        val present = studentEntries.count { it.status == "present" }
        val absent = studentEntries.count { it.status == "absent" }
        val late = studentEntries.count { it.status == "late" }
        val excused = studentEntries.count { it.status == "excused" }

        val financial = CapSavoirConstants.computeStudentFinancialSummary(
            student = selectedStudent,
            ledger = uiState.ledger,
            balanceForCharge = BackupValidator::chargeBalance,
            balanceForCredit = BackupValidator::creditBalance
        )
        val payments = uiState.ledger.payments
            .filter { it.studentId == selectedStudent.id }
            .sortedByDescending { it.date }
        val refunds = uiState.ledger.refunds.filter { it.studentId == selectedStudent.id }
        val totalPaid = payments.filter { !it.cancelled }.sumOf { it.amount }
        val totalRefunded = refunds.sumOf { it.amount }

        AlertDialog(
            onDismissRequest = viewModel::closeStudentDetails,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AvatarMonogram(
                        name = selectedStudent.name,
                        containerColor = if (selectedStudent.archived) CapArchivedBg else CapMistBlue,
                        contentColor = if (selectedStudent.archived) CapArchivedText else CapNavy
                    )
                    Column {
                        Text(selectedStudent.name, style = MaterialTheme.typography.titleLarge, color = CapNavy)
                        Text("Fiche individuelle", style = MaterialTheme.typography.labelSmall, color = CapMuted)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(selectedStudent.level, CapMistBlue, CapNavy)
                        StatusPill(selectedStudent.group, CapLavender, CapLavenderText)
                        StatusPill(
                            text = if (selectedStudent.archived) "Archivé" else "Actif",
                            bgColor = if (selectedStudent.archived) CapArchivedBg else CapSuccessBg,
                            textColor = if (selectedStudent.archived) CapArchivedText else CapSuccessText
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CapCanvas,
                        border = BorderStroke(1.dp, CapBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DetailLine("Date de début", CapSavoirConstants.formatDate(selectedStudent.startDate))
                            DetailLine(
                                "Frais d'inscription",
                                if (selectedStudent.registrationExempted) "Exonérés" else CapSavoirConstants.formatMoney(uiState.settings.registrationFee)
                            )
                            DetailLine("Parent / responsable", selectedStudent.parent.ifBlank { "Non renseigné" })
                            DetailLine("Téléphone", selectedStudent.phone.ifBlank { "Non renseigné" })
                            DetailLine(
                                "Date de création",
                                if (selectedStudent.createdAt.isNotBlank()) CapSavoirConstants.formatDate(selectedStudent.createdAt)
                                else "Non renseignée"
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (financial.totalRemainingDue > 0) CapDangerBg.copy(alpha = 0.55f) else CapSuccessBg.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, CapBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Synthèse financière individuelle", style = MaterialTheme.typography.titleSmall, color = CapNavy, fontWeight = FontWeight.Bold)
                            DetailLine("Total facturé", CapSavoirConstants.formatMoney(financial.totalCharged))
                            DetailLine("Total encaissé (imputé)", CapSavoirConstants.formatMoney(financial.totalPaidApplied))
                            DetailLine("Crédits / avoirs disponibles", CapSavoirConstants.formatMoney(financial.totalCreditsAvailable))
                            Text(
                                text = "Reste dû : ${CapSavoirConstants.formatMoney(financial.totalRemainingDue)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (financial.totalRemainingDue > 0) CapDangerText else CapGreenText
                            )
                        }
                    }

                    HorizontalDivider(color = CapBorder)
                    Text("Historique des groupes", style = MaterialTheme.typography.titleSmall, color = CapNavy)
                    if (groupHistory.isEmpty()) {
                        Text(
                            "${selectedStudent.group} — depuis le ${CapSavoirConstants.formatDate(selectedStudent.startDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CapMuted
                        )
                    } else {
                        groupHistory.forEach { ga ->
                            val reasonText = if (ga.reason.isNotBlank()) " (${ga.reason})" else ""
                            Text(
                                "${ga.groupCode} — à partir du ${CapSavoirConstants.formatDate(ga.effectiveFrom)}$reasonText",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    HorizontalDivider(color = CapBorder)
                    Text("Historique des niveaux", style = MaterialTheme.typography.titleSmall, color = CapNavy)
                    if (levelHistory.isEmpty()) {
                        Text("Aucun historique de changement de niveau enregistré.", style = MaterialTheme.typography.bodySmall, color = CapMuted)
                    } else {
                        levelHistory.forEach { change ->
                            Text(
                                "${change.level.ifBlank { "Niveau non renseigné" }} — à partir du ${CapSavoirConstants.formatDate(change.effectiveFrom)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    HorizontalDivider(color = CapBorder)
                    Text("Historique des présences", style = MaterialTheme.typography.titleSmall, color = CapNavy)
                    Text(
                        text = if (completedSessions.isNotEmpty()) {
                            "Séances réalisées : ${completedSessions.size} — présents $present, absents $absent, retards $late, excusés $excused."
                        } else {
                            "Présences : aucune séance réalisée enregistrée."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    completedSessions.take(5).forEach { rec ->
                        val entry = rec.entries.firstOrNull { it.studentId == selectedStudent.id }
                        if (entry != null) {
                            val reason = if (entry.reason.isNotBlank()) " · ${CapSavoirConstants.attendanceReasonLabel(entry.reason)}" else ""
                            Text(
                                "${CapSavoirConstants.formatDate(rec.date)} · ${rec.group} · ${CapSavoirConstants.attendanceStatusLabel(entry.status)}$reason",
                                style = MaterialTheme.typography.bodySmall,
                                color = CapMuted
                            )
                        }
                    }

                    HorizontalDivider(color = CapBorder)
                    Text("Historique des paiements", style = MaterialTheme.typography.titleSmall, color = CapNavy)
                    Text(
                        text = if (payments.isNotEmpty()) {
                            "Paiements valides : ${CapSavoirConstants.formatMoney(totalPaid)} · remboursements : ${CapSavoirConstants.formatMoney(totalRefunded)}."
                        } else {
                            "Aucun paiement enregistré."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    payments.forEach { p ->
                        val ref = if (p.reference.isNotBlank()) " · réf. ${p.reference}" else ""
                        val paper = if (p.paperReceipt.isNotBlank()) " · reçu papier ${p.paperReceipt}" else ""
                        val seq = if (p.digitalReceiptNumber.isNotBlank()) " · N° ${p.digitalReceiptNumber}" else ""
                        val statusTag = if (p.cancelled) " [ANNULÉ]" else ""
                        Text(
                            "${CapSavoirConstants.formatDate(p.date)} · ${CapSavoirConstants.formatMoney(p.amount)} · ${p.method.ifBlank { "moyen non renseigné" }}$seq$ref$paper$statusTag",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (p.cancelled) CapDanger else CapMuted
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::closeStudentDetails) {
                    Text("Fermer", color = CapNavy, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // 2. Attendance Detail / Revisions Dialog
    val attendanceDialog = uiState.attendanceDialog
    if (attendanceDialog != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissAttendanceDialog,
            title = {
                Text(attendanceDialog.title, style = MaterialTheme.typography.titleLarge, color = CapNavy)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (attendanceDialog.lines.isEmpty()) {
                        Text("Aucun détail enregistré pour cette séance.", style = MaterialTheme.typography.bodyMedium, color = CapMuted)
                    } else {
                        attendanceDialog.lines.forEach { line ->
                            Text(line, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissAttendanceDialog) {
                    Text("Fermer", color = CapNavy, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // 3. Compensatory Payment Cancellation Dialog
    val cancelPayment = uiState.pendingCancelPayment
    if (cancelPayment != null) {
        var cancelReason by remember(cancelPayment.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = viewModel::dismissCancelPayment,
            title = { Text("Annulation compensatoire", color = CapDanger) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Le paiement de ${CapSavoirConstants.formatMoney(cancelPayment.amount)} pour ${cancelPayment.studentName} (${CapSavoirConstants.formatDate(cancelPayment.date)}) restera visible dans le journal et l'audit comme annulé, sans suppression physique.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CapNavy
                    )
                    CapTextField(
                        value = cancelReason,
                        onValueChange = { cancelReason = it },
                        label = "Motif obligatoire de l'annulation",
                        placeholder = "Erreur de saisie, doublon, etc."
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.confirmCancelPayment(cancelReason) },
                    enabled = cancelReason.isNotBlank()
                ) {
                    Text("Confirmer l'annulation", color = CapDanger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissCancelPayment) {
                    Text("Fermer", color = CapMuted)
                }
            }
        )
    }

    // 4. Legacy Reconciliation Confirmation Dialog
    val pendingReconciliation = uiState.pendingReconciliation
    if (pendingReconciliation != null) {
        val openingMsg = if (pendingReconciliation.openingBalance > 0) {
            "Un solde d'ouverture manuel de ${pendingReconciliation.openingBalance} FCFA sera enregistré avec la référence « ${pendingReconciliation.evidence} ». "
        } else {
            "Aucun solde d'ouverture manuel ne sera créé. "
        }
        val regMsg = if (pendingReconciliation.registrationStatus == "due") {
            "Les frais d'inscription de ${CapSavoirConstants.formatMoney(uiState.settings.registrationFee)} seront créés comme montant dû. "
        } else {
            "Les frais d'inscription seront marqués comme déjà réglés ou exonérés, sans créer de transaction. "
        }
        AlertDialog(
            onDismissRequest = viewModel::dismissLegacyReconciliation,
            title = { Text("Confirmer le rapprochement", color = CapNavy) },
            text = {
                Text(
                    "Le rapprochement n'ajoutera aucune ancienne échéance automatiquement. La facturation périodique commencera le ${CapSavoirConstants.formatDate(pendingReconciliation.firstBillPeriod)}. $openingMsg$regMsg Confirmez-vous l'exactitude de ce rapprochement ?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmLegacyReconciliation) {
                    Text("Confirmer", color = CapNavy, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissLegacyReconciliation) {
                    Text("Annuler", color = CapMuted)
                }
            }
        )
    }

    // 5. Two-step Restore Confirmation Dialogs
    when (val restoreState = uiState.restoreState) {
        is RestoreFlowState.ConfirmPreRestoreRetained -> {
            AlertDialog(
                onDismissRequest = viewModel::cancelRestore,
                title = { Text("Sauvegarde préalable créée", color = CapNavy) },
                text = {
                    Text(
                        "La sauvegarde préalable complète (élèves, présences et opérations) a été préparée, vérifiée et enregistrée. Confirmez que vous avez conservé le fichier sur votre appareil.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    TextButton(onClick = viewModel::confirmPreRestoreRetained) {
                        Text("J'ai conservé le fichier", color = CapNavy, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::cancelRestore) {
                        Text("Annuler", color = CapMuted)
                    }
                }
            )
        }

        is RestoreFlowState.ConfirmOverwrite -> {
            val imp = restoreState.imported
            AlertDialog(
                onDismissRequest = viewModel::cancelRestore,
                title = { Text("Confirmer la restauration ?", color = CapDanger) },
                text = {
                    Text(
                        "La sauvegarde contient ${imp.students.size} élève(s), ${imp.attendance.size} séance(s), ${imp.operations.payments.size} paiement(s), ${imp.operations.expenses.size} dépense(s) et ${imp.operations.prospects.size} prospect(s).\n\nLa restauration remplacera les registres locaux. Confirmez-vous ?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    TextButton(onClick = viewModel::confirmFinalRestore) {
                        Text("Remplacer et restaurer", color = CapDanger, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::cancelRestore) {
                        Text("Annuler", color = CapMuted)
                    }
                }
            )
        }

        else -> Unit
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Text(
        text = "$label : $value",
        style = MaterialTheme.typography.bodySmall,
        color = CapNavy
    )
}
