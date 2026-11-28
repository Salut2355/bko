package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.BackupValidator
import com.example.domain.CapSavoirConstants
import com.example.ui.CapSavoirUiState
import com.example.ui.CapSavoirViewModel
import com.example.ui.components.CapFilterPill
import com.example.ui.components.CapNavyButton
import com.example.ui.components.CapSecondaryButton
import com.example.ui.components.EditorialPageHeader
import com.example.ui.components.MetricCard
import com.example.ui.components.MetricTone
import com.example.ui.components.SectionHeader
import com.example.ui.components.SectionSurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CapAmber
import com.example.ui.theme.CapBorder
import com.example.ui.theme.CapDangerBg
import com.example.ui.theme.CapDangerText
import com.example.ui.theme.CapGreen
import com.example.ui.theme.CapMistBlue
import com.example.ui.theme.CapMuted
import com.example.ui.theme.CapNavy
import com.example.ui.theme.CapOrange
import com.example.ui.theme.CapSuccessBg
import com.example.ui.theme.CapSuccessText
import com.example.ui.theme.CapWarningBg
import com.example.ui.theme.CapWarningText
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    uiState: CapSavoirUiState,
    viewModel: CapSavoirViewModel,
    modifier: Modifier = Modifier
) {
    var periodFilter by rememberSaveable { mutableStateOf("all") }

    val todayMonth = remember {
        YearMonth.from(LocalDate.parse(CapSavoirConstants.todayAbidjanDate()))
    }
    val previousMonth = remember(todayMonth) { todayMonth.minusMonths(1) }

    fun matchesPeriod(isoDate: String): Boolean {
        if (periodFilter == "all") return true
        val prefix = when (periodFilter) {
            "current_month" -> todayMonth.toString()
            "previous_month" -> previousMonth.toString()
            else -> ""
        }
        return prefix.isNotEmpty() && isoDate.startsWith(prefix)
    }

    val periodPayments = uiState.activePayments.filter { matchesPeriod(it.date) }.sumOf { it.amount.toLong() }
    val periodInflows = uiState.ledger.inflows.filter { matchesPeriod(it.date) }.sumOf { it.amount.toLong() }
    val periodRefunds = uiState.ledger.refunds.filter { matchesPeriod(it.date) }.sumOf { it.amount.toLong() }
    val periodExpenses = uiState.ledger.expenses.filter { matchesPeriod(it.date) }.sumOf { it.amount.toLong() }
    val periodNet = periodPayments + periodInflows - periodRefunds - periodExpenses

    val periodSessions = uiState.attendance.filter { matchesPeriod(it.date) }
    val completedSessions = periodSessions.filter { it.sessionStatus == "completed" }
    val totalAttendanceRows = completedSessions.sumOf { it.entries.size }
    val presentAttendanceRows = completedSessions.sumOf { s -> s.entries.count { it.status == "present" || it.status == "late" } }
    val globalAttendanceRate = if (totalAttendanceRows > 0) (presentAttendanceRows * 100) / totalAttendanceRows else 0

    val totalActiveStudents = uiState.activeStudents.size.coerceAtLeast(1)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            EditorialPageHeader(
                eyebrow = "ANALYSES & EXPORTS SÉCURISÉS",
                title = "Rapports du centre",
                subtitle = "Synthèse financière réelle, impayés par niveau, assiduité par groupe et exports protégés.",
                modifier = Modifier.widthIn(max = 1120.dp)
            )
        }

        item {
            SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                SectionHeader(eyebrow = "PÉRIODE ANALYSÉE", title = "Filtrer la période")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "all" to "Tout l'historique",
                        "current_month" to "Ce mois",
                        "previous_month" to "Mois précédent"
                    ).forEach { (key, label) ->
                        CapFilterPill(
                            selected = periodFilter == key,
                            label = label,
                            onClick = { periodFilter = key },
                            modifier = Modifier.testTag("reports_period_$key")
                        )
                    }
                }
            }
        }

        item {
            FlowRow(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 3
            ) {
                MetricCard(
                    value = CapSavoirConstants.formatMoney(periodPayments),
                    label = "Encaissements validés",
                    tone = MetricTone.POSITIVE,
                    icon = Icons.Rounded.Payments,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    value = CapSavoirConstants.formatMoney(periodExpenses + periodRefunds),
                    label = "Dépenses & remboursements",
                    tone = MetricTone.WARNING,
                    icon = Icons.Rounded.ReceiptLong,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    value = CapSavoirConstants.formatMoney(periodNet),
                    label = "Résultat net période",
                    tone = if (periodNet >= 0) MetricTone.POSITIVE else MetricTone.DANGER,
                    icon = Icons.Rounded.AccountBalance,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    value = CapSavoirConstants.formatMoney(uiState.totalRemainingReceivables),
                    label = "Créances restantes à recouvrer",
                    tone = if (uiState.totalRemainingReceivables > 0) MetricTone.ACCENT else MetricTone.NEUTRAL,
                    icon = Icons.Rounded.PendingActions,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    value = CapSavoirConstants.formatMoney(uiState.availableCreditsTotal),
                    label = "Crédits / avoirs disponibles",
                    tone = MetricTone.NEUTRAL,
                    icon = Icons.Rounded.Savings,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    value = "$globalAttendanceRate %",
                    label = "Assiduité (${completedSessions.size} séances)",
                    tone = if (globalAttendanceRate >= 75) MetricTone.POSITIVE else MetricTone.WARNING,
                    icon = Icons.Rounded.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                SectionHeader(
                    eyebrow = "VENTILATION PAR NIVEAU",
                    title = "Effectifs et restes dus par classe"
                )
                CapSavoirConstants.LEVELS.forEach { lvl ->
                    val studentsInLevel = uiState.activeStudents.filter { it.level == lvl }
                    val ids = studentsInLevel.map { it.id }.toSet()
                    val unpaid = uiState.ledger.charges
                        .filter { !it.cancelled && it.studentId in ids }
                        .sumOf { BackupValidator.chargeBalance(uiState.ledger, it).toLong() }
                    val share = (studentsInLevel.size.toFloat() / totalActiveStudents.toFloat()).coerceIn(0f, 1f)
                    HorizontalDivider(color = CapBorder)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(lvl, style = MaterialTheme.typography.titleSmall, color = CapNavy, fontWeight = FontWeight.Bold)
                                Text("${studentsInLevel.size} élève(s) actif(s)", style = MaterialTheme.typography.bodySmall, color = CapMuted)
                            }
                            if (unpaid > 0) {
                                StatusPill("Impayés : ${CapSavoirConstants.formatMoney(unpaid)}", CapDangerBg, CapDangerText)
                            } else {
                                StatusPill("À jour", CapSuccessBg, CapSuccessText)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { share },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = CapOrange,
                            trackColor = CapMistBlue.copy(alpha = 0.6f),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        item {
            SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                SectionHeader(
                    eyebrow = "ASSIDUITÉ PAR GROUPE",
                    title = "Séances et présence"
                )
                val activeGroups = uiState.groupConfigs.filter { it.active }
                activeGroups.forEach { cfg ->
                    val keys = (cfg.legacyKeys + cfg.code).toSet()
                    val countStudents = uiState.activeStudents.count { it.group in keys }
                    val grpSessions = completedSessions.filter { it.group in keys }
                    val grpTotal = grpSessions.sumOf { it.entries.size }
                    val grpPresent = grpSessions.sumOf { s -> s.entries.count { it.status == "present" || it.status == "late" } }
                    val rate = if (grpTotal > 0) (grpPresent * 100) / grpTotal else null
                    HorizontalDivider(color = CapBorder)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${cfg.code} · ${cfg.label}", style = MaterialTheme.typography.titleSmall, color = CapNavy, fontWeight = FontWeight.Bold)
                                Text("$countStudents élève(s) · ${grpSessions.size} séance(s) réalisée(s)", style = MaterialTheme.typography.bodySmall, color = CapMuted)
                            }
                            StatusPill(
                                text = if (rate != null) "$rate %" else "Aucune séance",
                                bgColor = when {
                                    rate == null -> CapMistBlue
                                    rate >= 75 -> CapSuccessBg
                                    else -> CapWarningBg
                                },
                                textColor = when {
                                    rate == null -> CapNavy
                                    rate >= 75 -> CapSuccessText
                                    else -> CapWarningText
                                }
                            )
                        }
                        if (rate != null) {
                            LinearProgressIndicator(
                                progress = { (rate / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = if (rate >= 75) CapGreen else CapAmber,
                                trackColor = CapMistBlue.copy(alpha = 0.6f),
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionSurfaceCard(
                modifier = Modifier.widthIn(max = 1120.dp),
                containerColor = CapMistBlue.copy(alpha = 0.36f)
            ) {
                SectionHeader(
                    eyebrow = "EXPORTS CSV & SAUVEGARDE",
                    title = "Exporter les données",
                    subtitle = "Les exports CSV neutralisent les formules (=, +, -, @) et utilisent UTF-8 avec séparateur point-virgule."
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CapSecondaryButton(
                        text = "Exporter Élèves (CSV)",
                        icon = Icons.Rounded.TableView,
                        onClick = viewModel::requestCsvExport,
                        modifier = Modifier.testTag("reports_export_students_csv")
                    )
                    CapSecondaryButton(
                        text = "Exporter Journal Financier (CSV)",
                        icon = Icons.Rounded.TableView,
                        onClick = viewModel::requestFinancialCsvExport,
                        modifier = Modifier.testTag("reports_export_finance_csv")
                    )
                    CapSecondaryButton(
                        text = "Exporter Impayés (CSV)",
                        icon = Icons.Rounded.TableView,
                        onClick = viewModel::requestUnpaidCsvExport,
                        modifier = Modifier.testTag("reports_export_unpaid_csv")
                    )
                    CapNavyButton(
                        text = "Sauvegarde Complète (JSON)",
                        icon = Icons.Rounded.Download,
                        onClick = viewModel::requestBackupExport,
                        modifier = Modifier.testTag("reports_export_json")
                    )
                }
            }
        }
    }
}
