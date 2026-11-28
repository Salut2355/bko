package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ProspectRecord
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
import com.example.ui.components.MetricCard
import com.example.ui.components.MetricTone
import com.example.ui.components.SectionSurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CapArchivedBg
import com.example.ui.theme.CapArchivedText
import com.example.ui.theme.CapBorder
import com.example.ui.theme.CapCanvas
import com.example.ui.theme.CapMistBlue
import com.example.ui.theme.CapMuted
import com.example.ui.theme.CapNavy
import com.example.ui.theme.CapSuccessBg
import com.example.ui.theme.CapSuccessText
import com.example.ui.theme.CapWarningBg
import com.example.ui.theme.CapWarningText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProspectsScreen(
    uiState: CapSavoirUiState,
    viewModel: CapSavoirViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val groupOptions = remember(uiState.groupConfigs) {
        CapSavoirConstants.buildProspectGroupOptions(uiState.groupConfigs)
    }

    var formExpanded by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf("Tous") }

    var newName by rememberSaveable { mutableStateOf("") }
    var newPhone by rememberSaveable { mutableStateOf("") }
    var newLevel by rememberSaveable { mutableStateOf("") }
    var newGroup by rememberSaveable { mutableStateOf("") }
    var newStatus by rememberSaveable { mutableStateOf("À contacter") }
    var newNote by rememberSaveable { mutableStateOf("") }

    var editingProspect by remember { mutableStateOf<ProspectRecord?>(null) }
    var noteTargetProspect by remember { mutableStateOf<ProspectRecord?>(null) }
    var convertTargetProspect by remember { mutableStateOf<ProspectRecord?>(null) }

    val toContactCount = uiState.ledger.prospects.count { it.status == "À contacter" }
    val contactedCount = uiState.ledger.prospects.count { it.status == "Contacté" }
    val enrolledCount = uiState.ledger.prospects.count { it.status == "Inscrit" }

    val filteredProspects = remember(uiState.ledger.prospects, search, statusFilter) {
        val q = search.trim().lowercase()
        uiState.ledger.prospects
            .filter { p ->
                val matchesStatus = statusFilter == "Tous" || p.status == statusFilter
                val matchesSearch = q.isEmpty() ||
                    listOf(p.name, p.phone, p.level, p.group, p.notesSummary).any { it.lowercase().contains(q) }
                matchesStatus && matchesSearch
            }
            .sortedByDescending { it.updatedAt.ifBlank { it.createdAt } }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            EditorialPageHeader(
                eyebrow = "PROSPECTION & INSCRIPTIONS",
                title = "Prospects et demandes",
                subtitle = "Suivez les contacts des familles, ajoutez des notes de rappel et convertissez directement en élève inscrit.",
                modifier = Modifier.widthIn(max = 1120.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    value = toContactCount.toString(),
                    label = "À contacter",
                    tone = if (toContactCount > 0) MetricTone.WARNING else MetricTone.NEUTRAL,
                    icon = Icons.Rounded.Schedule,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    value = contactedCount.toString(),
                    label = "Contactés",
                    tone = MetricTone.NEUTRAL,
                    icon = Icons.Rounded.MarkEmailRead,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    value = enrolledCount.toString(),
                    label = "Inscrits",
                    tone = MetricTone.POSITIVE,
                    icon = Icons.Rounded.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (uiState.prospectsMessage.isNotBlank()) {
            item {
                InlineStatusBanner(
                    message = uiState.prospectsMessage,
                    isError = uiState.prospectsIsError,
                    modifier = Modifier.widthIn(max = 1120.dp)
                )
            }
        }

        item {
            BoxWidthWrapper {
                DisclosureCard(
                    title = "Enregistrer un nouveau prospect",
                    subtitle = "Nom de l'élève pressenti, téléphone, niveau et première note",
                    expanded = formExpanded,
                    onToggle = { formExpanded = !formExpanded },
                    testTag = "prospect_add_disclosure"
                ) {
                    CapTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = "Nom complet",
                        testTag = "prospect_name_input"
                    )
                    CapTextField(
                        value = newPhone,
                        onValueChange = { newPhone = it },
                        label = "Téléphone du parent",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        testTag = "prospect_phone_input"
                    )
                    CapDropdownField(
                        label = "Niveau souhaité",
                        selectedValue = newLevel,
                        options = CapSavoirConstants.LEVELS.map { it to it },
                        onSelect = { newLevel = it },
                        testTag = "prospect_level_select"
                    )
                    CapDropdownField(
                        label = "Groupe pressenti",
                        selectedValue = newGroup,
                        options = groupOptions,
                        onSelect = { newGroup = it },
                        testTag = "prospect_group_select"
                    )
                    CapDropdownField(
                        label = "Statut initial",
                        selectedValue = newStatus,
                        options = CapSavoirConstants.PROSPECT_STATUSES.map { it to it },
                        onSelect = { newStatus = it },
                        testTag = "prospect_status_select"
                    )
                    CapTextField(
                        value = newNote,
                        onValueChange = { newNote = it },
                        label = "Note initiale (facultative)",
                        singleLine = false,
                        testTag = "prospect_initial_note_input"
                    )
                    CapPrimaryButton(
                        text = "Enregistrer le prospect",
                        onClick = {
                            viewModel.addProspect(newName, newPhone, newLevel, newGroup, newStatus, newNote) {
                                newName = ""
                                newPhone = ""
                                newLevel = ""
                                newGroup = ""
                                newStatus = "À contacter"
                                newNote = ""
                                formExpanded = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prospect_save_btn")
                    )
                }
            }
        }

        item {
            SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                CapSearchField(
                    value = search,
                    onValueChange = { search = it },
                    label = "Rechercher un prospect",
                    placeholder = "Nom, téléphone, note",
                    testTag = "prospect_search_input"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val statuses = listOf("Tous") + CapSavoirConstants.PROSPECT_STATUSES
                    statuses.forEach { st ->
                        val selected = statusFilter == st
                        CapFilterPill(
                            selected = selected,
                            label = st,
                            onClick = { statusFilter = st },
                            modifier = Modifier.testTag("prospect_filter_$st")
                        )
                    }
                }
            }
        }

        if (filteredProspects.isEmpty()) {
            item {
                SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                    EmptyStateCopy(
                        text = "Aucun prospect correspondant pour ce filtre.",
                        showIllustration = uiState.ledger.prospects.isEmpty()
                    )
                }
            }
        } else {
            items(filteredProspects, key = { it.id }) { prospect ->
                val notes = uiState.ledger.prospectNotes
                    .filter { it.prospectId == prospect.id }
                    .sortedByDescending { it.createdAt }
                val (pillBg, pillFg) = when (prospect.status) {
                    "À contacter" -> CapWarningBg to CapWarningText
                    "Contacté" -> CapMistBlue to CapNavy
                    "Inscrit" -> CapSuccessBg to CapSuccessText
                    else -> CapArchivedBg to CapArchivedText
                }

                SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarMonogram(name = prospect.name, containerColor = pillBg, contentColor = pillFg)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prospect.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = CapNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${prospect.level.ifBlank { "Niveau ?" }} · ${prospect.group.ifBlank { "Groupe ?" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CapMuted
                            )
                            if (prospect.phone.isNotBlank()) {
                                Text(
                                    text = "Tél. : ${prospect.phone}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CapNavy
                                )
                            }
                        }
                        StatusPill(text = prospect.status, bgColor = pillBg, textColor = pillFg)
                    }

                    if (!prospect.convertedStudentId.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CapSuccessBg,
                            border = BorderStroke(1.dp, CapBorder),
                            modifier = Modifier
                                .clickable { viewModel.openStudentDetails(prospect.convertedStudentId) }
                                .testTag("prospect_converted_link_${prospect.id}")
                        ) {
                            Text(
                                text = "Converti en élève · Voir la fiche individuelle →",
                                style = MaterialTheme.typography.labelMedium,
                                color = CapSuccessText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (notes.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CapCanvas
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Historique de suivi (${notes.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CapNavy
                                )
                                notes.take(3).forEach { n ->
                                    Text(
                                        text = "• ${CapSavoirConstants.formatDateTime(n.createdAt)} : ${n.note}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CapMuted
                                    )
                                }
                            }
                        }
                    } else if (prospect.notesSummary.isNotBlank()) {
                        Text(
                            text = "Note : ${prospect.notesSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CapMuted
                        )
                    }

                    HorizontalDivider(color = CapBorder)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (prospect.phone.isNotBlank()) {
                            CapSecondaryButton(
                                text = "Appeler",
                                icon = Icons.Rounded.Call,
                                onClick = {
                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${prospect.phone.trim()}"))
                                    runCatching { context.startActivity(dialIntent) }
                                },
                                modifier = Modifier.testTag("prospect_call_${prospect.id}")
                            )
                        }
                        CapSecondaryButton(
                            text = "Note",
                            icon = Icons.Rounded.NoteAdd,
                            onClick = { noteTargetProspect = prospect },
                            modifier = Modifier.testTag("prospect_note_btn_${prospect.id}")
                        )
                        CapSecondaryButton(
                            text = "Modifier",
                            icon = Icons.Rounded.Edit,
                            onClick = { editingProspect = prospect },
                            modifier = Modifier.testTag("prospect_edit_btn_${prospect.id}")
                        )
                        if (prospect.convertedStudentId.isNullOrBlank() && uiState.canEditFinances) {
                            CapNavyButton(
                                text = "Convertir en élève",
                                icon = Icons.Rounded.PersonAdd,
                                onClick = { convertTargetProspect = prospect },
                                modifier = Modifier.testTag("prospect_convert_btn_${prospect.id}")
                            )
                        }
                    }
                }
            }
        }
    }

    editingProspect?.let { target ->
        EditProspectDialog(
            prospect = target,
            groupOptions = groupOptions,
            onDismiss = { editingProspect = null },
            onSave = { name, phone, level, group, status ->
                viewModel.updateProspect(target.id, name, phone, level, group, status)
                editingProspect = null
            }
        )
    }

    noteTargetProspect?.let { target ->
        AddProspectNoteDialog(
            prospect = target,
            onDismiss = { noteTargetProspect = null },
            onSave = { noteText ->
                viewModel.addProspectNote(target.id, noteText) {
                    noteTargetProspect = null
                }
            }
        )
    }

    convertTargetProspect?.let { target ->
        ConvertProspectDialog(
            prospect = target,
            registrationFee = uiState.settings.registrationFee,
            onDismiss = { convertTargetProspect = null },
            onConfirm = { parent, startDate, exempted ->
                viewModel.convertProspectToStudent(target.id, parent, startDate, exempted) { student ->
                    convertTargetProspect = null
                    viewModel.openStudentDetails(student.id)
                }
            }
        )
    }
}

@Composable
private fun BoxWidthWrapper(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = 1120.dp)
            .fillMaxWidth()
    ) {
        content()
    }
}

@Composable
private fun EditProspectDialog(
    prospect: ProspectRecord,
    groupOptions: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember(prospect.id) { mutableStateOf(prospect.name) }
    var phone by remember(prospect.id) { mutableStateOf(prospect.phone) }
    var level by remember(prospect.id) { mutableStateOf(prospect.level) }
    var group by remember(prospect.id) { mutableStateOf(prospect.group) }
    var status by remember(prospect.id) { mutableStateOf(prospect.status) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modifier le prospect", color = CapNavy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CapTextField(value = name, onValueChange = { name = it }, label = "Nom complet")
                CapTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = "Téléphone",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                CapDropdownField(
                    label = "Niveau",
                    selectedValue = level,
                    options = CapSavoirConstants.LEVELS.map { it to it },
                    onSelect = { level = it }
                )
                CapDropdownField(
                    label = "Groupe",
                    selectedValue = group,
                    options = groupOptions,
                    onSelect = { group = it }
                )
                CapDropdownField(
                    label = "Statut",
                    selectedValue = status,
                    options = CapSavoirConstants.PROSPECT_STATUSES.map { it to it },
                    onSelect = { status = it }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, phone, level, group, status) }) {
                Text("Enregistrer", color = CapNavy, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = CapMuted) }
        }
    )
}

@Composable
private fun AddProspectNoteDialog(
    prospect: ProspectRecord,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var noteText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Note de suivi · ${prospect.name}", color = CapNavy) },
        text = {
            CapTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = "Compte rendu d'appel ou rappel",
                singleLine = false,
                testTag = "prospect_dialog_note_input"
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(noteText) }) {
                Text("Ajouter", color = CapNavy, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = CapMuted) }
        }
    )
}

@Composable
private fun ConvertProspectDialog(
    prospect: ProspectRecord,
    registrationFee: Int,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Boolean) -> Unit
) {
    var parent by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf(CapSavoirConstants.todayAbidjanDate()) }
    var exempted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Convertir en élève inscrit", color = CapNavy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${prospect.name} · ${prospect.level} · ${prospect.group}",
                    style = MaterialTheme.typography.titleSmall,
                    color = CapNavy
                )
                CapTextField(
                    value = parent,
                    onValueChange = { parent = it },
                    label = "Parent ou responsable (facultatif)",
                    testTag = "convert_prospect_parent_input"
                )
                CapDatePickerField(
                    label = "Date de début d'inscription",
                    isoDate = startDate,
                    onDateSelected = { startDate = it },
                    testTag = "convert_prospect_start_date"
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = exempted,
                        onCheckedChange = { exempted = it },
                        colors = CheckboxDefaults.colors(checkedColor = CapNavy)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Exonéré des frais d'inscription (${CapSavoirConstants.formatMoney(registrationFee)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = CapNavy
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(parent, startDate, exempted) }) {
                Text("Créer la fiche élève", color = CapNavy, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = CapMuted) }
        }
    )
}
