package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.random.Random

private const val SYNC_TAG = "FirestoreSync"

data class CloudSyncStatus(
    val isChecking: Boolean = false,
    val isServerVerified: Boolean = false,
    val profileExists: Boolean = false,
    val goalsCount: Int = 0,
    val tasksCount: Int = 0,
    val remindersCount: Int = 0,
    val transactionsCount: Int = 0,
    val healthLogsCount: Int = 0,
    val errorMessage: String? = null
)

class FirestoreLifeRepository(
    private val db: FirebaseFirestore,
    private val userId: String
) {
    private val auth get() = Firebase.auth

    val currentUserId: String get() = userId

    private fun requireUserId(): String {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != userId) {
            throw IllegalStateException("Authenticated user session required.")
        }
        return currentUid
    }

    private fun userDoc() = db.collection("users").document(userId)

    private inline fun <reified T : Any> observeSubcollection(
        subcollection: String,
        orderByField: String? = null,
        descending: Boolean = false
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$subcollection"
        var query: Query = db.collection("users").document(uid).collection(subcollection)
        if (orderByField != null) {
            query = query.orderBy(
                orderByField,
                if (descending) Query.Direction.DESCENDING else Query.Direction.ASCENDING
            )
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Observers ---
    fun observeUserProfile(): Flow<UserProfileModel?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfileModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeGoals(): Flow<List<GoalModel>> = observeSubcollection("goals", "targetDate", descending = false)
    fun observeTasks(): Flow<List<TaskModel>> = observeSubcollection("tasks", "scheduledDate", descending = false)
    fun observeReminders(): Flow<List<ReminderModel>> = observeSubcollection("reminders", "scheduledDate", descending = false)
    fun observeTransactions(): Flow<List<TransactionModel>> = observeSubcollection("transactions", "date", descending = true)
    fun observeBudgets(): Flow<List<BudgetModel>> = observeSubcollection("budgets", "category", descending = false)
    fun observeHealthLogs(): Flow<List<HealthLogModel>> = observeSubcollection("health_logs", "date", descending = true)
    fun observeBusinessEntries(): Flow<List<BusinessEntryModel>> = observeSubcollection("business_entries", "date", descending = true)
    fun observeProjects(): Flow<List<ProjectModel>> = observeSubcollection("projects", "updatedAt", descending = true)
    fun observeAiMessages(): Flow<List<AiMessageModel>> = observeSubcollection("ai_messages", "createdAt", descending = false)

    fun observeFamilies(): Flow<List<FamilyGroupModel>> = flow {
        val uid = requireUserId()
        val path = "families"
        emitAll(
            db.collection("families")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { it.toObjects(FamilyGroupModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFamilyMembers(familyId: String): Flow<List<FamilyMemberModel>> = flow {
        val uid = requireUserId()
        val path = "families/$familyId/members"
        emitAll(
            db.collection("families").document(familyId).collection("members")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { it.toObjects(FamilyMemberModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Profile ---
    suspend fun ensureUserProfile(
        displayName: String,
        email: String?,
        defaultLanguage: String = "sw"
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifBlank { "My Life User" }.take(80),
                    "email" to email?.take(160),
                    "preferredLanguage" to if (defaultLanguage == "en") "en" else "sw",
                    "themeMode" to "system",
                    "soundEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
                Log.d(SYNC_TAG, "Created user profile at $path")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        displayName: String = "My Life User",
        email: String? = null,
        languageCode: String? = null,
        themeMode: String? = null,
        soundEnabled: Boolean? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifBlank { "My Life User" }.take(80),
                    "email" to email?.take(160),
                    "preferredLanguage" to if (languageCode == "en") "en" else "sw",
                    "themeMode" to if (themeMode in listOf("system", "light", "dark")) themeMode!! else "system",
                    "soundEnabled" to (soundEnabled ?: true),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
                Log.d(SYNC_TAG, "Created user profile while saving preferences at $path")
            } else {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (languageCode != null) updates["preferredLanguage"] = if (languageCode == "en") "en" else "sw"
                if (themeMode != null && themeMode in listOf("system", "light", "dark")) updates["themeMode"] = themeMode
                if (soundEnabled != null) updates["soundEnabled"] = soundEnabled
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Queries Firestore directly with Source.SERVER so status accurately reflects live cloud state.
     */
    suspend fun verifyCloudConnection(): Result<CloudSyncStatus> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            val profileSnap = db.collection("users").document(uid).get(Source.SERVER).await()
            val goalsSnap = db.collection("users").document(uid).collection("goals").get(Source.SERVER).await()
            val tasksSnap = db.collection("users").document(uid).collection("tasks").get(Source.SERVER).await()
            val remindersSnap = db.collection("users").document(uid).collection("reminders").get(Source.SERVER).await()
            val txSnap = db.collection("users").document(uid).collection("transactions").get(Source.SERVER).await()
            val healthSnap = db.collection("users").document(uid).collection("health_logs").get(Source.SERVER).await()
            val status = CloudSyncStatus(
                isChecking = false,
                isServerVerified = true,
                profileExists = profileSnap.exists(),
                goalsCount = goalsSnap.size(),
                tasksCount = tasksSnap.size(),
                remindersCount = remindersSnap.size(),
                transactionsCount = txSnap.size(),
                healthLogsCount = healthSnap.size(),
                errorMessage = null
            )
            Log.d(SYNC_TAG, "Server check OK for $path: $status")
            Result.success(status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    // --- Goals CRUD ---
    suspend fun saveGoal(
        existingId: String?,
        title: String,
        category: String,
        targetDate: String,
        progress: Int,
        notes: String,
        explicitCompleted: Boolean? = null
    ): Result<Unit> {
        val cleanTitle = title.trim().take(160)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Title is required"))
        val safeDate = if (DateUtils.isValidIsoDate(targetDate)) targetDate else "2027-12-31"
        val safeCat = if (category in listOf("PERSONAL", "FINANCE", "HEALTH", "BUSINESS", "PROJECT", "FAMILY")) category else "PERSONAL"
        val (normProgress, normDone) = GoalModel.normalizeStatus(
            progress = progress,
            completed = explicitCompleted ?: (progress >= 100)
        )
        val path = "users/$userId/goals"
        return try {
            val uid = requireUserId()
            if (existingId.isNullOrBlank()) {
                val ref = userDoc().collection("goals").document()
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "category" to safeCat,
                    "targetDate" to safeDate,
                    "progressPercent" to normProgress,
                    "notes" to notes.trim().take(600),
                    "completed" to normDone,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                Log.d(SYNC_TAG, "Created goal at $path/${ref.id}")
            } else {
                userDoc().collection("goals").document(existingId).update(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to safeCat,
                        "targetDate" to safeDate,
                        "progressPercent" to normProgress,
                        "notes" to notes.trim().take(600),
                        "completed" to normDone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Log.d(SYNC_TAG, "Updated goal at $path/$existingId")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleGoalComplete(goal: GoalModel): Result<Unit> {
        val nextDone = !goal.completed
        val nextProgress = if (nextDone) 100 else goal.progressPercent.coerceAtMost(80).takeIf { it < 100 } ?: 80
        return saveGoal(
            existingId = goal.id,
            title = goal.title,
            category = goal.category,
            targetDate = goal.targetDate,
            progress = nextProgress,
            notes = goal.notes,
            explicitCompleted = nextDone
        )
    }

    suspend fun deleteGoal(goalId: String): Result<Unit> = deleteSubDoc("goals", goalId)

    // --- Tasks CRUD ---
    suspend fun saveTask(
        existingId: String?,
        title: String,
        priority: String,
        dayOfWeek: Int,
        scheduledDate: String,
        scheduledTime: String,
        recurrence: String,
        category: String,
        completed: Boolean = false
    ): Result<Unit> {
        val cleanTitle = title.trim().take(180)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Title is required"))
        val safePriority = if (priority in listOf("HIGH", "MEDIUM", "LOW")) priority else "MEDIUM"
        val safeRecurrence = if (recurrence in listOf("NONE", "DAILY", "WEEKLY")) recurrence else "NONE"
        val safeDate = if (DateUtils.isValidIsoDate(scheduledDate)) scheduledDate else DateUtils.todayIso()
        val safeTime = if (DateUtils.isValidTime(scheduledTime)) scheduledTime else "09:00"
        val safeDay = dayOfWeek.coerceIn(1, 7)
        val safeCat = category.trim().ifBlank { "PERSONAL" }.take(40)
        val path = "users/$userId/tasks"
        return try {
            val uid = requireUserId()
            if (existingId.isNullOrBlank()) {
                val ref = userDoc().collection("tasks").document()
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "priority" to safePriority,
                        "dayOfWeek" to safeDay,
                        "scheduledDate" to safeDate,
                        "scheduledTime" to safeTime,
                        "recurrence" to safeRecurrence,
                        "category" to safeCat,
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userDoc().collection("tasks").document(existingId).update(
                    mapOf(
                        "title" to cleanTitle,
                        "priority" to safePriority,
                        "dayOfWeek" to safeDay,
                        "scheduledDate" to safeDate,
                        "scheduledTime" to safeTime,
                        "recurrence" to safeRecurrence,
                        "category" to safeCat,
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTask(task: TaskModel): Result<Unit> {
        val path = "users/$userId/tasks/${task.id}"
        return try {
            requireUserId()
            userDoc().collection("tasks").document(task.id).update(
                mapOf(
                    "completed" to !task.completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> = deleteSubDoc("tasks", taskId)

    // --- Reminders CRUD ---
    suspend fun addReminder(
        title: String,
        message: String,
        scheduledDate: String,
        hour: Int,
        minute: Int,
        repeatInterval: String,
        soundEnabled: Boolean
    ): Result<String> {
        val cleanTitle = title.trim().take(140)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Title is required"))
        val safeDate = if (DateUtils.isValidIsoDate(scheduledDate)) scheduledDate else DateUtils.todayIso()
        val safeRepeat = if (repeatInterval in listOf("NONE", "DAILY", "WEEKLY")) repeatInterval else "DAILY"
        val path = "users/$userId/reminders"
        return try {
            val uid = requireUserId()
            val ref = userDoc().collection("reminders").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "message" to message.trim().ifBlank { cleanTitle }.take(400),
                    "scheduledDate" to safeDate,
                    "hour" to hour.coerceIn(0, 23),
                    "minute" to minute.coerceIn(0, 59),
                    "repeatInterval" to safeRepeat,
                    "soundEnabled" to soundEnabled,
                    "enabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReminder(reminder: ReminderModel): Result<Unit> {
        val path = "users/$userId/reminders/${reminder.id}"
        return try {
            requireUserId()
            userDoc().collection("reminders").document(reminder.id).update(
                mapOf(
                    "enabled" to !reminder.enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> = deleteSubDoc("reminders", reminderId)

    // --- Finance CRUD ---
    suspend fun addTransaction(
        type: String,
        category: String,
        title: String,
        amountTsh: Long,
        date: String,
        notes: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(160)
        if (cleanTitle.isEmpty() || amountTsh <= 0L) {
            return Result.failure(IllegalArgumentException("Valid title and positive amount required"))
        }
        val safeType = if (type in listOf("INCOME", "EXPENSE", "SAVING", "DEBT")) type else "EXPENSE"
        val safeCat = category.trim().ifBlank { safeType }.take(60)
        val safeDate = if (DateUtils.isValidIsoDate(date)) date else DateUtils.todayIso()
        val path = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            val ref = userDoc().collection("transactions").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "type" to safeType,
                    "category" to safeCat,
                    "title" to cleanTitle,
                    "amountTsh" to amountTsh.coerceAtMost(1_000_000_000_000L),
                    "date" to safeDate,
                    "notes" to notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(id: String): Result<Unit> = deleteSubDoc("transactions", id)

    suspend fun addBudget(category: String, monthlyLimitTsh: Long): Result<Unit> {
        val cleanCat = category.trim().take(60)
        if (cleanCat.isEmpty() || monthlyLimitTsh <= 0L) {
            return Result.failure(IllegalArgumentException("Valid category and limit required"))
        }
        val path = "users/$userId/budgets"
        return try {
            val uid = requireUserId()
            val ref = userDoc().collection("budgets").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "category" to cleanCat,
                    "monthlyLimitTsh" to monthlyLimitTsh.coerceAtMost(1_000_000_000_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBudget(id: String): Result<Unit> = deleteSubDoc("budgets", id)

    // --- Health Logs ---
    suspend fun upsertHealthLog(
        date: String,
        waterGlasses: Int,
        sleepHours: Double,
        exerciseMinutes: Int,
        mealsCount: Int,
        mood: String,
        notes: String = ""
    ): Result<Unit> {
        val safeDate = if (DateUtils.isValidIsoDate(date)) date else DateUtils.todayIso()
        val safeMood = if (mood in listOf("GREAT", "GOOD", "TIRED", "STRESSED")) mood else "GOOD"
        val path = "users/$userId/health_logs/$safeDate"
        return try {
            val uid = requireUserId()
            val ref = userDoc().collection("health_logs").document(safeDate)
            val snap = ref.get().await()
            val data = mutableMapOf<String, Any>(
                "date" to safeDate,
                "waterGlasses" to waterGlasses.coerceIn(0, 25),
                "sleepHours" to sleepHours.coerceIn(0.0, 24.0),
                "exerciseMinutes" to exerciseMinutes.coerceIn(0, 600),
                "mealsCount" to mealsCount.coerceIn(0, 12),
                "mood" to safeMood,
                "notes" to notes.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(data).await()
            } else {
                data["userId"] = uid
                data["createdAt"] = FieldValue.serverTimestamp()
                ref.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Business CRUD ---
    suspend fun addBusinessEntry(
        itemName: String,
        entryType: String,
        quantity: Int,
        amountTsh: Long,
        note: String,
        date: String = DateUtils.todayIso()
    ): Result<Unit> {
        val cleanName = itemName.trim().take(160)
        if (cleanName.isEmpty() || amountTsh <= 0L) {
            return Result.failure(IllegalArgumentException("Valid item name and amount required"))
        }
        val safeType = if (entryType in listOf("SALE", "EXPENSE", "INVENTORY")) entryType else "SALE"
        val safeDate = if (DateUtils.isValidIsoDate(date)) date else DateUtils.todayIso()
        val path = "users/$userId/business_entries"
        return try {
            val uid = requireUserId()
            userDoc().collection("business_entries").document().set(
                mapOf(
                    "userId" to uid,
                    "itemName" to cleanName,
                    "entryType" to safeType,
                    "quantity" to quantity.coerceIn(1, 1_000_000),
                    "amountTsh" to amountTsh.coerceAtMost(1_000_000_000_000L),
                    "customerOrNote" to note.trim().take(300),
                    "date" to safeDate,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBusinessEntry(id: String): Result<Unit> = deleteSubDoc("business_entries", id)

    // --- Projects CRUD ---
    suspend fun saveProject(
        existingId: String?,
        name: String,
        projectType: String,
        location: String,
        budgetTsh: Long,
        spentTsh: Long,
        progressPercent: Int,
        nextMilestone: String
    ): Result<Unit> {
        val cleanName = name.trim().take(160)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Project name is required"))
        val safeType = if (projectType in listOf("CONSTRUCTION", "LAND", "OTHER")) projectType else "CONSTRUCTION"
        val safeProgress = progressPercent.coerceIn(0, 100)
        val status = when {
            safeProgress >= 100 -> "DONE"
            safeProgress == 0 -> "PLANNING"
            else -> "ACTIVE"
        }
        val path = "users/$userId/projects"
        return try {
            val uid = requireUserId()
            if (existingId.isNullOrBlank()) {
                userDoc().collection("projects").document().set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "projectType" to safeType,
                        "location" to location.trim().take(160),
                        "budgetTsh" to budgetTsh.coerceAtLeast(0L).coerceAtMost(1_000_000_000_000L),
                        "spentTsh" to spentTsh.coerceAtLeast(0L).coerceAtMost(1_000_000_000_000L),
                        "progressPercent" to safeProgress,
                        "nextMilestone" to nextMilestone.trim().take(240),
                        "status" to status,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userDoc().collection("projects").document(existingId).update(
                    mapOf(
                        "name" to cleanName,
                        "projectType" to safeType,
                        "location" to location.trim().take(160),
                        "budgetTsh" to budgetTsh.coerceAtLeast(0L).coerceAtMost(1_000_000_000_000L),
                        "spentTsh" to spentTsh.coerceAtLeast(0L).coerceAtMost(1_000_000_000_000L),
                        "progressPercent" to safeProgress,
                        "nextMilestone" to nextMilestone.trim().take(240),
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(id: String): Result<Unit> = deleteSubDoc("projects", id)

    // --- Family Group Creation (separate Google accounts, private data stays isolated) ---
    suspend fun createFamilyGroup(name: String, ownerDisplayName: String): Result<String> {
        val cleanName = name.trim().take(100)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Family name required"))
        val code = "ML" + Random.nextInt(100000, 999999).toString()
        val path = "families"
        return try {
            val uid = requireUserId()
            val familyRef = db.collection("families").document()
            val batch = db.batch()
            batch.set(
                familyRef,
                mapOf(
                    "ownerId" to uid,
                    "name" to cleanName,
                    "inviteCode" to code,
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                familyRef.collection("members").document(uid),
                mapOf(
                    "memberUid" to uid,
                    "ownerId" to uid,
                    "displayName" to ownerDisplayName.trim().ifBlank { "Owner" }.take(80),
                    "role" to "OWNER",
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(familyRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- AI Messages ---
    suspend fun addAiMessage(fromUser: Boolean, text: String): Result<Unit> {
        val clean = text.trim().take(12_000)
        if (clean.isEmpty()) return Result.success(Unit)
        val path = "users/$userId/ai_messages"
        return try {
            val uid = requireUserId()
            userDoc().collection("ai_messages").document().set(
                mapOf(
                    "userId" to uid,
                    "fromUser" to fromUser,
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAiMessages(messageIds: List<String>): Result<Unit> {
        val path = "users/$userId/ai_messages"
        return try {
            requireUserId()
            val batch = db.batch()
            messageIds.take(400).forEach { id ->
                batch.delete(userDoc().collection("ai_messages").document(id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteSubDoc(subcollection: String, docId: String): Result<Unit> {
        val path = "users/$userId/$subcollection/$docId"
        return try {
            requireUserId()
            if (docId.isBlank()) return Result.failure(IllegalArgumentException("Blank doc ID"))
            userDoc().collection(subcollection).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Strictly grounded snapshot built exclusively from the authenticated user's real Firestore records.
     */
    fun buildGroundedSnapshot(
        displayName: String,
        goals: List<GoalModel>,
        tasks: List<TaskModel>,
        reminders: List<ReminderModel>,
        transactions: List<TransactionModel>,
        budgets: List<BudgetModel>,
        healthLogs: List<HealthLogModel>,
        businessEntries: List<BusinessEntryModel>,
        projects: List<ProjectModel>
    ): String = buildString {
        appendLine("Today: ${DateUtils.todayIso()}")
        appendLine("Authenticated User: $displayName")
        appendLine("Notice: ZERO demo records exist. Every line below is real authenticated user data.")
        appendLine()

        appendLine("GOALS (${goals.size}):")
        if (goals.isEmpty()) appendLine("- NONE recorded yet.")
        goals.forEach {
            appendLine("- ${it.title} | Category=${it.category} | Progress=${it.progressPercent}% | Completed=${it.completed} | Target=${it.targetDate}")
        }
        appendLine()

        val unfinished = tasks.filter { !it.completed }
        appendLine("TASKS (total=${tasks.size}, unfinished=${unfinished.size}, completed=${tasks.count { it.completed }}):")
        if (tasks.isEmpty()) appendLine("- NONE recorded yet.")
        tasks.forEach {
            appendLine("- ${it.title} | Priority=${it.priority} | Date=${it.scheduledDate} ${it.scheduledTime} | Repeat=${it.recurrence} | Completed=${it.completed}")
        }
        appendLine()

        appendLine("REMINDERS (${reminders.size}):")
        if (reminders.isEmpty()) appendLine("- NONE recorded yet.")
        reminders.forEach {
            appendLine("- ${it.title} | Date=${it.scheduledDate} ${String.format(Locale.US, "%02d:%02d", it.hour, it.minute)} | Repeat=${it.repeatInterval} | Enabled=${it.enabled}")
        }
        appendLine()

        val income = transactions.filter { it.type == "INCOME" }.sumOf { it.amountTsh }
        val expense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amountTsh }
        val saving = transactions.filter { it.type == "SAVING" }.sumOf { it.amountTsh }
        val debt = transactions.filter { it.type == "DEBT" }.sumOf { it.amountTsh }
        appendLine("FINANCE IN TSh (entries=${transactions.size}):")
        if (transactions.isEmpty()) {
            appendLine("- NONE recorded yet.")
        } else {
            appendLine("- Total Income=${DateUtils.formatTsh(income)}, Expenses=${DateUtils.formatTsh(expense)}, Net=${DateUtils.formatTsh(income - expense)}, Savings=${DateUtils.formatTsh(saving)}, Debt=${DateUtils.formatTsh(debt)}")
            transactions.take(15).forEach {
                appendLine("  * ${it.type} | ${it.category} | ${it.title}: ${DateUtils.formatTsh(it.amountTsh)} (${it.date})")
            }
        }
        if (budgets.isNotEmpty()) {
            appendLine("- Monthly Budgets: " + budgets.joinToString("; ") { "${it.category}=${DateUtils.formatTsh(it.monthlyLimitTsh)}" })
        }
        appendLine()

        appendLine("HEALTH LOGS (${healthLogs.size}):")
        if (healthLogs.isEmpty()) appendLine("- NONE recorded yet.")
        healthLogs.take(7).forEach {
            appendLine("- ${it.date} | Water=${it.waterGlasses} glasses | Sleep=${it.sleepHours}h | Exercise=${it.exerciseMinutes}m | Meals=${it.mealsCount} | Mood=${it.mood}")
        }
        appendLine()

        val sales = businessEntries.filter { it.entryType == "SALE" }.sumOf { it.amountTsh }
        val bizExp = businessEntries.filter { it.entryType == "EXPENSE" }.sumOf { it.amountTsh }
        appendLine("EDUCATIONAL MATERIALS BUSINESS (${businessEntries.size}):")
        if (businessEntries.isEmpty()) {
            appendLine("- NONE recorded yet.")
        } else {
            appendLine("- Total Sales=${DateUtils.formatTsh(sales)}, Expenses=${DateUtils.formatTsh(bizExp)}, Profit=${DateUtils.formatTsh(sales - bizExp)}")
            businessEntries.take(10).forEach {
                appendLine("  * ${it.entryType} | ${it.itemName} (qty ${it.quantity}): ${DateUtils.formatTsh(it.amountTsh)} (${it.date})")
            }
        }
        appendLine()

        appendLine("PROJECTS (${projects.size}):")
        if (projects.isEmpty()) appendLine("- NONE recorded yet.")
        projects.forEach {
            appendLine("- ${it.name} [${it.projectType}] | Location=${it.location} | Progress=${it.progressPercent}% | Spent=${DateUtils.formatTsh(it.spentTsh)} / Budget=${DateUtils.formatTsh(it.budgetTsh)} | Status=${it.status} | Next=${it.nextMilestone}")
        }
    }
}
