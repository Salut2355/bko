package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.CapSavoirConstants
import com.example.ui.AppRoute
import com.example.ui.CapSavoirUiState
import com.example.ui.CapSavoirViewModel
import com.example.ui.FinanceTab
import com.example.ui.components.CapPrimaryButton
import com.example.ui.components.CapSearchField
import com.example.ui.components.EmptyStateCopy
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.CapBorder
import com.example.ui.theme.CapCanvas
import com.example.ui.theme.CapDangerBg
import com.example.ui.theme.CapDangerText
import com.example.ui.theme.CapMistBlue
import com.example.ui.theme.CapMuted
import com.example.ui.theme.CapNavy
import com.example.ui.theme.CapOrange
import com.example.ui.theme.CapOrangeBg
import com.example.ui.theme.CapOrangeDarkText
import com.example.ui.theme.CapSlateBlue
import com.example.ui.theme.CapSuccessBg
import com.example.ui.theme.CapSuccessText
import com.example.ui.theme.CapSurface

private data class GlobalSearchResult(
    val key: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val onOpen: () -> Unit
)

@Composable
fun PinLockScreen(
    uiState: CapSavoirUiState,
    onUnlock: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CapNavy, CapSlateBlue, CapCanvas),
                    startY = 0f,
                    endY = 900f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CapSurface),
            border = BorderStroke(1.dp, CapBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CapNavy,
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Session verrouillée",
                            tint = CapOrange,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Text(
                    text = uiState.settings.centerName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = CapNavy,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Accès sécurisé · ${uiState.settings.activeActorName} (${CapSavoirConstants.roleLabel(uiState.settings.activeRole)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = CapMuted,
                    textAlign = TextAlign.Center
                )
                // PIN dots indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(6) { index ->
                        val filled = index < pin.length
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(if (filled) CapOrange else CapMistBlue)
                        )
                    }
                }
                if (uiState.pinError.isNotBlank()) {
                    InlineStatusBanner(message = uiState.pinError, isError = true)
                }
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    label = { Text("Code PIN (4 à 6 chiffres)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CapOrange,
                        unfocusedBorderColor = CapBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_unlock_input")
                )
                CapPrimaryButton(
                    text = "Déverrouiller",
                    onClick = { onUnlock(pin) },
                    enabled = pin.length >= 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_unlock_button")
                )
            }
        }
    }
}

@Composable
fun GlobalSearchDialog(
    uiState: CapSavoirUiState,
    viewModel: CapSavoirViewModel,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val normalized = query.trim().lowercase()

    val results = remember(uiState, normalized) {
        if (normalized.isEmpty()) emptyList()
        else buildList {
            uiState.students.forEach { s ->
                val text = listOf(s.name, s.parent, s.phone, s.level, s.group).joinToString(" ").lowercase()
                if (text.contains(normalized)) {
                    add(
                        GlobalSearchResult(
                            key = "stu_${s.id}",
                            category = if (s.archived) "Élève archivé" else "Élève",
                            title = s.name,
                            subtitle = "${s.level} · ${s.group} · ${s.phone.ifBlank { "Sans tél." }}",
                            onOpen = {
                                viewModel.openStudentDetails(s.id)
                                onDismiss()
                            }
                        )
                    )
                }
            }
            uiState.ledger.prospects.forEach { p ->
                val text = listOf(p.name, p.phone, p.level, p.group, p.status, p.notesSummary).joinToString(" ").lowercase()
                if (text.contains(normalized)) {
                    add(
                        GlobalSearchResult(
                            key = "pro_${p.id}",
                            category = "Prospect",
                            title = p.name,
                            subtitle = "${p.status} · ${p.level} · ${p.phone.ifBlank { "Sans tél." }}",
                            onOpen = {
                                onDismiss()
                                viewModel.navigateTo(AppRoute.PROSPECTS)
                            }
                        )
                    )
                }
            }
            uiState.ledger.payments.forEach { p ->
                val text = listOf(p.studentName, p.reference, p.paperReceipt, p.digitalReceiptNumber, p.method, p.amount.toString())
                    .joinToString(" ").lowercase()
                if (text.contains(normalized)) {
                    add(
                        GlobalSearchResult(
                            key = "pay_${p.id}",
                            category = if (p.cancelled) "Paiement annulé" else "Paiement",
                            title = "${p.studentName} — ${CapSavoirConstants.formatMoney(p.amount)}",
                            subtitle = "${CapSavoirConstants.formatDate(p.date)} · ${p.method} · N° ${p.digitalReceiptNumber.ifBlank { p.paperReceipt }}",
                            onOpen = {
                                onDismiss()
                                viewModel.selectFinanceTab(FinanceTab.JOURNAL)
                                viewModel.navigateTo(AppRoute.OPERATIONS)
                            }
                        )
                    )
                }
            }
            uiState.ledger.expenses.forEach { e ->
                val text = listOf(e.label, e.category, e.method, e.amount.toString()).joinToString(" ").lowercase()
                if (text.contains(normalized)) {
                    add(
                        GlobalSearchResult(
                            key = "exp_${e.id}",
                            category = "Dépense",
                            title = "${e.label} — ${CapSavoirConstants.formatMoney(e.amount)}",
                            subtitle = "${CapSavoirConstants.formatDate(e.date)} · ${e.category} · ${e.method}",
                            onOpen = {
                                onDismiss()
                                viewModel.selectFinanceTab(FinanceTab.TREASURY)
                                viewModel.navigateTo(AppRoute.OPERATIONS)
                            }
                        )
                    )
                }
            }
        }.take(25)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = CapNavy)
                Text("Recherche globale", style = MaterialTheme.typography.titleLarge, color = CapNavy)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CapSearchField(
                    value = query,
                    onValueChange = { query = it },
                    label = "Élève, prospect, reçu, téléphone, dépense",
                    testTag = "global_search_input"
                )
                if (normalized.isEmpty()) {
                    Text(
                        "Saisissez un nom, numéro de téléphone, référence opérateur ou numéro de reçu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CapMuted
                    )
                } else if (results.isEmpty()) {
                    EmptyStateCopy("Aucun résultat trouvé pour « $query ».")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(results, key = { it.key }) { item ->
                            val (pillBg, pillFg) = when (item.category) {
                                "Prospect" -> CapOrangeBg to CapOrangeDarkText
                                "Paiement" -> CapSuccessBg to CapSuccessText
                                "Paiement annulé", "Dépense" -> CapDangerBg to CapDangerText
                                else -> CapMistBlue to CapNavy
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { item.onOpen() }
                                    .padding(vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CapNavy,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill(item.category, pillBg, pillFg)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = CapMuted)
                                Spacer(Modifier.height(4.dp))
                                HorizontalDivider(color = CapBorder)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fermer", color = CapNavy, fontWeight = FontWeight.Bold)
            }
        }
    )
}
