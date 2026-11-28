package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AttendanceEntry
import com.example.data.model.AttendanceSessionRecord
import com.example.data.model.CenterSettingsRecord
import com.example.data.model.ChargeRecord
import com.example.data.model.FullBackupPayload
import com.example.data.model.GroupConfigRecord
import com.example.data.model.OperationsLedger
import com.example.data.model.PaymentRecord
import com.example.data.model.StudentRecord
import com.example.data.remote.CloudSyncManager
import com.example.data.remote.CloudSyncStatus
import com.example.data.repository.BackupValidator
import com.example.data.repository.CapSavoirRepository
import com.example.domain.CapSavoirConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppRoute {
    DASHBOARD,
    STUDENTS,
    GROUPS,
    ATTENDANCE,
    OPERATIONS,
    PROSPECTS,
    REPORTS,
    SETTINGS
}

enum class FinanceTab {
    PAYMENTS,
    CHARGES,
    REFUNDS,
    TREASURY,
    JOURNAL
}

enum class OperationsPanel {
    RECONCILIATION,
    PAYMENT,
    REFUND,
    CREDIT,
    EXPENSE,
    INFLOW
}

data class AttendanceDraftRow(
    val studentId: String,
    val name: String,
    val isFormerOrOtherGroup: Boolean,
    val status: String,
    val reason: String
)

data class AttendanceDialogData(
    val title: String,
    val lines: List<String>
)

data class LegacyReconciliationDraft(
    val studentId: String,
    val studentName: String,
    val firstBillPeriod: String,
    val registrationStatus: String,
    val openingBalance: Int,
    val evidence: String
)

sealed interface RestoreFlowState {
    data object Idle : RestoreFlowState
    data class WaitingPreRestoreSave(
        val imported: FullBackupPayload,
        val preRestoreJson: String,
        val suggestedFilename: String
    ) : RestoreFlowState

    data class ConfirmPreRestoreRetained(
        val imported: FullBackupPayload
    ) : RestoreFlowState

    data class ConfirmOverwrite(
        val imported: FullBackupPayload
    ) : RestoreFlowState
}

sealed interface UiEffect {
    data class NavigateTo(val route: AppRoute) : UiEffect
    data class SaveDocument(
        val filename: String,
        val mimeType: String,
        val content: String,
        val isPreRestoreBackup: Boolean = false
    ) : UiEffect

    data class PrintHtml(val jobName: String, val html: String) : UiEffect
}

data class RecentMovementItem(
    val date: String,
    val label: String,
    val kind: String,
    val signedAmount: Long
)

data class CapSavoirUiState(
    val students: List<StudentRecord> = emptyList(),
    val attendance: List<AttendanceSessionRecord> = emptyList(),
    val ledger: OperationsLedger = OperationsLedger(),
    val settings: CenterSettingsRecord = CenterSettingsRecord(),
    val groupConfigs: List<GroupConfigRecord> = CapSavoirConstants.DEFAULT_GROUP_CONFIGS,
    val isLocked: Boolean = false,
    val pinError: String = "",
    val globalSearchOpen: Boolean = false,
    val studentFormExpanded: Boolean = false,
    val editingStudentId: String? = null,
    val studentMessage: String = "",
    val studentIsError: Boolean = false,
    val selectedStudentId: String? = null,
    val attendanceDate: String = CapSavoirConstants.todayAbidjanDate(),
    val attendanceGroup: String = "",
    val attendanceSessionStatus: String = "completed",
    val attendanceRoster: List<AttendanceDraftRow> = emptyList(),
    val attendanceLoaded: Boolean = false,
    val attendanceSaveEnabled: Boolean = false,
    val attendanceMessage: String = "",
    val attendanceIsError: Boolean = false,
    val attendanceDialog: AttendanceDialogData? = null,
    val activeFinanceTab: FinanceTab = FinanceTab.PAYMENTS,
    val expandedOperationsPanel: OperationsPanel? = null,
    val operationsMessage: String = "",
    val operationsIsError: Boolean = false,
    val pendingCancelPayment: PaymentRecord? = null,
    val prospectsMessage: String = "",
    val prospectsIsError: Boolean = false,
    val settingsMessage: String = "",
    val settingsIsError: Boolean = false,
    val pendingReconciliation: LegacyReconciliationDraft? = null,
    val restoreState: RestoreFlowState = RestoreFlowState.Idle,
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.Idle,
    val userEmail: String = "",
    val userDisplayName: String = ""
) {
    val activeStudents: List<StudentRecord>
        get() = students.filter { !it.archived }

    val completedSessionsCount: Int
        get() = attendance.count { it.sessionStatus == "completed" }

    val activePayments: List<PaymentRecord>
        get() = ledger.payments.filter { !it.cancelled }

    val receivedPaymentsTotal: Long
        get() = activePayments.sumOf { it.amount.toLong() }

    val refundsTotal: Long
        get() = ledger.refunds.sumOf { it.amount.toLong() }

    val expensesTotal: Long
        get() = ledger.expenses.sumOf { it.amount.toLong() }

    val inflowsTotal: Long
        get() = ledger.inflows.sumOf { it.amount.toLong() }

    val availableCreditsTotal: Long
        get() = ledger.credits.sumOf { BackupValidator.creditBalance(ledger, it).toLong() }

    val totalRemainingReceivables: Long
        get() = ledger.charges
            .filter { !it.cancelled }
            .sumOf { BackupValidator.chargeBalance(ledger, it).toLong() }

    val cashBalance: Long
        get() = receivedPaymentsTotal - refundsTotal + inflowsTotal - expensesTotal

    val canEditFinances: Boolean
        get() = settings.activeRole in setOf("admin", "finance")

    val canEditAdminSettings: Boolean
        get() = settings.activeRole == "admin"

    val upcomingReminders: List<ChargeRecord>
        get() {
            val today = CapSavoirConstants.todayAbidjanDate()
            val through = CapSavoirConstants.addCalendarDays(today, 3)
            return ledger.charges.filter { charge ->
                !charge.cancelled && charge.dueDate <= through && BackupValidator.chargeBalance(ledger, charge) > 0
            }
        }

    val pendingFollowUpProspectsCount: Int
        get() = ledger.prospects.count { it.status in setOf("À contacter", "Contacté") }

    val recentMovements: List<RecentMovementItem>
        get() = buildList {
            activePayments.forEach {
                add(RecentMovementItem(it.date, "Paiement reçu · ${it.studentName.ifBlank { "Élève" }}", "Paiement", it.amount.toLong()))
            }
            ledger.refunds.forEach {
                add(RecentMovementItem(it.date, "Remboursement · ${it.studentName.ifBlank { "Élève" }}", "Remboursement", -it.amount.toLong()))
            }
            ledger.expenses.forEach {
                add(RecentMovementItem(it.date, "Dépense · ${it.label}", "Dépense", -it.amount.toLong()))
            }
            ledger.inflows.forEach {
                add(RecentMovementItem(it.date, "Autre entrée · ${it.label}", "Entrée", it.amount.toLong()))
            }
        }.sortedByDescending { it.date }.take(5)

    val attendanceAvailableGroups: List<String>
        get() = (groupConfigs.filter { it.active }.map { it.code } +
            students.mapNotNull { it.group.takeIf(String::isNotBlank) } +
            attendance.mapNotNull { it.group.takeIf(String::isNotBlank) })
            .distinct()
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it })

    val pendingLegacyStudents: List<StudentRecord>
        get() = students.filter { student ->
            !student.archived &&
                !student.billingHistoryVerified &&
                ledger.billingBaselines.none { it.studentId == student.id }
        }
}

private data class LocalScreenState(
    val unlockedThisSession: Boolean = false,
    val pinError: String = "",
    val globalSearchOpen: Boolean = false,
    val studentFormExpanded: Boolean = false,
    val editingStudentId: String? = null,
    val studentMessage: String = "",
    val studentIsError: Boolean = false,
    val selectedStudentId: String? = null,
    val attendanceDate: String = CapSavoirConstants.todayAbidjanDate(),
    val attendanceGroup: String = "",
    val attendanceSessionStatus: String = "completed",
    val attendanceRoster: List<AttendanceDraftRow> = emptyList(),
    val attendanceLoaded: Boolean = false,
    val attendanceSaveEnabled: Boolean = false,
    val attendanceMessage: String = "",
    val attendanceIsError: Boolean = false,
    val attendanceDialog: AttendanceDialogData? = null,
    val activeFinanceTab: FinanceTab = FinanceTab.PAYMENTS,
    val expandedOperationsPanel: OperationsPanel? = null,
    val operationsMessage: String = "",
    val operationsIsError: Boolean = false,
    val pendingCancelPayment: PaymentRecord? = null,
    val prospectsMessage: String = "",
    val prospectsIsError: Boolean = false,
    val settingsMessage: String = "",
    val settingsIsError: Boolean = false,
    val pendingReconciliation: LegacyReconciliationDraft? = null,
    val restoreState: RestoreFlowState = RestoreFlowState.Idle
)

class CapSavoirViewModel(
    private val repository: CapSavoirRepository,
    private val cloudSync: CloudSyncManager? = null,
    private val userEmail: String = "",
    private val userDisplayName: String = ""
) : ViewModel() {

    private val localState = MutableStateFlow(LocalScreenState())
    private val _effects = MutableSharedFlow<UiEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<UiEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
            cloudSync?.startSync()
        }
    }

    val uiState: StateFlow<CapSavoirUiState> = combine(
        repository.studentsFlow,
        repository.attendanceFlow,
        repository.ledgerFlow,
        repository.settingsFlow,
        repository.groupConfigsFlow,
        localState,
        cloudSync?.syncStatus ?: MutableStateFlow(CloudSyncStatus.Idle)
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val students = values[0] as List<StudentRecord>
        @Suppress("UNCHECKED_CAST")
        val attendance = values[1] as List<AttendanceSessionRecord>
        val ledger = values[2] as OperationsLedger
        val settings = values[3] as CenterSettingsRecord
        @Suppress("UNCHECKED_CAST")
        val groupConfigs = values[4] as List<GroupConfigRecord>
        val local = values[5] as LocalScreenState
        val syncStatus = values[6] as CloudSyncStatus

        val locked = settings.pinEnabled && settings.pinHash.isNotBlank() && !local.unlockedThisSession

        CapSavoirUiState(
            students = students,
            attendance = attendance,
            ledger = ledger,
            settings = settings,
            groupConfigs = groupConfigs,
            isLocked = locked,
            pinError = local.pinError,
            globalSearchOpen = local.globalSearchOpen,
            studentFormExpanded = local.studentFormExpanded,
            editingStudentId = local.editingStudentId,
            studentMessage = local.studentMessage,
            studentIsError = local.studentIsError,
            selectedStudentId = local.selectedStudentId,
            attendanceDate = local.attendanceDate,
            attendanceGroup = local.attendanceGroup,
            attendanceSessionStatus = local.attendanceSessionStatus,
            attendanceRoster = local.attendanceRoster,
            attendanceLoaded = local.attendanceLoaded,
            attendanceSaveEnabled = local.attendanceSaveEnabled,
            attendanceMessage = local.attendanceMessage,
            attendanceIsError = local.attendanceIsError,
            attendanceDialog = local.attendanceDialog,
            activeFinanceTab = local.activeFinanceTab,
            expandedOperationsPanel = local.expandedOperationsPanel,
            operationsMessage = local.operationsMessage,
            operationsIsError = local.operationsIsError,
            pendingCancelPayment = local.pendingCancelPayment,
            prospectsMessage = local.prospectsMessage,
            prospectsIsError = local.prospectsIsError,
            settingsMessage = local.settingsMessage,
            settingsIsError = local.settingsIsError,
            pendingReconciliation = local.pendingReconciliation,
            restoreState = local.restoreState,
            cloudSyncStatus = syncStatus,
            userEmail = userEmail,
            userDisplayName = userDisplayName
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CapSavoirUiState(userEmail = userEmail, userDisplayName = userDisplayName)
    )

    fun triggerCloudSync() {
        val sync = cloudSync ?: return
        viewModelScope.launch {
            sync.syncAllLocalToCloud()
                .onSuccess {
                    localState.update {
                        it.copy(
                            settingsMessage = "Synchronisation cloud réussie.",
                            settingsIsError = false
                        )
                    }
                }
                .onFailure { err ->
                    localState.update {
                        it.copy(
                            settingsMessage = "Synchronisation impossible : ${err.localizedMessage ?: "erreur réseau"}",
                            settingsIsError = true
                        )
                    }
                }
        }
    }

    suspend fun stopCloudSync() {
        cloudSync?.stopSync()
    }

    override fun onCleared() {
        super.onCleared()
        cloudSync?.let { sync ->
            CoroutineScope(NonCancellable).launch {
                sync.stopSync()
            }
        }
    }

    // --- Security Lock & Global Search ---
    fun unlockWithPin(pin: String) {
        val settings = uiState.value.settings
        if (CapSavoirConstants.hashPin(pin.trim()) == settings.pinHash) {
            localState.update { it.copy(unlockedThisSession = true, pinError = "") }
        } else {
            localState.update { it.copy(pinError = "Code PIN incorrect.") }
        }
    }

    fun lockSession() {
        localState.update { it.copy(unlockedThisSession = false, pinError = "") }
    }

    fun setGlobalSearchOpen(open: Boolean) {
        localState.update { it.copy(globalSearchOpen = open) }
    }

    // --- Navigation Quick Actions ---
    fun openNewStudentForm() {
        localState.update {
            it.copy(
                editingStudentId = null,
                studentFormExpanded = true,
                studentMessage = "",
                studentIsError = false
            )
        }
        _effects.tryEmit(UiEffect.NavigateTo(AppRoute.STUDENTS))
    }

    fun openOperationsPanel(panel: OperationsPanel) {
        val tab = when (panel) {
            OperationsPanel.PAYMENT, OperationsPanel.CREDIT -> FinanceTab.PAYMENTS
            OperationsPanel.RECONCILIATION -> FinanceTab.CHARGES
            OperationsPanel.REFUND -> FinanceTab.REFUNDS
            OperationsPanel.EXPENSE, OperationsPanel.INFLOW -> FinanceTab.TREASURY
        }
        localState.update { it.copy(activeFinanceTab = tab, expandedOperationsPanel = panel) }
        _effects.tryEmit(UiEffect.NavigateTo(AppRoute.OPERATIONS))
    }

    fun selectFinanceTab(tab: FinanceTab) {
        localState.update { it.copy(activeFinanceTab = tab) }
    }

    fun toggleOperationsPanel(panel: OperationsPanel) {
        localState.update {
            it.copy(expandedOperationsPanel = if (it.expandedOperationsPanel == panel) null else panel)
        }
    }

    fun navigateTo(route: AppRoute) {
        _effects.tryEmit(UiEffect.NavigateTo(route))
    }

    fun navigateToAttendanceForGroup(groupCode: String) {
        localState.update { it.copy(attendanceGroup = groupCode) }
        _effects.tryEmit(UiEffect.NavigateTo(AppRoute.ATTENDANCE))
    }

    // --- Students ---
    fun setStudentFormExpanded(expanded: Boolean) {
        localState.update { it.copy(studentFormExpanded = expanded) }
    }

    fun startEditStudent(student: StudentRecord) {
        if (student.archived) return
        localState.update {
            it.copy(
                editingStudentId = student.id,
                studentFormExpanded = true,
                studentMessage = "Modification de la fiche de ${student.name}.",
                studentIsError = false
            )
        }
    }

    fun cancelEditStudent() {
        localState.update {
            it.copy(editingStudentId = null, studentFormExpanded = false)
        }
    }

    fun saveStudent(
        name: String,
        level: String,
        parent: String,
        phone: String,
        group: String,
        startDate: String,
        registrationExempted: Boolean,
        groupChangeReason: String = "",
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                val editingId = localState.value.editingStudentId
                if (editingId != null) {
                    val updated = repository.updateStudent(editingId, name, level, parent, phone, group, groupChangeReason)
                    if (!updated) throw IllegalArgumentException("Fiche introuvable.")
                    "Fiche modifiée avec succès."
                } else {
                    repository.addStudent(name, level, parent, phone, group, startDate, registrationExempted)
                    "Élève enregistré avec succès."
                }
            }.onSuccess { msg ->
                localState.update {
                    it.copy(
                        editingStudentId = null,
                        studentFormExpanded = false,
                        studentMessage = msg,
                        studentIsError = false
                    )
                }
                onSaved()
            }.onFailure { err ->
                localState.update {
                    it.copy(studentMessage = "Lecture ou écriture impossible : ${err.message}", studentIsError = true)
                }
            }
        }
    }

    fun setStudentArchived(student: StudentRecord, archived: Boolean) {
        viewModelScope.launch {
            runCatching { repository.setStudentArchived(student.id, archived) }
                .onSuccess {
                    localState.update {
                        it.copy(
                            editingStudentId = if (archived && it.editingStudentId == student.id) null else it.editingStudentId,
                            studentFormExpanded = if (archived && it.editingStudentId == student.id) false else it.studentFormExpanded,
                            studentMessage = if (archived) "Élève archivé. Sa fiche est conservée." else "Élève restauré avec succès.",
                            studentIsError = false
                        )
                    }
                }
                .onFailure { err ->
                    localState.update { it.copy(studentMessage = err.message ?: "Erreur d'archivage.", studentIsError = true) }
                }
        }
    }

    fun openStudentDetails(studentId: String) {
        localState.update { it.copy(selectedStudentId = studentId, globalSearchOpen = false) }
    }

    fun closeStudentDetails() {
        localState.update { it.copy(selectedStudentId = null) }
    }

    // --- Backup / Export / Restore ---
    fun requestBackupExport() {
        viewModelScope.launch {
            runCatching { repository.exportBackupJson() }
                .onSuccess { json ->
                    _effects.emit(
                        UiEffect.SaveDocument(
                            filename = "cap-savoir-sauvegarde-${CapSavoirConstants.todayAbidjanDate()}.json",
                            mimeType = "application/json",
                            content = json
                        )
                    )
                }
                .onFailure { err ->
                    localState.update { it.copy(studentMessage = err.message ?: "Export impossible.", studentIsError = true) }
                }
        }
    }

    fun requestCsvExport() {
        viewModelScope.launch {
            runCatching { repository.exportStudentsCsv() }
                .onSuccess { csv ->
                    _effects.emit(
                        UiEffect.SaveDocument(
                            filename = "cap-savoir-eleves-${CapSavoirConstants.todayAbidjanDate()}.csv",
                            mimeType = "text/csv",
                            content = csv
                        )
                    )
                }
                .onFailure { err ->
                    localState.update { it.copy(studentMessage = err.message ?: "Export CSV impossible.", studentIsError = true) }
                }
        }
    }

    fun requestFinancialCsvExport() {
        viewModelScope.launch {
            runCatching { repository.exportFinancialCsv() }
                .onSuccess { csv ->
                    _effects.emit(
                        UiEffect.SaveDocument(
                            filename = "cap-savoir-finances-${CapSavoirConstants.todayAbidjanDate()}.csv",
                            mimeType = "text/csv",
                            content = csv
                        )
                    )
                }
        }
    }

    fun requestUnpaidCsvExport() {
        viewModelScope.launch {
            runCatching { repository.exportUnpaidCsv() }
                .onSuccess { csv ->
                    _effects.emit(
                        UiEffect.SaveDocument(
                            filename = "cap-savoir-impayes-${CapSavoirConstants.todayAbidjanDate()}.csv",
                            mimeType = "text/csv",
                            content = csv
                        )
                    )
                }
        }
    }

    fun startRestoreFromJson(rawJson: String) {
        viewModelScope.launch {
            runCatching {
                val imported = BackupValidator.parseAndValidate(rawJson)
                val current = repository.captureBackupPayload()
                val preRestoreJson = BackupValidator.json.encodeToString(current)
                BackupValidator.parseAndValidate(preRestoreJson)
                val filename = "cap-savoir-avant-restauration-${CapSavoirConstants.todayAbidjanDate()}.json"
                Triple(imported, preRestoreJson, filename)
            }.onSuccess { (imported, preRestoreJson, filename) ->
                localState.update {
                    it.copy(
                        restoreState = RestoreFlowState.WaitingPreRestoreSave(imported, preRestoreJson, filename),
                        studentMessage = "",
                        studentIsError = false
                    )
                }
                _effects.emit(
                    UiEffect.SaveDocument(
                        filename = filename,
                        mimeType = "application/json",
                        content = preRestoreJson,
                        isPreRestoreBackup = true
                    )
                )
            }.onFailure { err ->
                localState.update {
                    it.copy(
                        studentMessage = "Restauration impossible : ${err.message}",
                        studentIsError = true,
                        settingsMessage = "Restauration impossible : ${err.message}",
                        settingsIsError = true,
                        restoreState = RestoreFlowState.Idle
                    )
                }
            }
        }
    }

    fun onPreRestoreSaveFinished(saved: Boolean) {
        val current = localState.value.restoreState
        if (current is RestoreFlowState.WaitingPreRestoreSave) {
            if (saved) {
                localState.update { it.copy(restoreState = RestoreFlowState.ConfirmPreRestoreRetained(current.imported)) }
            } else {
                localState.update {
                    it.copy(
                        restoreState = RestoreFlowState.Idle,
                        studentMessage = "Restauration annulée : la sauvegarde préalable n'a pas été enregistrée.",
                        studentIsError = true
                    )
                }
            }
        }
    }

    fun confirmPreRestoreRetained() {
        val current = localState.value.restoreState
        if (current is RestoreFlowState.ConfirmPreRestoreRetained) {
            localState.update { it.copy(restoreState = RestoreFlowState.ConfirmOverwrite(current.imported)) }
        }
    }

    fun confirmFinalRestore() {
        val current = localState.value.restoreState
        if (current !is RestoreFlowState.ConfirmOverwrite) return
        viewModelScope.launch {
            runCatching { repository.restoreFullBackup(current.imported) }
                .onSuccess {
                    localState.update {
                        it.copy(
                            restoreState = RestoreFlowState.Idle,
                            editingStudentId = null,
                            studentFormExpanded = false,
                            attendanceLoaded = false,
                            attendanceRoster = emptyList(),
                            studentMessage = "Restauration complète vérifiée : élèves, présences, opérations et paramètres.",
                            studentIsError = false,
                            settingsMessage = "Restauration complète vérifiée.",
                            settingsIsError = false
                        )
                    }
                }
                .onFailure { err ->
                    localState.update {
                        it.copy(
                            restoreState = RestoreFlowState.Idle,
                            studentMessage = "Restauration impossible : ${err.message}",
                            studentIsError = true,
                            settingsMessage = "Restauration impossible : ${err.message}",
                            settingsIsError = true
                        )
                    }
                }
        }
    }

    fun cancelRestore() {
        localState.update { it.copy(restoreState = RestoreFlowState.Idle) }
    }

    // --- Attendance ---
    fun setAttendanceDate(date: String) {
        localState.update { it.copy(attendanceDate = date) }
    }

    fun setAttendanceGroup(group: String) {
        localState.update { it.copy(attendanceGroup = group) }
    }

    fun setAttendanceSessionStatus(status: String) {
        localState.update { it.copy(attendanceSessionStatus = status) }
    }

    fun loadAttendanceStudents() {
        val snapshot = uiState.value
        val date = snapshot.attendanceDate
        val group = snapshot.attendanceGroup

        if (date.isBlank() || group.isBlank()) {
            localState.update {
                it.copy(attendanceMessage = "Choisis une date et un groupe.", attendanceIsError = true, attendanceSaveEnabled = false)
            }
            return
        }
        if (!CapSavoirConstants.isScheduledGroupDay(group, date, snapshot.groupConfigs)) {
            localState.update {
                it.copy(
                    attendanceMessage = "Cette date ne correspond pas aux jours prévus pour le groupe sélectionné.",
                    attendanceIsError = true,
                    attendanceSaveEnabled = false
                )
            }
            return
        }

        val existing = snapshot.attendance.firstOrNull { it.date == date && it.group == group }
        val targetStatus = existing?.sessionStatus ?: "completed"
        val activeInGroup = snapshot.students.filter { !it.archived && it.group == group }
        val existingEntries = existing?.entries ?: emptyList()

        val byId = LinkedHashMap<String, AttendanceDraftRow>()
        activeInGroup.forEach { student ->
            val prev = existingEntries.firstOrNull { it.studentId == student.id }
            byId[student.id] = AttendanceDraftRow(
                studentId = student.id,
                name = student.name,
                isFormerOrOtherGroup = false,
                status = prev?.status ?: "",
                reason = prev?.reason ?: ""
            )
        }
        existingEntries.forEach { entry ->
            if (!byId.containsKey(entry.studentId)) {
                val currentStudent = snapshot.students.firstOrNull { it.id == entry.studentId }
                val isFormer = currentStudent == null || currentStudent.archived || currentStudent.group != group
                byId[entry.studentId] = AttendanceDraftRow(
                    studentId = entry.studentId,
                    name = entry.studentName.ifBlank { currentStudent?.name ?: "Élève inconnu" },
                    isFormerOrOtherGroup = isFormer,
                    status = entry.status,
                    reason = entry.reason
                )
            }
        }

        val sortedRoster = byId.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        if (sortedRoster.isEmpty() && targetStatus == "completed") {
            localState.update {
                it.copy(
                    attendanceRoster = emptyList(),
                    attendanceLoaded = true,
                    attendanceSessionStatus = targetStatus,
                    attendanceSaveEnabled = false,
                    attendanceMessage = "Aucun élève dans ce groupe.",
                    attendanceIsError = true
                )
            }
            return
        }

        val msg = if (existing != null) {
            "Séance existante chargée. Les anciens élèves sont conservés."
        } else {
            "${sortedRoster.size} élève(s) chargé(s)."
        }

        localState.update {
            it.copy(
                attendanceRoster = sortedRoster,
                attendanceLoaded = true,
                attendanceSessionStatus = targetStatus,
                attendanceSaveEnabled = true,
                attendanceMessage = msg,
                attendanceIsError = false
            )
        }
    }

    fun markAllRosterPresent() {
        localState.update { current ->
            current.copy(
                attendanceRoster = current.attendanceRoster.map { it.copy(status = "present", reason = "") }
            )
        }
    }

    fun updateAttendanceRowStatus(studentId: String, status: String) {
        localState.update { current ->
            current.copy(
                attendanceRoster = current.attendanceRoster.map {
                    if (it.studentId == studentId) it.copy(status = status) else it
                }
            )
        }
    }

    fun updateAttendanceRowReason(studentId: String, reason: String) {
        localState.update { current ->
            current.copy(
                attendanceRoster = current.attendanceRoster.map {
                    if (it.studentId == studentId) it.copy(reason = reason) else it
                }
            )
        }
    }

    fun saveAttendance() {
        val state = localState.value
        val draftEntries = state.attendanceRoster.map {
            AttendanceEntry(it.studentId, it.name, it.status, it.reason)
        }
        viewModelScope.launch {
            runCatching {
                repository.saveAttendanceSession(
                    date = state.attendanceDate,
                    group = state.attendanceGroup,
                    sessionStatus = state.attendanceSessionStatus,
                    draftEntries = draftEntries
                )
            }.onSuccess { msg ->
                localState.update { it.copy(attendanceMessage = msg, attendanceIsError = false) }
            }.onFailure { err ->
                localState.update { it.copy(attendanceMessage = err.message ?: "Erreur d'enregistrement.", attendanceIsError = true) }
            }
        }
    }

    fun showSessionDetailsDialog(record: AttendanceSessionRecord) {
        val lines = record.entries.map { entry ->
            val label = CapSavoirConstants.attendanceStatusLabel(entry.status)
            val reasonPart = if (entry.reason.isNotBlank()) " — Motif : ${CapSavoirConstants.attendanceReasonLabel(entry.reason)}" else ""
            "${entry.studentName} : $label$reasonPart"
        }
        localState.update {
            it.copy(attendanceDialog = AttendanceDialogData("${record.group} · ${CapSavoirConstants.formatDate(record.date)}", lines))
        }
    }

    fun showSessionRevisionsDialog(record: AttendanceSessionRecord) {
        val lines = record.revisions.mapIndexed { index, rev ->
            "${index + 1}. ${CapSavoirConstants.formatDateTime(rev.changedAt)} — état précédent : ${CapSavoirConstants.sessionStatusLabel(rev.sessionStatus)}"
        }
        localState.update {
            it.copy(attendanceDialog = AttendanceDialogData("Corrections · ${record.group} · ${CapSavoirConstants.formatDate(record.date)}", lines))
        }
    }

    fun dismissAttendanceDialog() {
        localState.update { it.copy(attendanceDialog = null) }
    }

    // --- Operations / Finances ---
    fun prepareCharges() {
        viewModelScope.launch {
            runCatching { repository.prepareCharges() }
                .onSuccess { msg -> localState.update { it.copy(operationsMessage = msg, operationsIsError = false) } }
                .onFailure { err ->
                    localState.update { it.copy(operationsMessage = "Échéances non préparées : ${err.message}", operationsIsError = true) }
                }
        }
    }

    fun recordPayment(
        studentId: String,
        chargeId: String,
        amountText: String,
        date: String,
        method: String,
        reference: String,
        paperReceipt: String,
        receiptVerified: Boolean,
        onSuccessClear: () -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                repository.recordPayment(studentId, chargeId, amountText, date, method, reference, paperReceipt, receiptVerified)
            }.onSuccess {
                localState.update { it.copy(operationsMessage = "Encaissement enregistré et numéroté.", operationsIsError = false) }
                onSuccessClear()
            }.onFailure { err ->
                localState.update {
                    it.copy(operationsMessage = "${err.message} Aucune réussite n'est annoncée.", operationsIsError = true)
                }
            }
        }
    }

    fun requestCancelPayment(payment: PaymentRecord) {
        localState.update { it.copy(pendingCancelPayment = payment) }
    }

    fun dismissCancelPayment() {
        localState.update { it.copy(pendingCancelPayment = null) }
    }

    fun confirmCancelPayment(reason: String) {
        val payment = localState.value.pendingCancelPayment ?: return
        viewModelScope.launch {
            runCatching { repository.cancelPaymentCompensatory(payment.id, reason) }
                .onSuccess {
                    localState.update {
                        it.copy(
                            pendingCancelPayment = null,
                            operationsMessage = "Paiement annulé de manière compensatoire et tracé dans l'audit.",
                            operationsIsError = false
                        )
                    }
                }
                .onFailure { err ->
                    localState.update {
                        it.copy(
                            pendingCancelPayment = null,
                            operationsMessage = err.message ?: "Annulation impossible.",
                            operationsIsError = true
                        )
                    }
                }
        }
    }

    fun recordRefund(
        paymentId: String,
        amountText: String,
        date: String,
        method: String,
        reference: String,
        reason: String,
        onSuccessClear: () -> Unit
    ) {
        viewModelScope.launch {
            runCatching { repository.recordRefund(paymentId, amountText, date, method, reference, reason) }
                .onSuccess {
                    localState.update { it.copy(operationsMessage = "Remboursement enregistré et vérifié.", operationsIsError = false) }
                    onSuccessClear()
                }
                .onFailure { err ->
                    localState.update { it.copy(operationsMessage = "${err.message} Aucune réussite n'est annoncée.", operationsIsError = true) }
                }
        }
    }

    fun applyCredit(creditId: String, chargeId: String, amountText: String, onSuccessClear: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.applyCredit(creditId, chargeId, amountText) }
                .onSuccess {
                    localState.update { it.copy(operationsMessage = "Crédit appliqué avec succès.", operationsIsError = false) }
                    onSuccessClear()
                }
                .onFailure { err ->
                    localState.update { it.copy(operationsMessage = "${err.message} Aucune réussite n'est annoncée.", operationsIsError = true) }
                }
        }
    }

    fun recordExpense(label: String, category: String, amountText: String, date: String, method: String, onSuccessClear: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.recordExpense(label, category, amountText, date, method) }
                .onSuccess {
                    localState.update { it.copy(operationsMessage = "Dépense enregistrée et vérifiée.", operationsIsError = false) }
                    onSuccessClear()
                }
                .onFailure { err ->
                    localState.update { it.copy(operationsMessage = "${err.message} Aucune réussite n'est annoncée.", operationsIsError = true) }
                }
        }
    }

    fun recordInflow(label: String, amountText: String, date: String, source: String, onSuccessClear: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.recordInflow(label, amountText, date, source) }
                .onSuccess {
                    localState.update { it.copy(operationsMessage = "Entrée enregistrée et vérifiée.", operationsIsError = false) }
                    onSuccessClear()
                }
                .onFailure { err ->
                    localState.update { it.copy(operationsMessage = "${err.message} Aucune réussite n'est annoncée.", operationsIsError = true) }
                }
        }
    }

    // --- Prospects ---
    fun addProspect(name: String, phone: String, level: String, group: String, status: String, initialNote: String, onSuccessClear: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.addProspect(name, phone, level, group, status, initialNote) }
                .onSuccess {
                    localState.update { it.copy(prospectsMessage = "Prospect enregistré.", prospectsIsError = false) }
                    onSuccessClear()
                }
                .onFailure { err ->
                    localState.update { it.copy(prospectsMessage = err.message ?: "Erreur d'enregistrement.", prospectsIsError = true) }
                }
        }
    }

    fun updateProspect(id: String, name: String, phone: String, level: String, group: String, status: String) {
        viewModelScope.launch {
            runCatching { repository.updateProspect(id, name, phone, level, group, status) }
                .onSuccess { localState.update { it.copy(prospectsMessage = "Prospect mis à jour.", prospectsIsError = false) } }
                .onFailure { err -> localState.update { it.copy(prospectsMessage = err.message ?: "Erreur.", prospectsIsError = true) } }
        }
    }

    fun addProspectNote(prospectId: String, note: String, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.addProspectNote(prospectId, note) }
                .onSuccess {
                    localState.update { it.copy(prospectsMessage = "Note de suivi enregistrée.", prospectsIsError = false) }
                    onDone()
                }
                .onFailure { err -> localState.update { it.copy(prospectsMessage = err.message ?: "Erreur.", prospectsIsError = true) } }
        }
    }

    fun convertProspectToStudent(prospectId: String, parent: String, startDate: String, registrationExempted: Boolean, onConverted: (StudentRecord) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.convertProspectToStudent(prospectId, parent, startDate, registrationExempted) }
                .onSuccess { student ->
                    localState.update {
                        it.copy(
                            prospectsMessage = "Prospect converti en élève : ${student.name}.",
                            prospectsIsError = false,
                            studentMessage = "Élève ${student.name} créé depuis les prospects.",
                            studentIsError = false
                        )
                    }
                    onConverted(student)
                }
                .onFailure { err -> localState.update { it.copy(prospectsMessage = err.message ?: "Conversion impossible.", prospectsIsError = true) } }
        }
    }

    // --- Legacy Reconciliation ---
    fun requestLegacyReconciliationConfirm(
        student: StudentRecord,
        registrationStatus: String,
        openingAmountText: String,
        evidence: String,
        confirmed: Boolean
    ) {
        try {
            if (!confirmed) throw IllegalArgumentException("Confirme le rapprochement avec les pièces du centre.")
            val amount = openingAmountText.trim().toIntOrNull()
            if (amount == null || amount < 0) {
                throw IllegalArgumentException("Le solde d'ouverture doit être un montant entier positif ou nul.")
            }
            val cleanEvidence = evidence.trim()
            if (cleanEvidence.isEmpty()) {
                throw IllegalArgumentException("Indique la référence du cahier ou de la pièce vérifiée pour ce rapprochement.")
            }
            if (registrationStatus !in listOf("paid", "due", "exempted")) {
                throw IllegalArgumentException("Indique l'état vérifié des frais d'inscription.")
            }
            val today = CapSavoirConstants.todayAbidjanDate()
            val firstBillPeriod = CapSavoirConstants.nextCycleOnOrAfter(student.startDate, today)
            localState.update {
                it.copy(
                    pendingReconciliation = LegacyReconciliationDraft(
                        studentId = student.id,
                        studentName = student.name,
                        firstBillPeriod = firstBillPeriod,
                        registrationStatus = registrationStatus,
                        openingBalance = amount,
                        evidence = cleanEvidence
                    )
                )
            }
        } catch (err: Exception) {
            localState.update {
                it.copy(operationsMessage = "Rapprochement non enregistré : ${err.message}", operationsIsError = true)
            }
        }
    }

    fun confirmLegacyReconciliation() {
        val draft = localState.value.pendingReconciliation ?: return
        localState.update { it.copy(pendingReconciliation = null) }
        viewModelScope.launch {
            runCatching {
                repository.reconcileLegacy(draft.studentId, draft.registrationStatus, draft.openingBalance, draft.evidence, true)
            }.onSuccess { msg ->
                localState.update { it.copy(operationsMessage = msg, operationsIsError = false) }
            }.onFailure { err ->
                localState.update { it.copy(operationsMessage = "Rapprochement non enregistré : ${err.message}", operationsIsError = true) }
            }
        }
    }

    fun dismissLegacyReconciliation() {
        localState.update { it.copy(pendingReconciliation = null) }
    }

    // --- Settings & Security ---
    fun updateCenterSettings(
        centerName: String,
        centerSubtitle: String,
        phone: String,
        receiptPrefix: String,
        registrationFeeText: String,
        primaryFeeText: String,
        collegeFeeText: String,
        graceDaysText: String,
        nextSeqText: String
    ) {
        viewModelScope.launch {
            runCatching {
                val reg = registrationFeeText.trim().toIntOrNull() ?: throw IllegalArgumentException("Frais d'inscription invalides.")
                val pri = primaryFeeText.trim().toIntOrNull() ?: throw IllegalArgumentException("Tarif primaire invalide.")
                val col = collegeFeeText.trim().toIntOrNull() ?: throw IllegalArgumentException("Tarif collège invalide.")
                val grace = graceDaysText.trim().toIntOrNull() ?: throw IllegalArgumentException("Délai de grâce invalide.")
                val seq = nextSeqText.trim().toIntOrNull() ?: throw IllegalArgumentException("Séquence de reçu invalide.")
                repository.updateCenterSettings(centerName, centerSubtitle, phone, receiptPrefix, reg, pri, col, grace, seq)
            }.onSuccess {
                localState.update { it.copy(settingsMessage = "Paramètres du centre enregistrés.", settingsIsError = false) }
            }.onFailure { err ->
                localState.update { it.copy(settingsMessage = err.message ?: "Erreur.", settingsIsError = true) }
            }
        }
    }

    fun saveGroupConfig(config: GroupConfigRecord, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.saveGroupConfig(config) }
                .onSuccess {
                    localState.update { it.copy(settingsMessage = "Configuration du groupe ${config.code} enregistrée.", settingsIsError = false) }
                    onSaved()
                }
                .onFailure { err ->
                    localState.update { it.copy(settingsMessage = err.message ?: "Erreur.", settingsIsError = true) }
                }
        }
    }

    fun updateSecurityPin(enable: Boolean, newPin: String, currentPin: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.updateSecurityPin(enable, newPin, currentPin) }
                .onSuccess {
                    localState.update {
                        it.copy(
                            unlockedThisSession = true,
                            settingsMessage = if (enable) "Code PIN local activé." else "Code PIN local désactivé.",
                            settingsIsError = false
                        )
                    }
                    onDone()
                }
                .onFailure { err ->
                    localState.update { it.copy(settingsMessage = err.message ?: "Erreur sécurité.", settingsIsError = true) }
                }
        }
    }

    fun switchActiveOperator(role: String, actorName: String, pinAttempt: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.switchActiveOperator(role, actorName, pinAttempt) }
                .onSuccess {
                    localState.update {
                        it.copy(
                            settingsMessage = "Opérateur actif : $actorName (${CapSavoirConstants.roleLabel(role)}).",
                            settingsIsError = false
                        )
                    }
                    onDone()
                }
                .onFailure { err ->
                    localState.update { it.copy(settingsMessage = err.message ?: "Changement refusé.", settingsIsError = true) }
                }
        }
    }

    fun downloadPaymentReceipt(payment: PaymentRecord) {
        val json = BackupValidator.buildDigitalReceiptJson(payment)
        _effects.tryEmit(
            UiEffect.SaveDocument(
                filename = "recu-DIG-${payment.id}-${payment.date}.json",
                mimeType = "application/json",
                content = json
            )
        )
    }

    fun printPaymentReceipt(payment: PaymentRecord) {
        val html = BackupValidator.buildReceiptHtml(payment, uiState.value.settings)
        _effects.tryEmit(
            UiEffect.PrintHtml(
                jobName = "Recu-${payment.digitalReceiptNumber.ifBlank { payment.id.take(8) }}",
                html = html
            )
        )
    }

    class Factory(
        private val repository: CapSavoirRepository,
        private val cloudSync: CloudSyncManager? = null,
        private val userEmail: String = "",
        private val userDisplayName: String = ""
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CapSavoirViewModel(repository, cloudSync, userEmail, userDisplayName) as T
        }
    }
}
