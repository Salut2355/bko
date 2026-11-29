package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CapSavoirConstants
import com.example.ui.AppRoute
import com.example.ui.CapSavoirUiState
import com.example.ui.components.CapPrimaryButton
import com.example.ui.components.EmptyStateCopy
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.MetricCard
import com.example.ui.components.MetricTone
import com.example.ui.components.SectionHeader
import com.example.ui.components.SectionSurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CapAmber
import com.example.ui.theme.CapBorder
import com.example.ui.theme.CapDanger
import com.example.ui.theme.CapDangerBg
import com.example.ui.theme.CapDangerText
import com.example.ui.theme.CapEyebrowLight
import com.example.ui.theme.CapGreen
import com.example.ui.theme.CapGreenText
import com.example.ui.theme.CapLavender
import com.example.ui.theme.CapMistBlue
import com.example.ui.theme.CapMuted
import com.example.ui.theme.CapNavy
import com.example.ui.theme.CapSlateBlue
import com.example.ui.theme.CapSuccessBg
import com.example.ui.theme.CapSuccessText
import com.example.ui.theme.CapWarningBg
import com.example.ui.theme.CapWarningText

private data class DashboardMetricSpec(
    val value: String,
    val label: String,
    val tone: MetricTone,
    val icon: ImageVector,
    val subtitle: String? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    uiState: CapSavoirUiState,
    onNavigate: (AppRoute) -> Unit,
    onOpenExpenseForm: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 820.dp
                Column(
                    modifier = Modifier
                        .widthIn(max = 1120.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Editorial Hero Banner with Bleu encre profond -> Bleu ardoise gradient & subtle background art
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = CapNavy),
                        border = BorderStroke(1.dp, CapSlateBlue),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_dashboard_hero),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .alpha(0.28f)
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                CapNavy.copy(alpha = 0.92f),
                                                CapSlateBlue.copy(alpha = 0.80f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "VUE D’ENSEMBLE · ${uiState.settings.centerName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CapEyebrowLight
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                                    ) {
                                        Text(
                                            text = CapSavoirConstants.roleLabel(uiState.settings.activeRole),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Bonjour ${uiState.settings.activeActorName}, bienvenue dans votre espace.",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Pilotez vos élèves, groupes, présences et encaissements en FCFA en un coup d’œil.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CapMistBlue
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CapPrimaryButton(
                                        text = "Faire l’appel",
                                        icon = Icons.Rounded.CheckCircle,
                                        onClick = { onNavigate(AppRoute.ATTENDANCE) },
                                        modifier = Modifier.testTag("dashboard_attendance_btn")
                                    )
                                    if (uiState.canEditFinances) {
                                        OutlinedButton(
                                            onClick = onOpenExpenseForm,
                                            shape = RoundedCornerShape(13.dp),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = Color.White,
                                                contentColor = CapNavy
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("dashboard_expense_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ReceiptLong,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.size(6.dp))
                                            Text(
                                                text = "Ajouter une dépense",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onNavigate(AppRoute.PROSPECTS) },
                                        shape = RoundedCornerShape(13.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color.White.copy(alpha = 0.14f),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("dashboard_prospects_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonSearch,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = "Prospects (${uiState.pendingFollowUpProspectsCount})",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Secondary Info Banner (Bleu brume #DCE8F0)
                    InlineStatusBanner(
                        message = "${uiState.completedSessionsCount} séance(s) réalisée(s) · ${uiState.ledger.auditEvents.size} événement(s) tracé(s) · Reste à recouvrer : ${CapSavoirConstants.formatMoney(uiState.totalRemainingReceivables)}.",
                        isInfo = true
                    )

                    // KPI Grid
                    val metrics = listOf(
                        DashboardMetricSpec(
                            value = uiState.activeStudents.size.toString(),
                            label = "Élèves actifs",
                            tone = MetricTone.ACCENT,
                            icon = Icons.Rounded.People,
                            subtitle = "${uiState.groupConfigs.count { it.active }} groupe(s) actifs"
                        ),
                        DashboardMetricSpec(
                            value = CapSavoirConstants.formatMoney(uiState.receivedPaymentsTotal),
                            label = "Paiements encaissés",
                            tone = MetricTone.POSITIVE,
                            icon = Icons.Rounded.Payments,
                            subtitle = "${uiState.activePayments.size} reçu(s)"
                        ),
                        DashboardMetricSpec(
                            value = CapSavoirConstants.formatMoney(uiState.totalRemainingReceivables),
                            label = "Créances à recouvrer",
                            tone = if (uiState.totalRemainingReceivables > 0) MetricTone.WARNING else MetricTone.POSITIVE,
                            icon = Icons.Rounded.Schedule,
                            subtitle = if (uiState.upcomingReminders.isNotEmpty()) "${uiState.upcomingReminders.size} échéance(s)" else "À jour"
                        ),
                        DashboardMetricSpec(
                            value = CapSavoirConstants.formatMoney(uiState.cashBalance),
                            label = "Trésorerie nette",
                            tone = if (uiState.cashBalance >= 0) MetricTone.NEUTRAL else MetricTone.DANGER,
                            icon = Icons.Rounded.AccountBalanceWallet,
                            subtitle = "Solde déclaré"
                        )
                    )
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            metrics.forEach { m ->
                                MetricCard(
                                    value = m.value,
                                    label = m.label,
                                    tone = m.tone,
                                    icon = m.icon,
                                    subtitle = m.subtitle,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricCard(metrics[0].value, metrics[0].label, metrics[0].tone, Modifier.weight(1f), metrics[0].icon, metrics[0].subtitle)
                                MetricCard(metrics[1].value, metrics[1].label, metrics[1].tone, Modifier.weight(1f), metrics[1].icon, metrics[1].subtitle)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricCard(metrics[2].value, metrics[2].label, metrics[2].tone, Modifier.weight(1f), metrics[2].icon, metrics[2].subtitle)
                                MetricCard(metrics[3].value, metrics[3].label, metrics[3].tone, Modifier.weight(1f), metrics[3].icon, metrics[3].subtitle)
                            }
                        }
                    }

                    // Groups + Reminders
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DashboardGroupsCard(
                                uiState = uiState,
                                onViewGroups = { onNavigate(AppRoute.GROUPS) },
                                modifier = Modifier.weight(1f)
                            )
                            DashboardRemindersCard(
                                uiState = uiState,
                                onOpenOperations = { onNavigate(AppRoute.OPERATIONS) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        DashboardGroupsCard(uiState = uiState, onViewGroups = { onNavigate(AppRoute.GROUPS) })
                        DashboardRemindersCard(uiState = uiState, onOpenOperations = { onNavigate(AppRoute.OPERATIONS) })
                    }

                    // Quick Domain Shortcuts Card (Rapports & Paramètres)
                    SectionSurfaceCard(containerColor = CapMistBlue.copy(alpha = 0.48f)) {
                        SectionHeader(
                            eyebrow = "PILOTAGE & CONFIGURATION",
                            title = "Rapports et administration",
                            subtitle = "Consultez les bilans financiers/assiduité ou configurez tarifs, groupes et sécurité."
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onNavigate(AppRoute.REPORTS) },
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(1.dp, CapBorder),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = CapNavy),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text("Ouvrir les rapports", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onNavigate(AppRoute.SETTINGS) },
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(1.dp, CapBorder),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = CapLavender, contentColor = CapNavy),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text("Paramètres & Sécurité", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Recent Financial Movements
                    SectionSurfaceCard {
                        SectionHeader(
                            eyebrow = "DERNIERS MOUVEMENTS",
                            title = "Activité récente",
                            actionLabel = "Tout l’historique",
                            actionTag = "dashboard_all_history_btn",
                            onAction = { onNavigate(AppRoute.OPERATIONS) }
                        )
                        val movements = uiState.recentMovements
                        if (movements.isEmpty()) {
                            EmptyStateCopy("Aucun mouvement financier enregistré.")
                        } else {
                            movements.forEachIndexed { index, item ->
                                if (index > 0) HorizontalDivider(color = CapBorder)
                                val isOutflow = item.signedAmount < 0
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(if (isOutflow) CapDangerBg else CapSuccessBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isOutflow) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                            contentDescription = null,
                                            tint = if (isOutflow) CapDangerText else CapGreenText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CapNavy
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${item.kind} · ${CapSavoirConstants.formatDate(item.date)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CapMuted
                                        )
                                    }
                                    val prefix = if (isOutflow) "−" else "+"
                                    val color = if (isOutflow) CapDanger else CapGreenText
                                    Text(
                                        text = "$prefix${CapSavoirConstants.formatMoney(kotlin.math.abs(item.signedAmount))}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = color,
                                        fontWeight = FontWeight.ExtraBold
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DashboardGroupsCard(
    uiState: CapSavoirUiState,
    onViewGroups: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = uiState.activeStudents
    val configs = uiState.groupConfigs.filter { it.active }
    val knownKeys = configs.flatMap { it.legacyKeys + it.code }.toSet()
    val otherGroups = active.map { it.group }.filter { it.isNotBlank() && it !in knownKeys }.distinct()
    val unassignedCount = active.count { it.group.isBlank() }

    val totalCapacity = configs.sumOf { it.capacity.coerceAtLeast(0) }
    val enrolledInConfigured = configs.sumOf { cfg ->
        val keys = (cfg.legacyKeys + cfg.code).toSet()
        active.count { it.group in keys }
    }
    val globalOccupancyRatio = if (totalCapacity > 0) {
        (enrolledInConfigured.toFloat() / totalCapacity.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val globalOccupancyPct = if (totalCapacity > 0) {
        ((enrolledInConfigured * 100f) / totalCapacity).toInt().coerceIn(0, 999)
    } else 0
    val availableSeats = (totalCapacity - enrolledInConfigured).coerceAtLeast(0)

    SectionSurfaceCard(modifier = modifier.testTag("dashboard_group_stats_card")) {
        SectionHeader(
            eyebrow = "STATISTIQUES DES EFFECTIFS",
            title = "Effectifs par groupe",
            subtitle = "${active.size} élève(s) actif(s) réparti(s) sur ${configs.size + otherGroups.size} groupe(s)",
            actionLabel = "Voir les groupes",
            actionTag = "dashboard_view_groups_btn",
            onAction = onViewGroups
        )

        // Material 3 Global Occupancy Summary Container
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CapMistBlue.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, CapBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = onViewGroups,
                        label = {
                            Text(
                                text = "Taux d’occupation : $globalOccupancyPct %",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = Color.White,
                            labelColor = CapNavy,
                            leadingIconContentColor = CapNavy
                        ),
                        border = BorderStroke(1.dp, CapBorder)
                    )
                    AssistChip(
                        onClick = onViewGroups,
                        label = {
                            Text(
                                text = if (totalCapacity > 0) "$availableSeats place(s) libre(s)" else "${active.size} inscrit(s)",
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.EventSeat,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (availableSeats > 0) CapSuccessBg else CapWarningBg,
                            labelColor = if (availableSeats > 0) CapSuccessText else CapWarningText,
                            leadingIconContentColor = if (availableSeats > 0) CapSuccessText else CapWarningText
                        ),
                        border = null
                    )
                }
                if (totalCapacity > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Remplissage global des créneaux",
                            style = MaterialTheme.typography.labelMedium,
                            color = CapNavy
                        )
                        Text(
                            text = "$enrolledInConfigured / $totalCapacity",
                            style = MaterialTheme.typography.labelLarge,
                            color = CapNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { globalOccupancyRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (globalOccupancyRatio >= 0.9f) CapAmber else CapGreen,
                        trackColor = Color.White.copy(alpha = 0.85f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        if (configs.isEmpty() && otherGroups.isEmpty()) {
            EmptyStateCopy("Aucun groupe configuré ou élève affecté pour le moment.")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                configs.forEach { cfg ->
                    val keys = (cfg.legacyKeys + cfg.code).toSet()
                    val count = active.count { it.group in keys }
                    val ratio = if (cfg.capacity > 0) (count.toFloat() / cfg.capacity.toFloat()).coerceIn(0f, 1f) else 0f
                    val fillPct = if (cfg.capacity > 0) ((count * 100f) / cfg.capacity).toInt() else 0
                    val sharePct = if (active.isNotEmpty()) ((count * 100f) / active.size).toInt() else 0

                    ElevatedCard(
                        onClick = onViewGroups,
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_group_stat_${cfg.code}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CapNavy
                                ) {
                                    Text(
                                        text = cfg.code.take(4),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cfg.label.ifBlank { cfg.code },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CapNavy,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${cfg.scheduleText} · ${cfg.hours} · $sharePct% des actifs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CapMuted
                                    )
                                }
                                StatusPill(
                                    text = if (cfg.capacity > 0) "$count / ${cfg.capacity} ($fillPct%)" else "$count élève(s)",
                                    bgColor = when {
                                        cfg.capacity > 0 && count >= cfg.capacity -> CapDangerBg
                                        cfg.capacity > 0 && ratio >= 0.85f -> CapWarningBg
                                        else -> CapMistBlue
                                    },
                                    textColor = when {
                                        cfg.capacity > 0 && count >= cfg.capacity -> CapDangerText
                                        cfg.capacity > 0 && ratio >= 0.85f -> CapWarningText
                                        else -> CapNavy
                                    }
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = CapMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (cfg.capacity > 0) {
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = when {
                                        count >= cfg.capacity -> CapDanger
                                        ratio >= 0.85f -> CapAmber
                                        else -> CapGreen
                                    },
                                    trackColor = CapMistBlue.copy(alpha = 0.65f),
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }

                otherGroups.forEach { groupName ->
                    val count = active.count { it.group == groupName }
                    val shareRatio = if (active.isNotEmpty()) (count.toFloat() / active.size.toFloat()).coerceIn(0f, 1f) else 0f
                    val sharePct = if (active.isNotEmpty()) ((count * 100f) / active.size).toInt() else 0
                    ElevatedCard(
                        onClick = onViewGroups,
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(groupName, style = MaterialTheme.typography.titleSmall, color = CapNavy, fontWeight = FontWeight.Bold)
                                    Text("$sharePct% des élèves actifs", style = MaterialTheme.typography.bodySmall, color = CapMuted)
                                }
                                StatusPill("$count élève(s)", CapMistBlue, CapNavy)
                            }
                            LinearProgressIndicator(
                                progress = { shareRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = CapSlateBlue,
                                trackColor = CapMistBlue.copy(alpha = 0.65f),
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }

                if (unassignedCount > 0) {
                    InlineStatusBanner(
                        message = "$unassignedCount élève(s) actif(s) sans groupe attribué.",
                        isWarning = true
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardRemindersCard(
    uiState: CapSavoirUiState,
    onOpenOperations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reminders = uiState.upcomingReminders.take(5)
    val today = CapSavoirConstants.todayAbidjanDate()
    SectionSurfaceCard(modifier = modifier) {
        SectionHeader(
            eyebrow = "À SUIVRE",
            title = "Échéances proches",
            actionLabel = "Ouvrir les finances",
            actionTag = "dashboard_open_finances_btn",
            onAction = onOpenOperations
        )
        if (reminders.isEmpty()) {
            EmptyStateCopy("Aucune échéance impayée à surveiller dans les prochains jours.")
        } else {
            reminders.forEachIndexed { index, charge ->
                if (index > 0) HorizontalDivider(color = CapBorder)
                val isLate = charge.graceUntil.isNotBlank() && charge.graceUntil < today
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = charge.studentName.ifBlank { "Élève" },
                            style = MaterialTheme.typography.titleSmall,
                            color = CapNavy
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${charge.label} · ${CapSavoirConstants.formatMoney(charge.amount)} · échéance ${CapSavoirConstants.formatDate(charge.dueDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CapMuted
                        )
                    }
                    if (isLate) {
                        StatusPill("En retard", CapDangerBg, CapDangerText)
                    } else {
                        StatusPill("À venir", CapWarningBg, CapWarningText)
                    }
                }
            }
        }
    }
}
