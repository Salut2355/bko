package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.StudentRecord
import com.example.data.repository.BackupValidator
import com.example.domain.CapSavoirConstants
import com.example.ui.CapSavoirUiState
import com.example.ui.CapSavoirViewModel
import com.example.ui.components.AvatarMonogram
import com.example.ui.components.CapDatePickerField
import com.example.ui.components.CapDropdownField
import com.example.ui.components.CapFilterPill
import com.example.ui.components.CapNavyButton
import com.example.ui.components.CapPrimaryButton
import com.example.ui.components.CapSearchField
import com.example.ui.components.CapSecondaryButton
import com.example.ui.components.CapTextField
import com.example.ui.components.DisclosureCard
import com.example.ui.components.EditorialPageHeader
import com.example.ui.components.EmptyStateCopy
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SectionSurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CapArchivedBg
import com.example.ui.theme.CapArchivedText
import com.example.ui.theme.CapBorder
import com.example.ui.theme.CapCanvas
import com.example.ui.theme.CapDanger
import com.example.ui.theme.CapDangerBg
import com.example.ui.theme.CapDangerText
import com.example.ui.theme.CapLavender
import com.example.ui.theme.CapLavenderText
import com.example.ui.theme.CapMistBlue
import com.example.ui.theme.CapMuted
import com.example.ui.theme.CapNavy
import com.example.ui.theme.CapSuccessBg
import com.example.ui.theme.CapSuccessText
import com.example.ui.theme.CapSurface
import com.example.ui.theme.CapWarningBg
import com.example.ui.theme.CapWarningBorder
import com.example.ui.theme.CapWarningText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentsScreen(
    uiState: CapSavoirUiState,
    viewModel: CapSavoirViewModel,
    onPickRestoreFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val editingStudent = remember(uiState.editingStudentId, uiState.students) {
        uiState.students.firstOrNull { it.id == uiState.editingStudentId }
    }

    var name by rememberSaveable { mutableStateOf("") }
    var level by rememberSaveable { mutableStateOf("") }
    var parent by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf("") }
    var startDate by rememberSaveable { mutableStateOf(CapSavoirConstants.todayAbidjanDate()) }
    var registrationExempted by rememberSaveable { mutableStateOf(false) }
    var groupChangeReason by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(editingStudent?.id) {
        if (editingStudent != null) {
            name = editingStudent.name
            level = editingStudent.level
            parent = editingStudent.parent
            phone = editingStudent.phone
            group = editingStudent.group
            startDate = editingStudent.startDate
            registrationExempted = editingStudent.registrationExempted
            groupChangeReason = ""
        }
    }

    fun clearForm() {
        name = ""
        level = ""
        parent = ""
        phone = ""
        group = ""
        startDate = CapSavoirConstants.todayAbidjanDate()
        registrationExempted = false
        groupChangeReason = ""
        viewModel.cancelEditStudent()
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterLevel by rememberSaveable { mutableStateOf("") }
    var filterGroup by rememberSaveable { mutableStateOf("") }
    var filterStatus by rememberSaveable { mutableStateOf("active") }
    var backupExpanded by rememberSaveable { mutableStateOf(false) }
    var archiveConfirmStudent by remember { mutableStateOf<StudentRecord?>(null) }

    val dynamicGroupOptions = remember(uiState.groupConfigs) {
        CapSavoirConstants.buildStudentGroupOptions(uiState.groupConfigs)
    }

    val activeCount = uiState.students.count { !it.archived }
    val archivedCount = uiState.students.count { it.archived }
    val normalizedQuery = searchQuery.trim().lowercase()

    val visibleStudents = remember(uiState.students, normalizedQuery, filterLevel, filterGroup, filterStatus) {
        uiState.students.filter { student ->
            val searchable = listOf(student.name, student.parent, student.phone, student.level, student.group)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .lowercase()
            val matchesQuery = normalizedQuery.isEmpty() || searchable.contains(normalizedQuery)
            val matchesLevel = filterLevel.isEmpty() || student.level == filterLevel
            val matchesGroup = filterGroup.isEmpty() || student.group == filterGroup
            val matchesStatus = when (filterStatus) {
                "archived" -> student.archived
                "all" -> true
                else -> !student.archived
            }
            matchesQuery && matchesLevel && matchesGroup && matchesStatus
        }
    }

    val visibleActive = visibleStudents.filter { !it.archived }
    val visibleArchived = visibleStudents.filter { it.archived }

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
                    eyebrow = "DOSSIERS SCOLAIRES",
                    title = "Élèves",
                    subtitle = "Recherchez une fiche, consultez son bilan financier ou gérez son parcours.",
                    trailing = if (uiState.canEditFinances) {
                        {
                            CapPrimaryButton(
                                text = "Ajouter",
                                icon = Icons.Rounded.Add,
                                onClick = {
                                    clearForm()
                                    viewModel.setStudentFormExpanded(true)
                                },
                                modifier = Modifier.testTag("add_student_shortcut")
                            )
                        }
                    } else null
                )

                if (uiState.studentMessage.isNotBlank()) {
                    InlineStatusBanner(
                        message = uiState.studentMessage,
                        isError = uiState.studentIsError
                    )
                }

                if (uiState.canEditFinances) {
                    DisclosureCard(
                        title = if (editingStudent != null) "Modifier la fiche de ${editingStudent.name}" else "Ajouter ou modifier une fiche",
                        subtitle = "Informations scolaires et administratives",
                        expanded = uiState.studentFormExpanded,
                        onToggle = { viewModel.setStudentFormExpanded(!uiState.studentFormExpanded) },
                        testTag = "student_form_disclosure"
                    ) {
                        CapTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = "Nom complet de l’élève",
                            testTag = "student_name_input"
                        )
                        CapDropdownField(
                            label = "Niveau scolaire",
                            selectedValue = level,
                            options = listOf("" to "Choisir un niveau") + CapSavoirConstants.LEVELS.map { it to it },
                            onSelect = { level = it },
                            testTag = "student_level_dropdown"
                        )
                        CapTextField(
                            value = parent,
                            onValueChange = { parent = it },
                            label = "Parent ou responsable",
                            testTag = "student_parent_input"
                        )
                        CapTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = "Téléphone du responsable",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            testTag = "student_phone_input"
                        )
                        CapDropdownField(
                            label = "Groupe",
                            selectedValue = group,
                            options = listOf("" to "Choisir un groupe") + dynamicGroupOptions,
                            onSelect = { group = it },
                            testTag = "student_group_dropdown"
                        )
                        if (editingStudent != null && group.isNotBlank() && group != editingStudent.group) {
                            CapTextField(
                                value = groupChangeReason,
                                onValueChange = { groupChangeReason = it },
                                label = "Motif du changement de groupe (historique daté)",
                                placeholder = "Ex. disponibilité du parent"
                            )
                        }
                        CapDatePickerField(
                            label = "Date de début",
                            isoDate = startDate,
                            onDateSelected = { startDate = it },
                            enabled = editingStudent == null,
                            testTag = "student_start_date_picker"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = editingStudent == null) {
                                    registrationExempted = !registrationExempted
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = registrationExempted,
                                onCheckedChange = { if (editingStudent == null) registrationExempted = it },
                                enabled = editingStudent == null,
                                colors = CheckboxDefaults.colors(checkedColor = CapNavy)
                            )
                            Text(
                                text = "Exonérer les frais d’inscription (${CapSavoirConstants.formatMoney(uiState.settings.registrationFee)})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (editingStudent == null) CapNavy else CapMuted
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CapPrimaryButton(
                                text = if (editingStudent != null) "Enregistrer les modifications" else "Enregistrer la fiche",
                                onClick = {
                                    viewModel.saveStudent(
                                        name = name,
                                        level = level,
                                        parent = parent,
                                        phone = phone,
                                        group = group,
                                        startDate = startDate,
                                        registrationExempted = registrationExempted,
                                        groupChangeReason = groupChangeReason,
                                        onSaved = ::clearForm
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("save_student_button")
                            )
                            CapSecondaryButton(
                                text = if (editingStudent != null) "Annuler" else "Effacer",
                                onClick = ::clearForm,
                                modifier = Modifier.testTag("reset_student_form_button")
                            )
                        }
                    }
                }

                // Directory Filter Bar
                SectionSurfaceCard {
                    SectionHeader(
                        eyebrow = "ANNUAIRE",
                        title = "Liste des élèves",
                        subtitle = "$activeCount actif(s) · $archivedCount archivé(s) · affichage ${visibleStudents.size}/${uiState.students.size}"
                    )
                    CapSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = "Rechercher",
                        placeholder = "Nom, responsable, téléphone",
                        testTag = "student_search_input"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CapDropdownField(
                            label = "Niveau",
                            selectedValue = filterLevel,
                            options = listOf("" to "Tous") + CapSavoirConstants.LEVELS.map { it to it },
                            onSelect = { filterLevel = it },
                            modifier = Modifier.weight(1f)
                        )
                        CapDropdownField(
                            label = "Groupe",
                            selectedValue = filterGroup,
                            options = listOf("" to "Tous") + uiState.attendanceAvailableGroups.map { it to it },
                            onSelect = { filterGroup = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("student_status_filter"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "active" to "Actifs ($activeCount)",
                            "archived" to "Archivés ($archivedCount)",
                            "all" to "Tous (${uiState.students.size})"
                        ).forEach { (key, label) ->
                            CapFilterPill(
                                selected = filterStatus == key,
                                label = label,
                                onClick = { filterStatus = key },
                                modifier = Modifier.testTag("student_status_filter_$key")
                            )
                        }
                    }
                }
            }
        }

        if (visibleStudents.isEmpty()) {
            item {
                SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                    EmptyStateCopy(
                        text = if (uiState.students.isEmpty()) "Aucun élève enregistré pour le moment."
                        else "Aucun élève ne correspond à ces critères.",
                        showIllustration = uiState.students.isEmpty()
                    )
                }
            }
        } else {
            if (filterStatus != "archived") {
                item {
                    Text(
                        text = "ÉLÈVES ACTIFS (${visibleActive.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = CapMuted,
                        modifier = Modifier
                            .widthIn(max = 1120.dp)
                            .fillMaxWidth()
                    )
                }
                if (visibleActive.isEmpty()) {
                    item {
                        SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                            EmptyStateCopy("Aucun élève actif dans cette sélection.")
                        }
                    }
                } else {
                    items(visibleActive, key = { it.id }) { student ->
                        StudentCard(
                            student = student,
                            uiState = uiState,
                            canEdit = uiState.canEditFinances,
                            onView = { viewModel.openStudentDetails(student.id) },
                            onEdit = { viewModel.startEditStudent(student) },
                            onArchive = { archiveConfirmStudent = student },
                            onRestore = {}
                        )
                    }
                }
            }
            if (filterStatus != "active") {
                item {
                    Text(
                        text = "ÉLÈVES ARCHIVÉS (${visibleArchived.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = CapMuted,
                        modifier = Modifier
                            .widthIn(max = 1120.dp)
                            .fillMaxWidth()
                    )
                }
                if (visibleArchived.isEmpty()) {
                    item {
                        SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                            EmptyStateCopy("Aucun élève archivé dans cette sélection.")
                        }
                    }
                } else {
                    items(visibleArchived, key = { it.id }) { student ->
                        StudentCard(
                            student = student,
                            uiState = uiState,
                            canEdit = uiState.canEditFinances,
                            onView = { viewModel.openStudentDetails(student.id) },
                            onEdit = {},
                            onArchive = {},
                            onRestore = { viewModel.setStudentArchived(student, false) }
                        )
                    }
                }
            }
        }

        // Backup & Restore section
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxWidth()
            ) {
                DisclosureCard(
                    title = "Sauvegardes et restauration",
                    subtitle = "Exporter les données ou restaurer une sauvegarde vérifiée",
                    expanded = backupExpanded,
                    onToggle = { backupExpanded = !backupExpanded },
                    testTag = "backup_section_disclosure"
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CapWarningBg,
                        border = BorderStroke(1.dp, CapWarningBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Avant une restauration",
                                style = MaterialTheme.typography.titleSmall,
                                color = CapWarningText
                            )
                            Text(
                                text = "Une sauvegarde complète préalable sera préparée, enregistrée et vérifiée avant le remplacement. La restauration est réservée au rôle Direction (Admin).",
                                style = MaterialTheme.typography.bodySmall,
                                color = CapWarningText
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CapSecondaryButton(
                            text = "Télécharger sauvegarde JSON",
                            icon = Icons.Rounded.Download,
                            onClick = { viewModel.requestBackupExport() },
                            modifier = Modifier.testTag("export_backup_button")
                        )
                        CapSecondaryButton(
                            text = "Exporter élèves (CSV)",
                            icon = Icons.Rounded.TableView,
                            onClick = { viewModel.requestCsvExport() },
                            modifier = Modifier.testTag("export_csv_button")
                        )
                    }
                    if (uiState.canEditAdminSettings) {
                        CapNavyButton(
                            text = "Restaurer une sauvegarde JSON",
                            icon = Icons.Rounded.FileUpload,
                            onClick = onPickRestoreFile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_backup_button")
                        )
                    }
                }
            }
        }
    }

    if (archiveConfirmStudent != null) {
        val target = archiveConfirmStudent!!
        AlertDialog(
            onDismissRequest = { archiveConfirmStudent = null },
            title = { Text("Archiver la fiche ?") },
            text = { Text("Archiver la fiche de ${target.name} ? Sa fiche et son historique seront conservés.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setStudentArchived(target, true)
                    archiveConfirmStudent = null
                }) {
                    Text("Archiver", color = CapNavy, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { archiveConfirmStudent = null }) {
                    Text("Annuler", color = CapMuted)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentCard(
    student: StudentRecord,
    uiState: CapSavoirUiState,
    canEdit: Boolean,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit
) {
    val financial = remember(student.id, uiState.ledger) {
        CapSavoirConstants.computeStudentFinancialSummary(
            student = student,
            ledger = uiState.ledger,
            balanceForCharge = BackupValidator::chargeBalance,
            balanceForCredit = BackupValidator::creditBalance
        )
    }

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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onView)
                    .testTag("student_card_name_${student.id}"),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarMonogram(
                    name = student.name,
                    containerColor = if (student.archived) CapArchivedBg else CapMistBlue,
                    contentColor = if (student.archived) CapArchivedText else CapNavy
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = student.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = CapNavy,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Voir la fiche",
                            tint = CapMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (student.level.isNotBlank()) {
                            StatusPill(student.level, CapMistBlue, CapNavy)
                        }
                        if (student.group.isNotBlank()) {
                            StatusPill(student.group, CapLavender, CapLavenderText)
                        }
                        StatusPill(
                            text = if (student.archived) "Archivé" else "Actif",
                            bgColor = if (student.archived) CapArchivedBg else CapSuccessBg,
                            textColor = if (student.archived) CapArchivedText else CapSuccessText
                        )
                    }
                }
                if (financial.totalRemainingDue > 0) {
                    StatusPill(
                        text = "Dû : ${CapSavoirConstants.formatMoney(financial.totalRemainingDue)}",
                        bgColor = CapDangerBg,
                        textColor = CapDangerText
                    )
                } else if (financial.totalCharged > 0) {
                    StatusPill(
                        text = "À jour",
                        bgColor = CapSuccessBg,
                        textColor = CapSuccessText
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CapCanvas
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = CapMuted, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Responsable : ${student.parent.ifBlank { "Non renseigné" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CapNavy
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = CapMuted, modifier = Modifier.size(14.dp))
                        Text(
                            text = "${student.phone.ifBlank { "Sans tél." }} · Début ${CapSavoirConstants.formatDate(student.startDate)} · " +
                                if (student.registrationExempted) "Exonéré" else "Inscr. ${CapSavoirConstants.formatMoney(uiState.settings.registrationFee)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CapMuted
                        )
                    }
                }
            }

            if (canEdit) {
                HorizontalDivider(color = CapBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!student.archived) {
                        CapSecondaryButton(
                            text = "Modifier",
                            icon = Icons.Rounded.Edit,
                            onClick = onEdit,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_student_${student.id}")
                        )
                        CapNavyButton(
                            text = "Archiver",
                            icon = Icons.Rounded.Archive,
                            onClick = onArchive,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("archive_student_${student.id}")
                        )
                    } else {
                        CapNavyButton(
                            text = "Restaurer",
                            icon = Icons.Rounded.Restore,
                            onClick = onRestore,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_student_${student.id}")
                        )
                    }
                }
            }
        }
    }
}
