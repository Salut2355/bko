package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.StudentRecord
import com.example.data.repository.BackupValidator
import com.example.domain.CapSavoirConstants
import com.example.ui.CapSavoirUiState
import com.example.ui.CapSavoirViewModel
import com.example.ui.OperationsPanel
import com.example.ui.components.CapDatePickerField
import com.example.ui.components.CapDropdownField
import com.example.ui.components.CapNavyButton
import com.example.ui.components.CapPrimaryButton
import com.example.ui.components.CapTextField
import com.example.ui.components.DisclosureCard
import com.example.ui.theme.CapBorder
import com.example.ui.theme.CapCream
import com.example.ui.theme.CapMuted
import com.example.ui.theme.CapNavy

@Composable
fun PaymentFormPanel(uiState: CapSavoirUiState, viewModel: CapSavoirViewModel) {
    var studentId by rememberSaveable { mutableStateOf("") }
    var chargeId by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(CapSavoirConstants.todayAbidjanDate()) }
    var method by rememberSaveable { mutableStateOf("") }
    var reference by rememberSaveable { mutableStateOf("") }
    var receipt by rememberSaveable { mutableStateOf("") }
    var receiptVerified by rememberSaveable { mutableStateOf(false) }

    val studentOptions = listOf("" to "Choisir un élève") +
        uiState.activeStudents.map { it.id to "${it.name} — ${it.level}" }

    val chargeOptions = remember(uiState.ledger, studentId) {
        listOf("" to "Choisir une échéance") +
            uiState.ledger.charges
                .filter { it.studentId == studentId && !it.cancelled }
                .mapNotNull { charge ->
                    val bal = BackupValidator.chargeBalance(uiState.ledger, charge)
                    if (bal > 0) {
                        charge.id to "${charge.label} — ${CapSavoirConstants.formatMoney(bal)} restant (${CapSavoirConstants.formatDate(charge.dueDate)})"
                    } else null
                }
    }

    val nextNum = CapSavoirConstants.formatReceiptNumber(maxOf(10, uiState.settings.nextReceiptSequence))

    DisclosureCard(
        title = "Enregistrer un paiement reçu",
        subtitle = "Prochain reçu numérique : ${uiState.settings.receiptPrefix}-$nextNum",
        expanded = uiState.expandedOperationsPanel == OperationsPanel.PAYMENT,
        onToggle = { viewModel.toggleOperationsPanel(OperationsPanel.PAYMENT) },
        testTag = "panel_payment"
    ) {
        CapDropdownField(
            label = "Élève",
            selectedValue = studentId,
            options = studentOptions,
            onSelect = {
                studentId = it
                chargeId = ""
            },
            testTag = "payment_student_dropdown"
        )
        CapDropdownField(
            label = "Échéance à régler",
            selectedValue = chargeId,
            options = chargeOptions,
            onSelect = { chargeId = it },
            testTag = "payment_charge_dropdown"
        )
        CapTextField(
            value = amount,
            onValueChange = { amount = it },
            label = "Montant reçu (FCFA)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            testTag = "payment_amount_input"
        )
        CapDatePickerField(
            label = "Date d'encaissement",
            isoDate = date,
            onDateSelected = { date = it },
            testTag = "payment_date_picker"
        )
        CapDropdownField(
            label = "Moyen",
            selectedValue = method,
            options = listOf("" to "Choisir") + CapSavoirConstants.PAYMENT_METHODS.map { it to it },
            onSelect = { method = it },
            testTag = "payment_method_dropdown"
        )
        CapTextField(
            value = reference,
            onValueChange = { reference = it },
            label = "Référence opérateur (obligatoire pour paiement mobile)",
            testTag = "payment_reference_input"
        )
        CapTextField(
            value = receipt,
            onValueChange = { receipt = it },
            label = "N° reçu papier (facultatif, après vérification du cahier)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            testTag = "payment_paper_receipt_input"
        )
        if (receipt.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { receiptVerified = !receiptVerified },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = receiptVerified,
                    onCheckedChange = { receiptVerified = it },
                    colors = CheckboxDefaults.colors(checkedColor = CapNavy)
                )
                Text(
                    text = "Numéro contrôlé dans le cahier physique",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CapNavy
                )
            }
        }
        CapPrimaryButton(
            text = "Enregistrer l'encaissement",
            onClick = {
                viewModel.recordPayment(studentId, chargeId, amount, date, method, reference, receipt, receiptVerified) {
                    studentId = ""
                    chargeId = ""
                    amount = ""
                    date = CapSavoirConstants.todayAbidjanDate()
                    method = ""
                    reference = ""
                    receipt = ""
                    receiptVerified = false
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("submit_payment_button")
        )
    }
}

@Composable
fun RefundFormPanel(uiState: CapSavoirUiState, viewModel: CapSavoirViewModel) {
    var paymentId by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(CapSavoirConstants.todayAbidjanDate()) }
    var method by rememberSaveable { mutableStateOf("") }
    var reference by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }

    val paymentOptions = remember(uiState.ledger) {
        listOf("" to "Choisir le paiement") +
            uiState.activePayments.mapNotNull { payment ->
                val refunded = uiState.ledger.refunds.filter { it.paymentId == payment.id }.sumOf { it.amount }
                val available = payment.amount - refunded
                if (available > 0) {
                    payment.id to "${payment.studentName} — ${CapSavoirConstants.formatMoney(available)} disponibles (${CapSavoirConstants.formatDate(payment.date)})"
                } else null
            }
    }

    DisclosureCard(
        title = "Enregistrer un remboursement",
        expanded = uiState.expandedOperationsPanel == OperationsPanel.REFUND,
        onToggle = { viewModel.toggleOperationsPanel(OperationsPanel.REFUND) },
        testTag = "panel_refund"
    ) {
        CapDropdownField(
            label = "Paiement concerné",
            selectedValue = paymentId,
            options = paymentOptions,
            onSelect = { paymentId = it }
        )
        CapTextField(
            value = amount,
            onValueChange = { amount = it },
            label = "Montant remboursé (FCFA)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        CapDatePickerField(label = "Date", isoDate = date, onDateSelected = { date = it })
        CapDropdownField(
            label = "Moyen de remboursement",
            selectedValue = method,
            options = listOf("" to "Choisir") + CapSavoirConstants.PAYMENT_METHODS.map { it to it },
            onSelect = { method = it }
        )
        CapTextField(
            value = reference,
            onValueChange = { reference = it },
            label = "Référence opérateur (obligatoire pour remboursement mobile)"
        )
        CapTextField(value = reason, onValueChange = { reason = it }, label = "Motif")
        CapPrimaryButton(
            text = "Enregistrer le remboursement",
            onClick = {
                viewModel.recordRefund(paymentId, amount, date, method, reference, reason) {
                    paymentId = ""
                    amount = ""
                    date = CapSavoirConstants.todayAbidjanDate()
                    method = ""
                    reference = ""
                    reason = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun CreditApplicationFormPanel(uiState: CapSavoirUiState, viewModel: CapSavoirViewModel) {
    var creditId by rememberSaveable { mutableStateOf("") }
    var chargeId by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }

    val creditOptions = remember(uiState.ledger) {
        listOf("" to "Choisir un crédit") +
            uiState.ledger.credits.mapNotNull { credit ->
                val bal = BackupValidator.creditBalance(uiState.ledger, credit)
                if (bal > 0) credit.id to "${credit.studentName} — ${CapSavoirConstants.formatMoney(bal)}" else null
            }
    }

    val chargeOptions = remember(uiState.ledger, creditId) {
        val selectedCredit = uiState.ledger.credits.firstOrNull { it.id == creditId }
        listOf("" to "Choisir une échéance") +
            if (selectedCredit != null) {
                uiState.ledger.charges
                    .filter { it.studentId == selectedCredit.studentId && !it.cancelled }
                    .mapNotNull { charge ->
                        val bal = BackupValidator.chargeBalance(uiState.ledger, charge)
                        if (bal > 0) charge.id to "${charge.label} — ${CapSavoirConstants.formatMoney(bal)} restant" else null
                    }
            } else emptyList()
    }

    DisclosureCard(
        title = "Appliquer un crédit à une échéance",
        expanded = uiState.expandedOperationsPanel == OperationsPanel.CREDIT,
        onToggle = { viewModel.toggleOperationsPanel(OperationsPanel.CREDIT) },
        testTag = "panel_credit"
    ) {
        CapDropdownField(
            label = "Crédit disponible",
            selectedValue = creditId,
            options = creditOptions,
            onSelect = {
                creditId = it
                chargeId = ""
            }
        )
        CapDropdownField(
            label = "Échéance du même élève",
            selectedValue = chargeId,
            options = chargeOptions,
            onSelect = { chargeId = it }
        )
        CapTextField(
            value = amount,
            onValueChange = { amount = it },
            label = "Montant appliqué (FCFA)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        CapPrimaryButton(
            text = "Appliquer le crédit",
            onClick = {
                viewModel.applyCredit(creditId, chargeId, amount) {
                    creditId = ""
                    chargeId = ""
                    amount = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun ExpenseFormPanel(uiState: CapSavoirUiState, viewModel: CapSavoirViewModel) {
    var label by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(CapSavoirConstants.todayAbidjanDate()) }
    var method by rememberSaveable { mutableStateOf("") }

    DisclosureCard(
        title = "Enregistrer une dépense",
        expanded = uiState.expandedOperationsPanel == OperationsPanel.EXPENSE,
        onToggle = { viewModel.toggleOperationsPanel(OperationsPanel.EXPENSE) },
        testTag = "panel_expense"
    ) {
        CapTextField(value = label, onValueChange = { label = it }, label = "Libellé", testTag = "expense_label_input")
        CapTextField(value = category, onValueChange = { category = it }, label = "Catégorie", testTag = "expense_category_input")
        CapTextField(
            value = amount,
            onValueChange = { amount = it },
            label = "Montant décaissé (FCFA)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            testTag = "expense_amount_input"
        )
        CapDatePickerField(label = "Date de paiement", isoDate = date, onDateSelected = { date = it })
        CapTextField(value = method, onValueChange = { method = it }, label = "Moyen de paiement", testTag = "expense_method_input")
        CapPrimaryButton(
            text = "Enregistrer la dépense",
            onClick = {
                viewModel.recordExpense(label, category, amount, date, method) {
                    label = ""
                    category = ""
                    amount = ""
                    date = CapSavoirConstants.todayAbidjanDate()
                    method = ""
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("submit_expense_button")
        )
    }
}

@Composable
fun InflowFormPanel(uiState: CapSavoirUiState, viewModel: CapSavoirViewModel) {
    var label by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(CapSavoirConstants.todayAbidjanDate()) }
    var source by rememberSaveable { mutableStateOf("") }

    DisclosureCard(
        title = "Enregistrer une autre entrée encaissée",
        expanded = uiState.expandedOperationsPanel == OperationsPanel.INFLOW,
        onToggle = { viewModel.toggleOperationsPanel(OperationsPanel.INFLOW) },
        testTag = "panel_inflow"
    ) {
        CapTextField(value = label, onValueChange = { label = it }, label = "Libellé")
        CapTextField(
            value = amount,
            onValueChange = { amount = it },
            label = "Montant reçu (FCFA)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        CapDatePickerField(label = "Date d'encaissement", isoDate = date, onDateSelected = { date = it })
        CapTextField(value = source, onValueChange = { source = it }, label = "Origine")
        CapPrimaryButton(
            text = "Enregistrer l'entrée",
            onClick = {
                viewModel.recordInflow(label, amount, date, source) {
                    label = ""
                    amount = ""
                    date = CapSavoirConstants.todayAbidjanDate()
                    source = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun LegacyReconciliationRow(
    student: StudentRecord,
    registrationFee: Int,
    onConfirmRequest: (registrationStatus: String, openingAmount: String, evidence: String, confirmed: Boolean) -> Unit
) {
    var registrationStatus by rememberSaveable(student.id) { mutableStateOf("") }
    var openingAmount by rememberSaveable(student.id) { mutableStateOf("0") }
    var evidence by rememberSaveable(student.id) { mutableStateOf("") }
    var confirmed by rememberSaveable(student.id) { mutableStateOf(false) }

    val regOptions = listOf(
        "" to "Choisir après vérification",
        "paid" to "Déjà réglés — vérifié",
        "due" to "À facturer : ${CapSavoirConstants.formatMoney(registrationFee)}",
        "exempted" to "Exonérés — vérifié"
    )

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CapCream),
        border = BorderStroke(1.dp, CapBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${student.name} — ${student.level} — début : ${CapSavoirConstants.formatDate(student.startDate)}",
                style = MaterialTheme.typography.titleSmall,
                color = CapNavy
            )
            CapDropdownField(
                label = "Frais d'inscription selon le cahier",
                selectedValue = registrationStatus,
                options = regOptions,
                onSelect = { registrationStatus = it }
            )
            CapTextField(
                value = openingAmount,
                onValueChange = { openingAmount = it },
                label = "Solde d'ouverture antérieur vérifié (FCFA; 0 si aucun)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            CapTextField(
                value = evidence,
                onValueChange = { evidence = it },
                label = "Référence du cahier ou de la pièce justificative"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { confirmed = !confirmed },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = confirmed,
                    onCheckedChange = { confirmed = it },
                    colors = CheckboxDefaults.colors(checkedColor = CapNavy)
                )
                Text(
                    text = "J'ai rapproché les montants et l'inscription avec les pièces du centre.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CapNavy
                )
            }
            CapNavyButton(
                text = "Enregistrer le rapprochement",
                onClick = { onConfirmRequest(registrationStatus, openingAmount, evidence, confirmed) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
