package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceSessionRecord
import com.example.data.model.StudentRecord
import com.example.ui.CapSavoirUiState
import com.example.ui.components.AvatarMonogram
import com.example.ui.components.CapNavyButton
import com.example.ui.components.EditorialPageHeader
import com.example.ui.components.EmptyStateCopy
import com.example.ui.components.SectionSurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CapAmber
import com.example.ui.theme.CapBorder
import com.example.ui.theme.CapCream
import com.example.ui.theme.CapGreen
import com.example.ui.theme.CapMistBlue
import com.example.ui.theme.CapMuted
import com.example.ui.theme.CapNavy
import com.example.ui.theme.CapOrange
import com.example.ui.theme.CapSuccessBg
import com.example.ui.theme.CapSuccessText
import com.example.ui.theme.CapWarningBg
import com.example.ui.theme.CapWarningText

@Composable
fun GroupsScreen(
    uiState: CapSavoirUiState,
    onSelectStudent: (String) -> Unit,
    onOpenAttendanceForGroup: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = uiState.activeStudents
    val configs = uiState.groupConfigs.filter { it.active }
    val knownKeys = configs.flatMap { it.legacyKeys + it.code }.toSet()
    val legacyGroups = active
        .map { it.group }
        .filter { it.isNotBlank() && it !in knownKeys }
        .distinct()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            EditorialPageHeader(
                eyebrow = "ORGANISATION DES COURS",
                title = "Groupes et formations",
                subtitle = "Horaires configurables, capacité d'accueil, taux d'assiduité et élèves associés.",
                modifier = Modifier.widthIn(max = 1120.dp)
            )
        }

        items(configs, key = { it.id }) { cfg ->
            val keys = (cfg.legacyKeys + cfg.code).toSet()
            val members = active.filter { it.group in keys }
            val sessions = uiState.attendance.filter { it.group in keys && it.sessionStatus == "completed" }
            GroupOverviewCard(
                code = cfg.code,
                title = cfg.label.ifBlank { cfg.code },
                scheduleText = "${cfg.scheduleText} · ${cfg.hours}",
                teacherName = cfg.teacherName,
                capacity = cfg.capacity,
                members = members,
                completedSessions = sessions,
                onSelectStudent = onSelectStudent,
                onOpenAttendance = { onOpenAttendanceForGroup(cfg.code) }
            )
        }

        items(legacyGroups, key = { "legacy_$it" }) { legacyName ->
            val members = active.filter { it.group == legacyName }
            val sessions = uiState.attendance.filter { it.group == legacyName && it.sessionStatus == "completed" }
            GroupOverviewCard(
                code = legacyName,
                title = legacyName,
                scheduleText = "Ancien libellé non configuré",
                teacherName = "",
                capacity = 0,
                members = members,
                completedSessions = sessions,
                onSelectStudent = onSelectStudent,
                onOpenAttendance = { onOpenAttendanceForGroup(legacyName) }
            )
        }
    }
}

@Composable
private fun GroupOverviewCard(
    code: String,
    title: String,
    scheduleText: String?,
    teacherName: String,
    capacity: Int,
    members: List<StudentRecord>,
    completedSessions: List<AttendanceSessionRecord>,
    onSelectStudent: (String) -> Unit,
    onOpenAttendance: () -> Unit
) {
    val totalEntries = completedSessions.sumOf { it.entries.size }
    val presentEntries = completedSessions.sumOf { s -> s.entries.count { it.status == "present" || it.status == "late" } }
    val attendanceRate = if (totalEntries > 0) (presentEntries * 100) / totalEntries else null
    val fillRatio = if (capacity > 0) (members.size.toFloat() / capacity.toFloat()).coerceIn(0f, 1f) else 0f

    SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CapNavy),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = code.take(4),
                    style = MaterialTheme.typography.titleSmall,
                    color = CapOrange,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleLarge, color = CapNavy)
                if (!scheduleText.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = CapMuted, modifier = Modifier.size(14.dp))
                        Text(text = scheduleText, style = MaterialTheme.typography.bodySmall, color = CapMuted)
                    }
                }
                if (teacherName.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = CapNavy, modifier = Modifier.size(14.dp))
                        Text(text = "Enseignant : $teacherName", style = MaterialTheme.typography.bodySmall, color = CapNavy)
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = if (capacity > 0) "${members.size} / $capacity" else "${members.size} élève(s)",
                    bgColor = if (fillRatio >= 0.9f) CapWarningBg else CapCream,
                    textColor = if (fillRatio >= 0.9f) CapWarningText else CapNavy
                )
                if (attendanceRate != null) {
                    StatusPill(
                        text = "$attendanceRate %",
                        bgColor = if (attendanceRate >= 75) CapSuccessBg else CapWarningBg,
                        textColor = if (attendanceRate >= 75) CapSuccessText else CapWarningText
                    )
                }
            }
        }

        if (capacity > 0) {
            LinearProgressIndicator(
                progress = { fillRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (fillRatio >= 0.85f) CapAmber else CapGreen,
                trackColor = CapMistBlue.copy(alpha = 0.7f),
                strokeCap = StrokeCap.Round
            )
        }

        CapNavyButton(
            text = "Faire l'appel pour $code",
            icon = Icons.Rounded.CheckCircle,
            onClick = onOpenAttendance,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("group_attendance_shortcut_$code")
        )

        if (members.isEmpty()) {
            EmptyStateCopy("Aucun élève actif dans ce groupe.")
        } else {
            members.forEach { student ->
                HorizontalDivider(color = CapBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_member_${student.id}")
                        .clickable { onSelectStudent(student.id) }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarMonogram(name = student.name, size = 34.dp)
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = CapNavy,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(student.level, CapMistBlue, CapNavy)
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = CapMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
