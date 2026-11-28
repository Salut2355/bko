package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.data.model.GroupConfigRecord
import com.example.data.remote.CloudSyncStatus
import com.example.domain.CapSavoirConstants
import com.example.ui.CapSavoirUiState
import com.example.ui.CapSavoirViewModel
import com.example.ui.components.AvatarMonogram
import com.example.ui.components.CapDropdownField
import com.example.ui.components.CapNavyButton
import com.example.ui.components.CapPrimaryButton
import com.example.ui.components.CapSearchField
import com.example.ui.components.CapSecondaryButton
import com.example.ui.components.CapTextField
import com.example.ui.components.EditorialPageHeader
import com.example.ui.components.EmptyStateCopy
import com.example.ui.components.InlineStatusBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SectionSurfaceCard
import com.example.ui.components.StatusPill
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: CapSavoirUiState,
    viewModel: CapSavoirViewModel,
    onPickRestoreFile: () -> Unit,
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val s = uiState.settings

    var centerName by rememberSaveable { mutableStateOf(s.centerName) }
    var centerSubtitle by rememberSaveable { mutableStateOf(s.centerSubtitle) }
    var phone by rememberSaveable { mutableStateOf(s.phone) }
    var receiptPrefix by rememberSaveable { mutableStateOf(s.receiptPrefix) }
    var regFee by rememberSaveable { mutableStateOf(s.registrationFee.toString()) }
    var primaryFee by rememberSaveable { mutableStateOf(s.primaryMonthlyFee.toString()) }
    var collegeFee by rememberSaveable { mutableStateOf(s.collegeMonthlyFee.toString()) }
    var graceDays by rememberSaveable { mutableStateOf(s.graceDays.toString()) }
    var nextSeq by rememberSaveable { mutableStateOf(s.nextReceiptSequence.toString()) }

    LaunchedEffect(s) {
        centerName = s.centerName
        centerSubtitle = s.centerSubtitle
        phone = s.phone
        receiptPrefix = s.receiptPrefix
        regFee = s.registrationFee.toString()
        primaryFee = s.primaryMonthlyFee.toString()
        collegeFee = s.collegeMonthlyFee.toString()
        graceDays = s.graceDays.toString()
        nextSeq = s.nextReceiptSequence.toString()
    }

    var roleDraft by remember(s.activeRole) { mutableStateOf(s.activeRole) }
    var actorNameDraft by remember(s.activeActorName) { mutableStateOf(s.activeActorName) }
    var switchPinAttempt by remember { mutableStateOf("") }

    var newPinInput by remember { mutableStateOf("") }
    var currentPinInput by remember { mutableStateOf("") }

    var editingGroup by remember { mutableStateOf<GroupConfigRecord?>(null) }
    var auditSearch by rememberSaveable { mutableStateOf("") }

    val filteredAudit = remember(uiState.ledger.auditEvents, auditSearch) {
        val q = auditSearch.trim().lowercase()
        uiState.ledger.auditEvents
            .filter {
                q.isEmpty() || listOf(it.actor, it.action, it.summary, it.reason).any { f -> f.lowercase().contains(q) }
            }
            .sortedByDescending { it.timestamp }
            .take(40)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            EditorialPageHeader(
                eyebrow = "ADMINISTRATION & SÉCURITÉ",
                title = "Paramètres du centre",
                subtitle = "Identité, tarifs dynamiques, groupes, contrôle d'accès par rôle, code PIN local et journal d'audit.",
                modifier = Modifier.widthIn(max = 1120.dp)
            )
        }

        if (uiState.settingsMessage.isNotBlank()) {
            item {
                InlineStatusBanner(
                    message = uiState.settingsMessage,
                    isError = uiState.settingsIsError,
                    modifier = Modifier.widthIn(max = 1120.dp)
                )
            }
        }

        // 0. Multi-device Cloud Sync & Google Account
        item {
            val (statusLabel, statusBg, statusFg) = when (uiState.cloudSyncStatus) {
                is CloudSyncStatus.Synced -> Triple("Synchronisé", CapSuccessBg, CapSuccessText)
                is CloudSyncStatus.Syncing -> Triple("Synchronisation…", CapWarningBg, CapWarningText)
                is CloudSyncStatus.Error -> Triple("Hors ligne / Erreur", CapDangerBg, CapDangerText)
                CloudSyncStatus.Idle -> Triple("En attente", CapMistBlue, CapNavy)
            }
            SectionSurfaceCard(
                modifier = Modifier.widthIn(max = 1120.dp),
                containerColor = CapMistBlue.copy(alpha = 0.28f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarMonogram(
                        name = uiState.userDisplayName.ifBlank { "Google" },
                        containerColor = CapNavy,
                        contentColor = CapOrange
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SYNCHRONISATION MULTI-APPAREILS",
                            style = MaterialTheme.typography.labelSmall,
                            color = CapMuted
                        )
                        Text(
                            text = uiState.userDisplayName.ifBlank { "Compte Google connecté" },
                            style = MaterialTheme.typography.titleMedium,
                            color = CapNavy,
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.userEmail.isNotBlank()) {
                            Text(
                                text = uiState.userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = CapMuted
                            )
                        }
                    }
                    StatusPill(text = statusLabel, bgColor = statusBg, textColor = statusFg)
                }
                Text(
                    text = "Les données locales Room sont synchronisées avec Cloud Firestore pour retrouver vos fiches, présences et finances sur tous vos appareils.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CapMuted
                )
                if (uiState.cloudSyncStatus is CloudSyncStatus.Error) {
                    InlineStatusBanner(
                        message = uiState.cloudSyncStatus.message,
                        isError = true
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CapPrimaryButton(
                        text = "Synchroniser maintenant",
                        icon = Icons.Rounded.CloudSync,
                        onClick = viewModel::triggerCloudSync,
                        modifier = Modifier.testTag("settings_sync_now_btn")
                    )
                    CapSecondaryButton(
                        text = "Se déconnecter",
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        onClick = onSignOut,
                        modifier = Modifier.testTag("settings_sign_out_btn")
                    )
                }
            }
        }

        // 1. Center Identity & Tariffs
        item {
            SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                SectionHeader(
                    eyebrow = "IDENTITÉ & TARIFICATION",
                    title = "Centre et barèmes FCFA",
                    subtitle = if (uiState.canEditAdminSettings) null else "Lecture seule : réservé au rôle Direction (Admin)."
                )
                CapTextField(
                    value = centerName,
                    onValueChange = { centerName = it },
                    label = "Nom du centre",
                    enabled = uiState.canEditAdminSettings,
                    testTag = "settings_center_name"
                )
                CapTextField(
                    value = centerSubtitle,
                    onValueChange = { centerSubtitle = it },
                    label = "Localisation / sous-titre",
                    enabled = uiState.canEditAdminSettings,
                    testTag = "settings_center_subtitle"
                )
                CapTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = "Téléphone du centre",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    enabled = uiState.canEditAdminSettings
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CapTextField(
                        value = receiptPrefix,
                        onValueChange = { receiptPrefix = it },
                        label = "Préfixe reçu",
                        enabled = uiState.canEditAdminSettings,
                        modifier = Modifier.weight(1f)
                    )
                    CapTextField(
                        value = nextSeq,
                        onValueChange = { if (it.all(Char::isDigit)) nextSeq = it },
                        label = "Prochain N° (>=10)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = uiState.canEditAdminSettings,
                        modifier = Modifier.weight(1f),
                        testTag = "settings_next_receipt_seq"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CapTextField(
                        value = regFee,
                        onValueChange = { if (it.all(Char::isDigit)) regFee = it },
                        label = "Inscription (FCFA)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = uiState.canEditAdminSettings,
                        modifier = Modifier.weight(1f)
                    )
                    CapTextField(
                        value = graceDays,
                        onValueChange = { if (it.all(Char::isDigit)) graceDays = it },
                        label = "Grâce (jours)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = uiState.canEditAdminSettings,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CapTextField(
                        value = primaryFee,
                        onValueChange = { if (it.all(Char::isDigit)) primaryFee = it },
                        label = "Mensualité Primaire",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = uiState.canEditAdminSettings,
                        modifier = Modifier.weight(1f)
                    )
                    CapTextField(
                        value = collegeFee,
                        onValueChange = { if (it.all(Char::isDigit)) collegeFee = it },
                        label = "Mensualité Collège",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = uiState.canEditAdminSettings,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (uiState.canEditAdminSettings) {
                    CapPrimaryButton(
                        text = "Enregistrer les paramètres",
                        onClick = {
                            viewModel.updateCenterSettings(
                                centerName, centerSubtitle, phone, receiptPrefix,
                                regFee, primaryFee, collegeFee, graceDays, nextSeq
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_save_btn")
                    )
                }
            }
        }

        // 2. Group Configs
        item {
            SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                SectionHeader(
                    eyebrow = "GROUPES & CRÉNEAUX",
                    title = "Configuration des groupes",
                    actionLabel = if (uiState.canEditAdminSettings) "＋ Nouveau" else null,
                    actionTag = "settings_new_group_btn",
                    onAction = if (uiState.canEditAdminSettings) {
                        {
                            editingGroup = GroupConfigRecord(
                                id = "",
                                code = "G${uiState.groupConfigs.size + 1}",
                                label = "Groupe G${uiState.groupConfigs.size + 1}",
                                scheduleDays = listOf(6),
                                scheduleText = "Samedi",
                                hours = "16 h – 18 h",
                                teacherName = "",
                                capacity = 20,
                                active = true
                            )
                        }
                    } else null
                )
                uiState.groupConfigs.forEach { cfg ->
                    HorizontalDivider(color = CapBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CapNavy),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cfg.code.take(4),
                                style = MaterialTheme.typography.labelMedium,
                                color = CapOrange,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${cfg.code} · ${cfg.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = CapNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${cfg.scheduleText} · ${cfg.hours} · Capacité ${cfg.capacity}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CapMuted
                            )
                            if (cfg.teacherName.isNotBlank()) {
                                Text("Enseignant : ${cfg.teacherName}", style = MaterialTheme.typography.bodySmall, color = CapNavy)
                            }
                        }
                        if (uiState.canEditAdminSettings) {
                            CapSecondaryButton(
                                text = "Modifier",
                                icon = Icons.Rounded.Edit,
                                onClick = { editingGroup = cfg },
                                modifier = Modifier.testTag("settings_edit_group_${cfg.code}")
                            )
                        }
                    }
                }
            }
        }

        // 3. Operator Roles & PIN Security
        item {
            SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                SectionHeader(
                    eyebrow = "DROITS D'ACCÈS & VERROUILLAGE",
                    title = "Opérateur actif et code PIN"
                )
                CapDropdownField(
                    label = "Rôle actif",
                    selectedValue = roleDraft,
                    options = CapSavoirConstants.ROLES,
                    onSelect = { roleDraft = it },
                    testTag = "settings_role_select"
                )
                CapTextField(
                    value = actorNameDraft,
                    onValueChange = { actorNameDraft = it },
                    label = "Nom de l'opérateur (traçabilité audit)",
                    testTag = "settings_actor_name_input"
                )
                if (s.pinEnabled && roleDraft == "admin" && s.activeRole != "admin") {
                    CapTextField(
                        value = switchPinAttempt,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) switchPinAttempt = it },
                        label = "Code PIN Direction requis",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        testTag = "settings_switch_pin_input"
                    )
                }
                CapNavyButton(
                    text = "Appliquer le rôle actif",
                    onClick = {
                        viewModel.switchActiveOperator(roleDraft, actorNameDraft, switchPinAttempt) {
                            switchPinAttempt = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_apply_role_btn")
                )

                if (uiState.canEditAdminSettings) {
                    HorizontalDivider(color = CapBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Code PIN local",
                            style = MaterialTheme.typography.titleSmall,
                            color = CapNavy,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = if (s.pinEnabled) "Activé" else "Désactivé",
                            bgColor = if (s.pinEnabled) CapSuccessBg else CapMistBlue,
                            textColor = if (s.pinEnabled) CapSuccessText else CapNavy
                        )
                    }
                    if (s.pinEnabled) {
                        CapTextField(
                            value = currentPinInput,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) currentPinInput = it },
                            label = "Code PIN actuel",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            testTag = "settings_current_pin_input"
                        )
                    }
                    CapTextField(
                        value = newPinInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPinInput = it },
                        label = "Nouveau code PIN (4 à 6 chiffres)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        testTag = "settings_new_pin_input"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CapPrimaryButton(
                            text = if (s.pinEnabled) "Mettre à jour le PIN" else "Activer le PIN",
                            onClick = {
                                viewModel.updateSecurityPin(true, newPinInput, currentPinInput) {
                                    newPinInput = ""
                                    currentPinInput = ""
                                }
                            },
                            modifier = Modifier.testTag("settings_enable_pin_btn")
                        )
                        if (s.pinEnabled) {
                            CapSecondaryButton(
                                text = "Verrouiller",
                                icon = Icons.Rounded.Lock,
                                onClick = viewModel::lockSession,
                                modifier = Modifier.testTag("settings_lock_now_btn")
                            )
                            CapSecondaryButton(
                                text = "Désactiver le PIN",
                                onClick = {
                                    viewModel.updateSecurityPin(false, "", currentPinInput) {
                                        currentPinInput = ""
                                        newPinInput = ""
                                    }
                                },
                                modifier = Modifier.testTag("settings_disable_pin_btn")
                            )
                        }
                    }
                }
            }
        }

        // 4. Backup & Restore
        item {
            SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                SectionHeader(
                    eyebrow = "SAUVEGARDE & RESTAURATION",
                    title = "Continuité des données locales",
                    subtitle = "Empreinte SHA-256 vérifiée automatiquement lors des restaurations."
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CapNavyButton(
                        text = "Exporter la sauvegarde JSON",
                        icon = Icons.Rounded.Download,
                        onClick = viewModel::requestBackupExport,
                        modifier = Modifier.testTag("settings_backup_btn")
                    )
                    if (uiState.canEditAdminSettings) {
                        CapSecondaryButton(
                            text = "Restaurer une sauvegarde",
                            icon = Icons.Rounded.FileUpload,
                            onClick = onPickRestoreFile,
                            modifier = Modifier.testTag("settings_restore_btn")
                        )
                    }
                }
            }
        }

        // 5. Audit Trail
        item {
            SectionSurfaceCard(modifier = Modifier.widthIn(max = 1120.dp)) {
                SectionHeader(
                    eyebrow = "TRAÇABILITÉ IMMUABLE",
                    title = "Journal d'audit (${uiState.ledger.auditEvents.size})"
                )
                CapSearchField(
                    value = auditSearch,
                    onValueChange = { auditSearch = it },
                    label = "Filtrer l'audit",
                    placeholder = "Acteur, action, motif",
                    testTag = "settings_audit_search"
                )
                if (filteredAudit.isEmpty()) {
                    EmptyStateCopy("Aucun événement d'audit correspondant.")
                } else {
                    filteredAudit.forEach { ev ->
                        HorizontalDivider(color = CapBorder)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ev.summary,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CapNavy,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(ev.action, CapMistBlue, CapNavy)
                            }
                            Text(
                                text = "${CapSavoirConstants.formatDateTime(ev.timestamp)} · ${ev.actor} (${ev.role})",
                                style = MaterialTheme.typography.bodySmall,
                                color = CapMuted
                            )
                            if (ev.reason.isNotBlank()) {
                                Text(
                                    text = "Motif : ${ev.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CapNavy
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingGroup?.let { target ->
        EditGroupConfigDialog(
            initial = target,
            onDismiss = { editingGroup = null },
            onSave = { updated ->
                viewModel.saveGroupConfig(updated) {
                    editingGroup = null
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditGroupConfigDialog(
    initial: GroupConfigRecord,
    onDismiss: () -> Unit,
    onSave: (GroupConfigRecord) -> Unit
) {
    var code by remember(initial.id) { mutableStateOf(initial.code) }
    var label by remember(initial.id) { mutableStateOf(initial.label) }
    var hours by remember(initial.id) { mutableStateOf(initial.hours) }
    var teacher by remember(initial.id) { mutableStateOf(initial.teacherName) }
    var capacityText by remember(initial.id) { mutableStateOf(initial.capacity.toString()) }
    var selectedDays by remember(initial.id) { mutableStateOf(initial.scheduleDays.toSet()) }
    var active by remember(initial.id) { mutableStateOf(initial.active) }

    val days = listOf(
        1 to "Lun", 2 to "Mar", 3 to "Mer", 4 to "Jeu", 5 to "Ven", 6 to "Sam", 7 to "Dim"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nouveau groupe" else "Modifier ${initial.code}", color = CapNavy) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CapTextField(value = code, onValueChange = { code = it }, label = "Code court (ex: G1)")
                CapTextField(value = label, onValueChange = { label = it }, label = "Libellé du groupe")
                CapTextField(value = hours, onValueChange = { hours = it }, label = "Horaires (ex: 16 h – 18 h)")
                CapTextField(value = teacher, onValueChange = { teacher = it }, label = "Enseignant responsable")
                CapTextField(
                    value = capacityText,
                    onValueChange = { if (it.all(Char::isDigit)) capacityText = it },
                    label = "Capacité maximale",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Text("Jours de cours :", style = MaterialTheme.typography.labelMedium, color = CapNavy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    days.forEach { (num, shortName) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = num in selectedDays,
                                onCheckedChange = { checked ->
                                    selectedDays = if (checked) selectedDays + num else selectedDays - num
                                },
                                colors = CheckboxDefaults.colors(checkedColor = CapNavy)
                            )
                            Text(shortName, style = MaterialTheme.typography.bodySmall, color = CapNavy)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Groupe actif", style = MaterialTheme.typography.bodyMedium, color = CapNavy)
                    Switch(
                        checked = active,
                        onCheckedChange = { active = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = CapGreen)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cap = capacityText.toIntOrNull()?.coerceAtLeast(1) ?: 20
                onSave(
                    initial.copy(
                        code = code,
                        label = label,
                        hours = hours,
                        teacherName = teacher,
                        capacity = cap,
                        scheduleDays = selectedDays.sorted(),
                        active = active
                    )
                )
            }) {
                Text("Enregistrer", color = CapNavy, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = CapMuted) }
        }
    )
}
