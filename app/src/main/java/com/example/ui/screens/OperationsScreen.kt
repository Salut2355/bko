package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PaymentRecord
import com.example.data.repository.BackupValidator
import com.example.domain.CapSavoirConstants
import com.example.ui.CapSavoirUiState
import com.example.ui.CapSavoirViewModel
import com.example.ui.FinanceTab
import com.example.ui.OperationsPanel
import com.example.ui.components.CapDropdownField
import com.example.ui.components.CapFilterPill
import com.example.ui.components.CapNavyButton
import com.example.ui.components.CapSearchField
import com.example.ui.components.CapSecondaryButton
import com.example.ui.components.DisclosureCard
import com.example.ui.components.EditorialPageHeader
import com.example.ui.components.EmptyStateCopy
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.MetricCard
import com.example.ui.components.MetricTone
import com.example.ui.components.SectionHeader
import com.example.ui.components.SectionSurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CapBorder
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
import com.example.ui.theme.CapSurface
import com.example.ui.theme.CapWarningBg
import com.example.ui.theme.CapWarningText

private data class JournalEntryItem(
    val id: String,
    val type: String,
    val kind: String,
    val date: String,
    val subject: String,
    val amount: Int,
    val metaLines: List<String>,
    val searchText: String,
    val paymentRecord: PaymentRecord? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OperationsScreen(
    uiState: CapSavoirUiState,
    viewModel: CapSavoirViewModel,
    modifier: Modifier = Modifier
) {
    val ledger = uiState.ledger
    var opsSearch by rememberSaveable { mutableStateOf("") }
    var opsTypeFilter by rememberSaveable { mutableStateOf("all") }
    var expenseSearch by rememberSaveable { mutableStateOf("") }
    var chargeFilter by rememberSaveable { mutableStateOf("unpaid") }

    val journalEntries = remember(ledger, uiState.settings.receiptPrefix) {
        buildList {
            ledger.payments.forEach { item ->
                val seq = if (item.digitalReceiptNumber.isNotBlank()) "${uiState.settings.receiptPrefix}-${item.digitalReceiptNumber}" else ""
                val meta = buildList {
                    if (seq.isNotBlank()) add("Reçu : $seq")
                    if (item.method.isNotBlank()) add("Moyen : ${item.method}")
                    if (item.reference.isNotBlank()) add("Référence : ${item.reference}")
                    if (item.paperReceipt.isNotBlank()) add("Papier : ${item.paperReceipt}")
                    if ((item.creditAmount ?: 0) > 0) add("Crédit créé : ${CapSavoirConstants.formatMoney(item.creditAmount!!)}")
                    if (item.cancelled) add("ANNULÉ : ${item.cancellationReason.orEmpty()}")
                }
                add(
                    JournalEntryItem(
                        id = "pay_${item.id}",
                        type = "payment",
                        kind = if (item.cancelled) "Paiement annulé" else "Paiement reçu",
                        date = item.date,
                        subject = item.studentName.ifBlank { "Opération" },
                        amount = item.amount,
                        metaLines = meta,
                        searchText = listOf("Paiement", seq, item.studentName, item.method, item.reference, item.paperReceipt, item.amount.toString())
                            .filter { it.isNotBlank() }.joinToString(" ").lowercase(),
                        paymentRecord = item
                    )
                )
            }
            ledger.refunds.forEach { item ->
                val meta = buildList {
                    if (!item.method.isNullOrBlank()) add("Moyen : ${item.method}")
                    if (item.reference.isNotBlank()) add("Référence : ${item.reference}")
                    if (!item.reason.isNullOrBlank()) add("Motif : ${item.reason}")
                }
                add(
                    JournalEntryItem(
                        id = "ref_${item.id}",
                        type = "refund",
                        kind = "Remboursement",
                        date = item.date,
                        subject = item.studentName.ifBlank { "Opération" },
                        amount = item.amount,
                        metaLines = meta,
                        searchText = listOf("Remboursement", item.studentName, item.method.orEmpty(), item.reference, item.reason.orEmpty(), item.amount.toString())
                            .filter { it.isNotBlank() }.joinToString(" ").lowercase()
                    )
                )
            }
            ledger.creditApplications.forEach { item ->
                val studentName = uiState.students.firstOrNull { it.id == item.studentId }?.name ?: "Élève"
                add(
                    JournalEntryItem(
                        id = "cred_${item.id}",
                        type = "credit",
                        kind = "Crédit appliqué",
                        date = item.appliedAt.take(10),
                        subject = studentName,
                        amount = item.amount,
                        metaLines = emptyList(),
                        searchText = listOf("Crédit appliqué", studentName, item.amount.toString()).joinToString(" ").lowercase()
                    )
                )
            }
            ledger.expenses.forEach { item ->
                val meta = buildList {
                    if (item.method.isNotBlank()) add("Moyen : ${item.method}")
                    if (item.category.isNotBlank()) add("Catégorie : ${item.category}")
                }
                add(
                    JournalEntryItem(
                        id = "exp_${item.id}",
                        type = "expense",
                        kind = "Dépense — ${item.label}",
                        date = item.date,
                        subject = item.label,
                        amount = item.amount,
                        metaLines = meta,
                        searchText = listOf("Dépense", item.label, item.category, item.method, item.amount.toString())
                            .filter { it.isNotBlank() }.joinToString(" ").lowercase()
                    )
                )
            }
            ledger.inflows.forEach { item ->
                add(
                    JournalEntryItem(
                        id = "inf_${item.id}",
                        type = "inflow",
                        kind = "Autre entrée — ${item.label}",
                        date = item.date,
                        subject = item.label,
                        amount = item.amount,
                        metaLines = if (item.source.isNotBlank()) listOf("Origine : ${item.source}") else emptyList(),
                        searchText = listOf("Autre entrée", item.label, item.source, item.amount.toString())
                            .filter { it.isNotBlank() }.joinToString(" ").lowercase()
                    )
                )
            }
        }.sortedByDescending { it.date }
    }

    val filteredJournal = remember(journalEntries, opsSearch, opsTypeFilter) {
        val q = opsSearch.trim().lowercase()
        journalEntries.filter { entry ->
            (opsTypeFilter == "all" || entry.type == opsTypeFilter) &&
                (q.isEmpty() || entry.searchText.contains(q))
        }
    }

    val filteredExpenses = remember(ledger.expenses, expenseSearch) {
        val q = expenseSearch.trim().lowercase()
        ledger.expenses.filter { item ->
            q.isEmpty() || listOf(item.label, item.category, item.method, item.reference, item.evidence, item.date, item.amount.toString())
                .filter { it.isNotBlank() }.joinToString(" ").lowercase().contains(q)
        }
    }

    val filteredCharges = remember(ledger, chargeFilter) {
        val today = CapSavoirConstants.todayAbidjanDate()
        ledger.charges.filter { !it.cancelled }.filter { charge ->
            val bal = BackupValidator.chargeBalance(ledger, charge)
            when (chargeFilter) {
                "unpaid" -> bal > 0
                "overdue" -> bal > 0 && charge.graceUntil.isNotBlank() && charge.graceUntil < today
                else -> true
            }
        }.sortedByDescending { it.dueDate }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                EditorialPageHeader(
                    eyebrow = "ENCAISSEMENTS · FACTURATION · TRÉSORERIE",
                    title = "Finances",
                    subtitle = "Les montants reflètent les opérations vérifiées. Toute correction passe par remboursement ou annulation compensatoire."
                )

                if (uiState.operationsMessage.isNotBlank()) {
                    InlineStatusBanner(message = uiState.operationsMessage, isError = uiState.operationsIsError)
                }

                // 5 KPI cards with icons
                val summaryItems = listOf(
                    Triple(CapSavoirConstants.formatMoney(uiState.receivedPaymentsTotal), "Paiements valides", MetricTone.POSITIVE to Icons.Rounded.Payments),
                    Triple(CapSavoirConstants.formatMoney(uiState.totalRemainingReceivables), "Reste à recouvrer", MetricTone.WARNING to Icons.Rounded.PendingActions),
                    Triple(CapSavoirConstants.formatMoney(uiState.availableCreditsTotal), "Crédits disponibles", MetricTone.NEUTRAL to Icons.Rounded.Savings),
                    Triple(CapSavoirConstants.formatMoney(uiState.expensesTotal), "Dépenses décaissées", MetricTone.NEUTRAL to Icons.Rounded.ReceiptLong),
                    Triple(CapSavoirConstants.formatMoney(uiState.cashBalance), "Trésorerie nette", MetricTone.ACCENT to Icons.Rounded.AccountBalance)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 3
                ) {
                    summaryItems.forEach { (value, label, toneAndIcon) ->
                        MetricCard(
                            value = value,
                            label = label,
                            tone = toneAndIcon.first,
                            icon = toneAndIcon.second,
                            modifier = Modifier.weight(1f, fill = true)
                        )
                    }
                }

                // 5 Finance Sub-Tabs as sleek pill tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        FinanceTab.PAYMENTS to "Paiements & avoirs",
                        FinanceTab.CHARGES to "Facturation & échéances",
                        FinanceTab.REFUNDS to "Remboursements",
                        FinanceTab.TREASURY to "Dépenses & entrées",
                        FinanceTab.JOURNAL to "Journal financier"
                    )
                    tabs.forEach { (tab, label) ->
                        val selected = uiState.activeFinanceTab == tab
                        CapFilterPill(
                            selected = selected,
                            label = label,
                            onClick = { viewModel.selectFinanceTab(tab) },
                            modifier = Modifier.testTag("finance_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // TAB 1: Payments & Credits
        if (uiState.activeFinanceTab == FinanceTab.PAYMENTS) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1120.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!uiState.canEditFinances) {
                        InlineStatusBanner("Mode consultation : rôle Enseignant ne peut pas saisir d'encaissement.", isWarning = true)
                    } else {
                        PaymentFormPanel(uiState, viewModel)
                        CreditApplicationFormPanel(uiState, viewModel)
                    }
                }
            }
        }

        // TAB 2: Charges & Legacy Reconciliation
        if (uiState.activeFinanceTab == FinanceTab.CHARGES) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1120.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.canEditFinances) {
                        CapNavyButton(
                            text = "Préparer les échéances selon les tarifs paramétrés",
                            onClick = viewModel::prepareCharges,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prepare_charges_button")
                        )
                        DisclosureCard(
                            title = "Rapprocher manuellement les anciens élèves",
                            subtitle = "${uiState.pendingLegacyStudents.size} en attente",
                            expanded = uiState.expandedOperationsPanel == OperationsPanel.RECONCILIATION,
                            onToggle = { viewModel.toggleOperationsPanel(OperationsPanel.RECONCILIATION) },
                            testTag = "panel_reconciliation"
                        ) {
                            if (uiState.pendingLegacyStudents.isEmpty()) {
                                EmptyStateCopy("Aucun ancien élève en attente de rapprochement.")
                            } else {
                                uiState.pendingLegacyStudents.forEach { student ->
                                    LegacyReconciliationRow(
                                        student = student,
                                        registrationFee = uiState.settings.registrationFee,
                                        onConfirmRequest = { regStatus, openingAmt, evidence, checked ->
                                            viewModel.requestLegacyReconciliationConfirm(student, regStatus, openingAmt, evidence, checked)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    SectionSurfaceCard {
                        SectionHeader("SUIVI DES ÉCHÉANCES", "Facturation et impayés")
                        CapDropdownField(
                            label = "Filtrer les échéances",
                            selectedValue = chargeFilter,
                            options = listOf(
                                "unpaid" to "Échéances non soldées",
                                "overdue" to "Échéances en retard (délai de grâce dépassé)",
                                "all" to "Toutes les échéances"
                            ),
                            onSelect = { chargeFilter = it }
                        )
                        if (filteredCharges.isEmpty()) {
                            EmptyStateCopy("Aucune échéance dans cette vue.")
                        }
                    }
                }
            }
            items(filteredCharges, key = { "chg_${it.id}" }) { charge ->
                val bal = BackupValidator.chargeBalance(ledger, charge)
                val isOverdue = bal > 0 && charge.graceUntil.isNotBlank() && charge.graceUntil < CapSavoirConstants.todayAbidjanDate()
                Card(
                    modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CapSurface),
                    border = BorderStroke(1.dp, CapBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${charge.studentName} · ${charge.label}", style = MaterialTheme.typography.titleSmall, color = CapNavy, fontWeight = FontWeight.Bold)
                            Text(
                                "Montant : ${CapSavoirConstants.formatMoney(charge.amount)} · Échéance : ${CapSavoirConstants.formatDate(charge.dueDate)} · Grâce : ${CapSavoirConstants.formatDate(charge.graceUntil)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CapMuted
                            )
                        }
                        if (bal == 0) {
                            StatusPill("Soldé", CapSuccessBg, CapSuccessText)
                        } else if (isOverdue) {
                            StatusPill("Retard ${CapSavoirConstants.formatMoney(bal)}", CapDangerBg, CapDangerText)
                        } else {
                            StatusPill("Dû ${CapSavoirConstants.formatMoney(bal)}", CapWarningBg, CapWarningText)
                        }
                    }
                }
            }
        }

        // TAB 3: Refunds
        if (uiState.activeFinanceTab == FinanceTab.REFUNDS) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.canEditFinances) {
                        RefundFormPanel(uiState, viewModel)
                    }
                    SectionSurfaceCard {
                        SectionHeader("HISTORIQUE", "Remboursements (${ledger.refunds.size})")
                        if (ledger.refunds.isEmpty()) EmptyStateCopy("Aucun remboursement enregistré.")
                    }
                }
            }
            items(ledger.refunds.sortedByDescending { it.date }, key = { "ref_tab_${it.id}" }) { ref ->
                Card(
                    modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CapSurface),
                    border = BorderStroke(1.dp, CapBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(CapWarningBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Autorenew, contentDescription = null, tint = CapWarningText, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${ref.studentName} — ${CapSavoirConstants.formatMoney(ref.amount)}", style = MaterialTheme.typography.titleSmall, color = CapNavy, fontWeight = FontWeight.Bold)
                            Text(
                                "${CapSavoirConstants.formatDate(ref.date)} · ${ref.method.orEmpty()} · Motif : ${ref.reason.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CapMuted
                            )
                        }
                    }
                }
            }
        }

        // TAB 4: Expenses & Other Inflows
        if (uiState.activeFinanceTab == FinanceTab.TREASURY) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.canEditFinances) {
                        ExpenseFormPanel(uiState, viewModel)
                        InflowFormPanel(uiState, viewModel)
                    }
                    SectionSurfaceCard {
                        SectionHeader("DÉCAISSEMENTS SAISIS", "Dépenses (${ledger.expenses.size})")
                        CapSearchField(
                            value = expenseSearch,
                            onValueChange = { expenseSearch = it },
                            label = "Rechercher une dépense",
                            placeholder = "Libellé, catégorie, moyen",
                            testTag = "expense_search_input"
                        )
                        if (filteredExpenses.isEmpty()) EmptyStateCopy("Aucune dépense correspondante.")
                    }
                }
            }
            items(filteredExpenses, key = { "exp_card_${it.id}" }) { expense ->
                Card(
                    modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CapSurface),
                    border = BorderStroke(1.dp, CapBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(CapDangerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = CapDangerText, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(expense.label, style = MaterialTheme.typography.titleMedium, color = CapNavy)
                            Text(
                                "${CapSavoirConstants.formatDate(expense.date)} · ${expense.category} · Moyen : ${expense.method}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CapMuted
                            )
                        }
                        Text(
                            text = "−${CapSavoirConstants.formatMoney(expense.amount)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CapDanger,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // TAB 5: Unified Financial Journal
        if (uiState.activeFinanceTab == FinanceTab.JOURNAL) {
            item {
                SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                    SectionHeader("JOURNAL UNIFIÉ", "Historique complet des opérations")
                    CapSearchField(
                        value = opsSearch,
                        onValueChange = { opsSearch = it },
                        label = "Rechercher une opération",
                        placeholder = "Élève, reçu, référence, montant",
                        testTag = "operations_search_input"
                    )
                    CapDropdownField(
                        label = "Type d’opération",
                        selectedValue = opsTypeFilter,
                        options = listOf(
                            "all" to "Toutes",
                            "payment" to "Paiements",
                            "refund" to "Remboursements",
                            "credit" to "Crédits appliqués",
                            "expense" to "Dépenses",
                            "inflow" to "Autres entrées"
                        ),
                        onSelect = { opsTypeFilter = it },
                        testTag = "operations_type_filter"
                    )
                    if (filteredJournal.isEmpty()) EmptyStateCopy("Aucune opération enregistrée pour ces critères.")
                }
            }

            items(filteredJournal, key = { it.id }) { entry ->
                val isCancelled = entry.paymentRecord?.cancelled == true
                val (badgeBg, badgeFg, badgeIcon) = when {
                    isCancelled -> Triple(CapDangerBg, CapDangerText, Icons.Rounded.Block)
                    entry.type == "payment" || entry.type == "inflow" -> Triple(CapSuccessBg, CapGreenText, Icons.Rounded.ArrowDownward)
                    entry.type == "credit" -> Triple(CapLavender, CapLavenderText, Icons.Rounded.SwapHoriz)
                    entry.type == "refund" -> Triple(CapWarningBg, CapWarningText, Icons.Rounded.Autorenew)
                    else -> Triple(CapDangerBg, CapDangerText, Icons.Rounded.ArrowUpward)
                }
                Card(
                    modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = if (isCancelled) CapDangerBg.copy(alpha = 0.45f) else CapSurface),
                    border = BorderStroke(1.dp, if (isCancelled) CapDanger.copy(alpha = 0.35f) else CapBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(badgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(badgeIcon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.kind,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCancelled) CapDanger else CapNavy
                                )
                                Text(
                                    text = "${CapSavoirConstants.formatDate(entry.date)} · ${entry.subject}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CapMuted
                                )
                            }
                            if (isCancelled) {
                                StatusPill("Annulé", CapDangerBg, CapDangerText)
                            } else {
                                Text(
                                    text = CapSavoirConstants.formatMoney(entry.amount),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = badgeFg,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        if (entry.metaLines.isNotEmpty()) {
                            Text(
                                text = entry.metaLines.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = CapMuted
                            )
                        }
                        if (entry.paymentRecord != null) {
                            Spacer(Modifier.height(2.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CapSecondaryButton(
                                    text = "Imprimer reçu",
                                    icon = Icons.Rounded.Print,
                                    onClick = { viewModel.printPaymentReceipt(entry.paymentRecord) }
                                )
                                CapSecondaryButton(
                                    text = "Reçu JSON",
                                    icon = Icons.Rounded.Download,
                                    onClick = { viewModel.downloadPaymentReceipt(entry.paymentRecord) }
                                )
                                if (!entry.paymentRecord.cancelled && uiState.canEditFinances) {
                                    CapSecondaryButton(
                                        text = "Annuler",
                                        icon = Icons.Rounded.Block,
                                        onClick = { viewModel.requestCancelPayment(entry.paymentRecord) },
                                        modifier = Modifier.testTag("cancel_payment_${entry.paymentRecord.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
