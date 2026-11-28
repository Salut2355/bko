package com.example.data.remote

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.toEntity
import com.example.data.local.toRecord
import com.example.data.model.AttendanceSessionRecord
import com.example.data.model.AuditEventRecord
import com.example.data.model.BillingBaselineRecord
import com.example.data.model.CenterSettingsRecord
import com.example.data.model.ChargeRecord
import com.example.data.model.CreditApplicationRecord
import com.example.data.model.CreditRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.FullBackupPayload
import com.example.data.model.GroupAssignmentRecord
import com.example.data.model.GroupConfigRecord
import com.example.data.model.InflowRecord
import com.example.data.model.PaymentRecord
import com.example.data.model.ProspectNoteRecord
import com.example.data.model.ProspectRecord
import com.example.data.model.RefundRecord
import com.example.data.model.StudentRecord
import com.example.data.remote.CloudSyncMapper.toAttendanceSessionRecord
import com.example.data.remote.CloudSyncMapper.toAuditEventRecord
import com.example.data.remote.CloudSyncMapper.toBillingBaselineRecord
import com.example.data.remote.CloudSyncMapper.toCancelUpdateMap
import com.example.data.remote.CloudSyncMapper.toCenterSettingsRecord
import com.example.data.remote.CloudSyncMapper.toChargeRecord
import com.example.data.remote.CloudSyncMapper.toCreateMap
import com.example.data.remote.CloudSyncMapper.toCreditApplicationRecord
import com.example.data.remote.CloudSyncMapper.toCreditRecord
import com.example.data.remote.CloudSyncMapper.toExpenseRecord
import com.example.data.remote.CloudSyncMapper.toGroupAssignmentRecord
import com.example.data.remote.CloudSyncMapper.toGroupConfigRecord
import com.example.data.remote.CloudSyncMapper.toInflowRecord
import com.example.data.remote.CloudSyncMapper.toPaymentRecord
import com.example.data.remote.CloudSyncMapper.toProspectNoteRecord
import com.example.data.remote.CloudSyncMapper.toProspectRecord
import com.example.data.remote.CloudSyncMapper.toRefundRecord
import com.example.data.remote.CloudSyncMapper.toStudentRecord
import com.example.data.remote.CloudSyncMapper.toUpdateMap
import com.example.domain.CapSavoirConstants
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface CloudSyncStatus {
    data object Idle : CloudSyncStatus
    data object Syncing : CloudSyncStatus
    data class Synced(val lastSyncedAtIso: String, val syncedCollections: Int) : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

class CloudSyncManager(
    private val db: FirebaseFirestore,
    private val database: AppDatabase,
    private val userId: String,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val listenerJobs = mutableListOf<Job>()
    private val _syncStatus = MutableStateFlow<CloudSyncStatus>(CloudSyncStatus.Idle)
    val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

    @Volatile
    private var initialUploadDone = false

    private val studentDao = database.studentDao()
    private val attendanceDao = database.attendanceDao()
    private val operationsDao = database.operationsDao()
    private val settingsDao = database.settingsDao()

    private fun requireUserId(): String {
        val currentUid = auth.currentUser?.uid
        check(!currentUid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        check(currentUid == userId) { "Signed-in user changed; refusing cross-user access." }
        return currentUid
    }

    private fun userRoot(): DocumentReference =
        db.collection("users").document(userId)

    private fun collectionRef(subcollection: String) =
        userRoot().collection(subcollection)

    fun startSync() {
        if (userId.isBlank() || auth.currentUser?.uid != userId) return
        if (listenerJobs.isNotEmpty()) return

        _syncStatus.value = CloudSyncStatus.Syncing

        scope.launch {
            ensureUserDocument().onSuccess {
                if (!initialUploadDone) {
                    initialUploadDone = true
                    pushUnsyncedLocalRecords()
                }
            }
        }

        attachCollectionListener("students") { docs ->
            val items = docs.mapNotNull { it.toStudentRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { studentDao.insertAll(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("attendance") { docs ->
            val items = docs.mapNotNull { it.toAttendanceSessionRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { attendanceDao.insertAll(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("charges") { docs ->
            val items = docs.mapNotNull { it.toChargeRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertCharges(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("payments") { docs ->
            val items = docs.mapNotNull { it.toPaymentRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertPayments(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("refunds") { docs ->
            val items = docs.mapNotNull { it.toRefundRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertRefunds(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("credits") { docs ->
            val items = docs.mapNotNull { it.toCreditRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertCredits(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("creditApplications") { docs ->
            val items = docs.mapNotNull { it.toCreditApplicationRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertCreditApplications(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("expenses") { docs ->
            val items = docs.mapNotNull { it.toExpenseRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertExpenses(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("inflows") { docs ->
            val items = docs.mapNotNull { it.toInflowRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertInflows(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("prospects") { docs ->
            val items = docs.mapNotNull { it.toProspectRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertProspects(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("prospectNotes") { docs ->
            val items = docs.mapNotNull { it.toProspectNoteRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertProspectNotes(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("billingBaselines") { docs ->
            val items = docs.mapNotNull { it.toBillingBaselineRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertBillingBaselines(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("groupAssignments") { docs ->
            val items = docs.mapNotNull { it.toGroupAssignmentRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertGroupAssignments(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("groupConfigs") { docs ->
            val items = docs.mapNotNull { it.toGroupConfigRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { settingsDao.upsertGroupConfigs(items.map { it.toEntity() }) }
            }
        }
        attachCollectionListener("centerSettings") { docs ->
            val existingLocal = settingsDao.getSettingsOnce()?.toRecord()
            val remote = docs.firstOrNull()?.toCenterSettingsRecord(
                localPinHash = existingLocal?.pinHash ?: "",
                localPinEnabled = existingLocal?.pinEnabled ?: false
            )
            if (remote != null) {
                database.withTransaction { settingsDao.upsertSettings(remote.toEntity()) }
            }
        }
        attachCollectionListener("auditEvents") { docs ->
            val items = docs.mapNotNull { it.toAuditEventRecord() }
            if (items.isNotEmpty()) {
                database.withTransaction { operationsDao.upsertAuditEvents(items.map { it.toEntity() }) }
            }
        }
    }

    private fun attachCollectionListener(
        subcollection: String,
        onDocs: suspend (List<DocumentSnapshot>) -> Unit
    ) {
        val path = "users/$userId/$subcollection"
        val job = scope.launch {
            collectionRef(subcollection)
                .snapshots()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, path)
                        _syncStatus.value = CloudSyncStatus.Error(
                            root.message ?: "Erreur de synchronisation ($subcollection)"
                        )
                    }
                }
                .collect { snapshot ->
                    runCatching { onDocs(snapshot.documents) }
                    if (_syncStatus.value !is CloudSyncStatus.Error) {
                        _syncStatus.value = CloudSyncStatus.Synced(
                            lastSyncedAtIso = CapSavoirConstants.nowIsoUtc(),
                            syncedCollections = 16
                        )
                    }
                }
        }
        listenerJobs.add(job)
    }

    suspend fun stopSync() {
        withContext(NonCancellable) {
            listenerJobs.forEach { it.cancel() }
            listenerJobs.clear()
            scope.cancel()
        }
    }

    private suspend fun ensureUserDocument(): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(CloudSyncMapper.userAccountUpdateMap(user?.displayName, user?.email)).await()
            } else {
                docRef.set(CloudSyncMapper.userAccountCreateMap(uid, user?.displayName, user?.email)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncAllLocalToCloud(): Result<Unit> {
        _syncStatus.value = CloudSyncStatus.Syncing
        return pushUnsyncedLocalRecords().onSuccess {
            _syncStatus.value = CloudSyncStatus.Synced(CapSavoirConstants.nowIsoUtc(), 16)
        }.onFailure { err ->
            _syncStatus.value = CloudSyncStatus.Error(err.message ?: "Échec de la synchronisation.")
        }
    }

    private suspend fun pushUnsyncedLocalRecords(): Result<Unit> {
        return try {
            requireUserId()
            studentDao.getAllOnce().forEach { pushStudent(it.toRecord()) }
            attendanceDao.getAllOnce().forEach { pushAttendanceSession(it.toRecord()) }
            operationsDao.getChargesOnce().forEach { pushCharge(it.toRecord()) }
            operationsDao.getPaymentsOnce().forEach { pushPayment(it.toRecord()) }
            operationsDao.getRefundsOnce().forEach { pushImmutable("refunds", it.id, it.toRecord().toCreateMap()) }
            operationsDao.getCreditsOnce().forEach { pushImmutable("credits", it.id, it.toRecord().toCreateMap()) }
            operationsDao.getCreditApplicationsOnce().forEach { pushImmutable("creditApplications", it.id, it.toRecord().toCreateMap()) }
            operationsDao.getExpensesOnce().forEach { pushImmutable("expenses", it.id, it.toRecord().toCreateMap()) }
            operationsDao.getInflowsOnce().forEach { pushImmutable("inflows", it.id, it.toRecord().toCreateMap()) }
            operationsDao.getProspectsOnce().forEach { pushProspect(it.toRecord()) }
            operationsDao.getProspectNotesOnce().forEach { pushImmutable("prospectNotes", it.id, it.toRecord().toCreateMap()) }
            operationsDao.getBillingBaselinesOnce().forEach { pushImmutable("billingBaselines", it.id, it.toRecord().toCreateMap()) }
            operationsDao.getGroupAssignmentsOnce().forEach { pushImmutable("groupAssignments", it.id, it.toRecord().toCreateMap()) }
            operationsDao.getAuditEventsOnce().forEach { pushImmutable("auditEvents", it.id, it.toRecord().toCreateMap()) }

            val remoteGroupsEmpty = collectionRef("groupConfigs").limit(1).get().await().isEmpty
            val hasLocalUserData = studentDao.getAllOnce().isNotEmpty() || operationsDao.getAuditEventsOnce().isNotEmpty()
            if (remoteGroupsEmpty && hasLocalUserData) {
                settingsDao.getGroupConfigsOnce().forEach { pushGroupConfig(it.toRecord()) }
            }
            val remoteSettingsEmpty = collectionRef("centerSettings").limit(1).get().await().isEmpty
            if (remoteSettingsEmpty && hasLocalUserData) {
                settingsDao.getSettingsOnce()?.let { pushCenterSettings(it.toRecord()) }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun pushStudent(record: StudentRecord): Result<Unit> =
        upsertMutable("students", record.id, { record.toCreateMap() }, { record.toUpdateMap() })

    fun enqueueStudent(record: StudentRecord) { scope.launch { pushStudent(record) } }

    suspend fun pushAttendanceSession(record: AttendanceSessionRecord): Result<Unit> =
        upsertMutable("attendance", record.id, { record.toCreateMap() }, { record.toUpdateMap() })

    fun enqueueAttendanceSession(record: AttendanceSessionRecord) { scope.launch { pushAttendanceSession(record) } }

    suspend fun pushCharge(record: ChargeRecord): Result<Unit> =
        upsertMutable("charges", record.id, { record.toCreateMap() }, { record.toUpdateMap() })

    fun enqueueCharges(records: List<ChargeRecord>) {
        if (records.isEmpty()) return
        scope.launch { records.forEach { pushCharge(it) } }
    }

    suspend fun pushPayment(record: PaymentRecord): Result<Unit> {
        val docId = CloudSyncMapper.toFirestoreDocId(record.id)
        val path = "users/$userId/payments/$docId"
        return try {
            requireUserId()
            val ref = collectionRef("payments").document(docId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(record.toCreateMap()).await()
            } else {
                val remoteCancelled = snap.getBoolean("cancelled") ?: false
                if (!remoteCancelled && record.cancelled) {
                    ref.update(record.toCancelUpdateMap()).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun enqueuePayment(record: PaymentRecord) { scope.launch { pushPayment(record) } }

    suspend fun pushRefund(record: RefundRecord): Result<Unit> =
        pushImmutable("refunds", record.id, record.toCreateMap())

    fun enqueueRefund(record: RefundRecord) { scope.launch { pushRefund(record) } }

    suspend fun pushCredit(record: CreditRecord): Result<Unit> =
        pushImmutable("credits", record.id, record.toCreateMap())

    fun enqueueCredit(record: CreditRecord) { scope.launch { pushCredit(record) } }

    suspend fun pushCreditApplication(record: CreditApplicationRecord): Result<Unit> =
        pushImmutable("creditApplications", record.id, record.toCreateMap())

    fun enqueueCreditApplication(record: CreditApplicationRecord) { scope.launch { pushCreditApplication(record) } }

    suspend fun pushExpense(record: ExpenseRecord): Result<Unit> =
        pushImmutable("expenses", record.id, record.toCreateMap())

    fun enqueueExpense(record: ExpenseRecord) { scope.launch { pushExpense(record) } }

    suspend fun pushInflow(record: InflowRecord): Result<Unit> =
        pushImmutable("inflows", record.id, record.toCreateMap())

    fun enqueueInflow(record: InflowRecord) { scope.launch { pushInflow(record) } }

    suspend fun pushProspect(record: ProspectRecord): Result<Unit> =
        upsertMutable("prospects", record.id, { record.toCreateMap() }, { record.toUpdateMap() })

    fun enqueueProspect(record: ProspectRecord) { scope.launch { pushProspect(record) } }

    suspend fun pushProspectNote(record: ProspectNoteRecord): Result<Unit> =
        pushImmutable("prospectNotes", record.id, record.toCreateMap())

    fun enqueueProspectNote(record: ProspectNoteRecord) { scope.launch { pushProspectNote(record) } }

    suspend fun pushBillingBaseline(record: BillingBaselineRecord): Result<Unit> =
        pushImmutable("billingBaselines", record.id, record.toCreateMap())

    fun enqueueBillingBaseline(record: BillingBaselineRecord) { scope.launch { pushBillingBaseline(record) } }

    suspend fun pushGroupAssignment(record: GroupAssignmentRecord): Result<Unit> =
        pushImmutable("groupAssignments", record.id, record.toCreateMap())

    fun enqueueGroupAssignment(record: GroupAssignmentRecord) { scope.launch { pushGroupAssignment(record) } }

    suspend fun pushGroupConfig(record: GroupConfigRecord): Result<Unit> =
        upsertMutable("groupConfigs", record.id, { record.toCreateMap() }, { record.toUpdateMap() })

    fun enqueueGroupConfig(record: GroupConfigRecord) { scope.launch { pushGroupConfig(record) } }

    suspend fun pushCenterSettings(record: CenterSettingsRecord): Result<Unit> =
        upsertMutable("centerSettings", record.id, { record.toCreateMap() }, { record.toUpdateMap() })

    fun enqueueCenterSettings(record: CenterSettingsRecord) { scope.launch { pushCenterSettings(record) } }

    suspend fun pushAuditEvent(record: AuditEventRecord): Result<Unit> =
        pushImmutable("auditEvents", record.id, record.toCreateMap())

    fun enqueueAuditEvent(record: AuditEventRecord) { scope.launch { pushAuditEvent(record) } }

    fun enqueueReplaceCloudFromBackup(payload: FullBackupPayload) {
        scope.launch { replaceCloudFromBackup(payload) }
    }

    suspend fun replaceCloudFromBackup(payload: FullBackupPayload): Result<Unit> {
        return try {
            requireUserId()
            val collections = listOf(
                "students", "attendance", "charges", "payments", "refunds", "credits",
                "creditApplications", "expenses", "inflows", "prospects", "prospectNotes",
                "billingBaselines", "groupAssignments", "auditEvents"
            )
            collections.forEach { col ->
                val snap = collectionRef(col).get().await()
                snap.documents.forEach { it.reference.delete().await() }
            }
            payload.students.forEach { pushStudent(it) }
            payload.attendance.forEach { pushAttendanceSession(it) }
            payload.operations.charges.forEach { pushCharge(it) }
            payload.operations.payments.forEach { pushPayment(it) }
            payload.operations.refunds.forEach { pushRefund(it) }
            payload.operations.credits.forEach { pushCredit(it) }
            payload.operations.creditApplications.forEach { pushCreditApplication(it) }
            payload.operations.expenses.forEach { pushExpense(it) }
            payload.operations.inflows.forEach { pushInflow(it) }
            payload.operations.prospects.forEach { pushProspect(it) }
            payload.operations.prospectNotes.forEach { pushProspectNote(it) }
            payload.operations.billingBaselines.forEach { pushBillingBaseline(it) }
            payload.operations.groupAssignments.forEach { pushGroupAssignment(it) }
            payload.operations.auditEvents.forEach { pushAuditEvent(it) }
            payload.groupConfigs.forEach { pushGroupConfig(it) }
            payload.settings?.let { pushCenterSettings(it) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId")
            Result.failure(e)
        }
    }

    private suspend fun upsertMutable(
        subcollection: String,
        recordId: String,
        createMap: () -> Map<String, Any>,
        updateMap: () -> Map<String, Any>
    ): Result<Unit> {
        val docId = CloudSyncMapper.toFirestoreDocId(recordId)
        val path = "users/$userId/$subcollection/$docId"
        return try {
            requireUserId()
            val ref = collectionRef(subcollection).document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(updateMap()).await()
            } else {
                ref.set(createMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun pushImmutable(
        subcollection: String,
        recordId: String,
        createMap: Map<String, Any>
    ): Result<Unit> {
        val docId = CloudSyncMapper.toFirestoreDocId(recordId)
        val path = "users/$userId/$subcollection/$docId"
        return try {
            requireUserId()
            val ref = collectionRef(subcollection).document(docId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
