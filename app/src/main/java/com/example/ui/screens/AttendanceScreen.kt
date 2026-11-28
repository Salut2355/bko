package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceSessionRecord
import com.example.domain.CapSavoirConstants
import com.example.ui.AttendanceDraftRow
import com.example.ui.CapSavoirUiState
import com.example.ui.CapSavoirViewModel
import com.example.ui.components.AvatarMonogram
import com.example.ui.components.CapDatePickerField
import com.example.ui.components.CapDropdownField
import com.example.ui.components.CapNavyButton
import com.example.ui.components.CapPrimaryButton
import com.example.ui.components.CapSecondaryButton
import com.example.ui.components.EditorialPageHeader
import com.example.ui.components.EmptyStateCopy
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SectionSurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CapBorder
import com.example.ui.theme.CapDanger
import com.example.ui.theme.CapDangerBg
import com.example.ui.theme.CapDangerText
import com.example.ui.theme.CapGreen
import com.example.ui.theme.CapMistBlue
import com.example.ui.theme.CapMuted
import com.example.ui.theme.CapNavy
import com.example.ui.theme.CapSuccessBg
import com.example.ui.theme.CapSuccessText
import com.example.ui.theme.CapSurface
import com.example.ui.theme.CapWarningBg
import com.example.ui.theme.CapWarningText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceScreen(
    uiState: CapSavoirUiState,
    viewModel: CapSavoirViewModel,
    modifier: Modifier = Modifier
) {
    val groupOptions = listOf("" to "Choisir un groupe") +
        uiState.attendanceAvailableGroups.map { code ->
            val cfg = uiState.groupConfigs.firstOrNull { it.code == code || code in it.legacyKeys }
            if (cfg != null) code to "$code · ${cfg.scheduleText}" else code to code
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EditorialPageHeader(
                    eyebrow = "SUIVI QUOTIDIEN",
                    title = "Présences",
                    subtitle = "Choisissez une séance selon le planning du groupe, faites l’appel en un geste, puis enregistrez."
                )

                SectionSurfaceCard {
                    SectionHeader(
                        eyebrow = "ÉTAPE 1 · SÉANCE",
                        title = "Sélectionner le cours"
                    )
                    CapDatePickerField(
                        label = "Date de la séance",
                        isoDate = uiState.attendanceDate,
                        onDateSelected = viewModel::setAttendanceDate,
                        testTag = "attendance_date_picker"
                    )
                    CapDropdownField(
                        label = "Groupe",
                        selectedValue = uiState.attendanceGroup,
                        options = groupOptions,
                        onSelect = viewModel::setAttendanceGroup,
                        testTag = "attendance_group_dropdown"
                    )
                    CapDropdownField(
                        label = "État de la séance",
                        selectedValue = uiState.attendanceSessionStatus,
                        options = CapSavoirConstants.SESSION_STATUSES,
                        onSelect = viewModel::setAttendanceSessionStatus,
                        testTag = "attendance_session_status_dropdown"
                    )
                    CapNavyButton(
                        text = "Afficher les élèves",
                        onClick = viewModel::loadAttendanceStudents,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("load_attendance_button")
                    )
                }

                if (uiState.attendanceMessage.isNotBlank()) {
                    InlineStatusBanner(
                        message = uiState.attendanceMessage,
                        isError = uiState.attendanceIsError
                    )
                }
            }
        }

        if (uiState.attendanceLoaded) {
            if (uiState.attendanceRoster.isNotEmpty() && uiState.attendanceSessionStatus == "completed") {
                val presentCount = uiState.attendanceRoster.count { it.status == "present" }
                val absentCount = uiState.attendanceRoster.count { it.status == "absent" }
                val lateCount = uiState.attendanceRoster.count { it.status == "late" }
                val excusedCount = uiState.attendanceRoster.count { it.status == "excused" }

                item {
                    SectionSurfaceCard(
                        modifier = Modifier.widthIn(max = 1120.dp),
                        containerColor = CapMistBlue.copy(alpha = 0.42f)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPill("Présents : $presentCount", CapSuccessBg, CapSuccessText)
                            StatusPill("Absents : $absentCount", CapDangerBg, CapDangerText)
                            StatusPill("Retards : $lateCount", CapWarningBg, CapWarningText)
                            StatusPill("Excusés : $excusedCount", CapSurface, CapNavy)
                        }
                        CapSecondaryButton(
                            text = "Tout marquer présent",
                            icon = Icons.Rounded.DoneAll,
                            onClick = viewModel::markAllRosterPresent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mark_all_present_button")
                        )
                    }
                }
            }

            items(uiState.attendanceRoster, key = { it.studentId }) { row ->
                AttendanceStudentRowCard(
                    row = row,
                    onStatusChange = { status -> viewModel.updateAttendanceRowStatus(row.studentId, status) },
                    onReasonChange = { reason -> viewModel.updateAttendanceRowReason(row.studentId, reason) }
                )
            }

            item {
                CapPrimaryButton(
                    text = "Enregistrer les présences",
                    icon = Icons.Rounded.CheckCircle,
                    onClick = viewModel::saveAttendance,
                    enabled = uiState.attendanceSaveEnabled,
                    modifier = Modifier
                        .widthIn(max = 1120.dp)
                        .fillMaxWidth()
                        .testTag("save_attendance_button")
                )
            }
        }

        item {
            SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                SectionHeader(
                    eyebrow = "CONSULTATION",
                    title = "Historique des séances (${uiState.attendance.size})"
                )
                if (uiState.attendance.isEmpty()) {
                    EmptyStateCopy("Aucune séance enregistrée.", showIllustration = true)
                }
            }
        }

        if (uiState.attendance.isNotEmpty()) {
            items(uiState.attendance.sortedByDescending { it.date }, key = { it.id }) { record ->
                AttendanceHistoryCard(
                    record = record,
                    onViewDetail = { viewModel.showSessionDetailsDialog(record) },
                    onViewRevisions = { viewModel.showSessionRevisionsDialog(record) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttendanceStudentRowCard(
    row: AttendanceDraftRow,
    onStatusChange: (String) -> Unit,
    onReasonChange: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .widthIn(max = 1120.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CapSurface),
        border = BorderStroke(1.dp, CapBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarMonogram(name = row.name, size = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = CapNavy,
                        fontWeight = FontWeight.Bold
                    )
                    if (row.isFormerOrOtherGroup) {
                        Text(
                            text = "Ancien élève ou autre groupe",
                            style = MaterialTheme.typography.bodySmall,
                            color = CapMuted
                        )
                    }
                }
                if (row.status.isNotBlank()) {
                    val (bg, fg) = when (row.status) {
                        "present" -> CapSuccessBg to CapSuccessText
                        "absent" -> CapDangerBg to CapDangerText
                        else -> CapWarningBg to CapWarningText
                    }
                    StatusPill(CapSavoirConstants.attendanceStatusLabel(row.status), bg, fg)
                }
            }

            // 1-tap attendance status pills for fast mobile roll call
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("attendance_status_${row.studentId}"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CapSavoirConstants.ATTENDANCE_STATUSES.forEach { (code, label) ->
                    val selected = row.status == code
                    val (selectedBg, selectedFg) = when (code) {
                        "present" -> CapGreen to Color.White
                        "absent" -> CapDanger to Color.White
                        "late" -> CapWarningBg to CapWarningText
                        else -> CapNavy to Color.White
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) selectedBg else CapSurface,
                        border = BorderStroke(1.dp, if (selected) selectedBg else CapBorder),
                        onClick = { onStatusChange(code) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("attendance_status_${row.studentId}_$code")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) selectedFg else CapNavy,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            CapDropdownField(
                label = "Motif (facultatif)",
                selectedValue = row.reason,
                options = CapSavoirConstants.ATTENDANCE_REASONS,
                onSelect = onReasonChange,
                testTag = "attendance_reason_${row.studentId}"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttendanceHistoryCard(
    record: AttendanceSessionRecord,
    onViewDetail: () -> Unit,
    onViewRevisions: () -> Unit
) {
    val present = record.entries.count { it.status == "present" }
    val absent = record.entries.count { it.status == "absent" }
    val late = record.entries.count { it.status == "late" }
    val excused = record.entries.count { it.status == "excused" }

    Card(
        modifier = Modifier
            .widthIn(max = 1120.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CapSurface),
        border = BorderStroke(1.dp, CapBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${record.group} — ${CapSavoirConstants.formatDate(record.date)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = CapNavy,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(
                    text = when (record.sessionStatus) {
                        "completed" -> "Réalisée"
                        "planned" -> "Prévue"
                        else -> "Annulée"
                    },
                    bgColor = if (record.sessionStatus == "completed") CapSuccessBg else CapMistBlue,
                    textColor = if (record.sessionStatus == "completed") CapSuccessText else CapNavy
                )
            }
            if (record.sessionStatus != "completed") {
                val label = if (record.sessionStatus == "planned") "prévue" else "annulée"
                Text(
                    text = "Séance $label — aucune statistique de présence.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CapMuted
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill("Présents : $present", CapSuccessBg, CapSuccessText)
                    StatusPill("Absents : $absent", CapDangerBg, CapDangerText)
                    StatusPill("Retards : $late", CapWarningBg, CapWarningText)
                    StatusPill("Excusés : $excused", CapMistBlue, CapNavy)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CapSecondaryButton(
                    text = "Voir le détail",
                    icon = Icons.Rounded.Visibility,
                    onClick = onViewDetail,
                    modifier = Modifier.testTag("attendance_detail_${record.id}")
                )
                if (record.revisions.isNotEmpty()) {
                    CapSecondaryButton(
                        text = "Corrections (${record.revisions.size})",
                        icon = Icons.Rounded.History,
                        onClick = onViewRevisions,
                        modifier = Modifier.testTag("attendance_revisions_${record.id}")
                    )
                }
            }
        }
    }
}
