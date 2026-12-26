package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChatTurn
import com.example.ai.LifeAiService
import com.example.data.*
import com.example.preferences.AppPreferences
import com.example.preferences.ThemeMode
import com.example.preferences.UserPrefs
import com.example.reminders.ReminderScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val TAG = "LifeViewModel"

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class LifeViewModel(
    private val appContext: Context,
    private val repository: FirestoreLifeRepository,
    private val userDisplayName: String,
    private val userEmail: String?,
    private val databaseId: String = ""
) : ViewModel() {
    private val preferences = AppPreferences(appContext)
    private val aiService = LifeAiService()

    val userUid: String get() = repository.currentUserId
    val firestoreDatabaseId: String get() = databaseId

    val userPrefs: StateFlow<UserPrefs> = preferences.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefs())

    private val isSw: Boolean get() = userPrefs.value.languageCode == "sw"

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _cloudStatus = MutableStateFlow(CloudSyncStatus(isChecking = true))
    val cloudStatus: StateFlow<CloudSyncStatus> = _cloudStatus.asStateFlow()

    private val _isInitialLoading = MutableStateFlow(true)
    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private fun <T> Flow<List<T>>.asSafeListState(): StateFlow<List<T>> =
        this.onEach { _isInitialLoading.value = false }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                _isInitialLoading.value = false
                _syncError.value = root.message ?: "Failed to sync data from Firestore."
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userProfile: StateFlow<UserProfileModel?> = repository.observeUserProfile()
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val goals: StateFlow<List<GoalModel>> = repository.observeGoals().asSafeListState()
    val tasks: StateFlow<List<TaskModel>> = repository.observeTasks().asSafeListState()
    val reminders: StateFlow<List<ReminderModel>> = repository.observeReminders().asSafeListState()
    val transactions: StateFlow<List<TransactionModel>> = repository.observeTransactions().asSafeListState()
    val budgets: StateFlow<List<BudgetModel>> = repository.observeBudgets().asSafeListState()
    val healthLogs: StateFlow<List<HealthLogModel>> = repository.observeHealthLogs().asSafeListState()
    val businessEntries: StateFlow<List<BusinessEntryModel>> = repository.observeBusinessEntries().asSafeListState()
    val projects: StateFlow<List<ProjectModel>> = repository.observeProjects().asSafeListState()
    val aiMessages: StateFlow<List<AiMessageModel>> = repository.observeAiMessages().asSafeListState()
    val families: StateFlow<List<FamilyGroupModel>> = repository.observeFamilies().asSafeListState()

    val familyMembers: StateFlow<List<FamilyMemberModel>> = families
        .map { it.firstOrNull()?.id }
        .distinctUntilChanged()
        .flatMapLatest { familyId ->
            if (familyId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeFamilyMembers(familyId)
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            ReminderScheduler.ensureChannel(appContext)
            repository.ensureUserProfile(
                displayName = userDisplayName,
                email = userEmail,
                defaultLanguage = userPrefs.value.languageCode
            ).onSuccess {
                verifyCloudSync()
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to initialize cloud profile."
                _syncError.value = msg
                _cloudStatus.value = CloudSyncStatus(
                    isChecking = false,
                    isServerVerified = false,
                    errorMessage = msg
                )
            }
        }
    }

    fun clearSyncError() {
        _syncError.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun verifyCloudSync() {
        viewModelScope.launch {
            _cloudStatus.value = _cloudStatus.value.copy(isChecking = true, errorMessage = null)
            repository.verifyCloudConnection()
                .onSuccess { status ->
                    _cloudStatus.value = status
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Could not verify Firestore server connection."
                    _cloudStatus.value = CloudSyncStatus(
                        isChecking = false,
                        isServerVerified = false,
                        errorMessage = msg
                    )
                    _syncError.value = msg
                }
        }
    }

    private fun runMutation(
        successMessage: String? = null,
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                block()
                    .onSuccess {
                        if (!successMessage.isNullOrBlank()) {
                            _statusMessage.value = successMessage
                        }
                    }
                    .onFailure { err ->
                        _statusMessage.value = null
                        _syncError.value = err.localizedMessage ?: "Operation failed."
                    }
            } finally {
                _isSaving.value = false
            }
        }
    }

    // Settings
    fun toggleLanguage() = viewModelScope.launch {
        val next = if (userPrefs.value.languageCode == "sw") "en" else "sw"
        preferences.setLanguage(next)
        repository.updateProfilePreferences(
            displayName = userDisplayName,
            email = userEmail,
            languageCode = next
        ).onFailure { err ->
            _syncError.value = err.localizedMessage ?: "Failed to save language preference to cloud."
        }
    }

    fun setLanguage(code: String) = viewModelScope.launch {
        preferences.setLanguage(code)
        repository.updateProfilePreferences(
            displayName = userDisplayName,
            email = userEmail,
            languageCode = code
        ).onFailure { err ->
            _syncError.value = err.localizedMessage ?: "Failed to save language preference to cloud."
        }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        preferences.setThemeMode(mode)
        repository.updateProfilePreferences(
            displayName = userDisplayName,
            email = userEmail,
            themeMode = mode.key
        ).onFailure { err ->
            _syncError.value = err.localizedMessage ?: "Failed to save theme preference to cloud."
        }
    }

    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setSoundEnabled(enabled)
        repository.updateProfilePreferences(
            displayName = userDisplayName,
            email = userEmail,
            soundEnabled = enabled
        ).onFailure { err ->
            _syncError.value = err.localizedMessage ?: "Failed to save sound preference to cloud."
        }
    }

    // Goals
    fun saveGoal(
        existing: GoalModel? = null,
        title: String,
        category: String,
        targetDate: String,
        progress: Int,
        notes: String
    ) = runMutation(
        successMessage = if (isSw) "Lengo limehifadhiwa kwenye wingu." else "Goal saved to cloud."
    ) {
        repository.saveGoal(existing?.id, title, category, targetDate, progress, notes)
    }

    fun toggleGoalComplete(goal: GoalModel) = runMutation(
        successMessage = if (isSw) "Hali ya lengo imesasishwa." else "Goal status updated."
    ) {
        repository.toggleGoalComplete(goal)
    }

    fun deleteGoal(goal: GoalModel) = runMutation(
        successMessage = if (isSw) "Lengo limefutwa." else "Goal deleted."
    ) {
        repository.deleteGoal(goal.id)
    }

    // Tasks
    fun addTask(
        title: String,
        priority: String,
        dayOfWeek: Int,
        scheduledDate: String,
        scheduledTime: String,
        recurrence: String,
        category: String
    ) = runMutation(
        successMessage = if (isSw) "Kazi imehifadhiwa kwenye wingu." else "Task saved to cloud."
    ) {
        repository.saveTask(null, title, priority, dayOfWeek, scheduledDate, scheduledTime, recurrence, category, false)
    }

    fun toggleTask(task: TaskModel) = runMutation {
        repository.toggleTask(task)
    }

    fun deleteTask(task: TaskModel) = runMutation(
        successMessage = if (isSw) "Kazi imefutwa." else "Task deleted."
    ) {
        repository.deleteTask(task.id)
    }

    // Reminders (with date + time + repeat + sound)
    fun addReminder(
        title: String,
        message: String,
        scheduledDate: String,
        hour: Int,
        minute: Int,
        repeatInterval: String,
        soundEnabled: Boolean
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val res = repository.addReminder(title, message, scheduledDate, hour, minute, repeatInterval, soundEnabled)
                res.onSuccess { docId ->
                    scheduleLocalReminder(docId, title, message, scheduledDate, hour, minute, repeatInterval, soundEnabled)
                    _statusMessage.value = if (isSw) "Kikumbusho kimehifadhiwa kwenye wingu." else "Reminder saved to cloud."
                }.onFailure { err ->
                    _statusMessage.value = null
                    _syncError.value = err.localizedMessage ?: "Failed to save reminder."
                }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun toggleReminder(reminder: ReminderModel) {
        viewModelScope.launch {
            val willEnable = !reminder.enabled
            repository.toggleReminder(reminder).onSuccess {
                if (willEnable) {
                    scheduleLocalReminder(
                        reminder.id, reminder.title, reminder.message,
                        reminder.scheduledDate, reminder.hour, reminder.minute,
                        reminder.repeatInterval, reminder.soundEnabled
                    )
                } else {
                    ReminderScheduler.cancelReminder(appContext, reminder.id.hashCode())
                }
                _statusMessage.value = if (isSw) "Kikumbusho kimesasishwa." else "Reminder updated."
            }.onFailure {
                _statusMessage.value = null
                _syncError.value = it.localizedMessage ?: "Failed to update reminder."
            }
        }
    }

    fun deleteReminder(reminder: ReminderModel) = runMutation(
        successMessage = if (isSw) "Kikumbusho kimefutwa." else "Reminder deleted."
    ) {
        repository.deleteReminder(reminder.id).onSuccess {
            ReminderScheduler.cancelReminder(appContext, reminder.id.hashCode())
        }
    }

    fun triggerTestReminder(isSwahili: Boolean) {
        if (!ReminderScheduler.hasNotificationPermission(appContext)) {
            _statusMessage.value = null
            _syncError.value = if (isSwahili) {
                "Ruhusa ya arifa haijatolewa. Tafadhali ruhusu arifa kwanza."
            } else {
                "Notification permission is not granted. Please enable notifications first."
            }
            return
        }
        val playSound = userPrefs.value.soundEnabled
        if (playSound) ReminderScheduler.playTestChime(appContext)
        ReminderScheduler.postNotification(
            context = appContext,
            id = 9999,
            title = "MY LIFE 2027",
            message = if (isSwahili) "Jaribio la kikumbusho na sauti limetumwa!"
            else "Test reminder notification sent!",
            playSound = playSound
        )
        _statusMessage.value = if (isSwahili) "Arifa ya jaribio imetumwa." else "Test notification sent."
    }

    private fun scheduleLocalReminder(
        id: String,
        title: String,
        message: String,
        scheduledDate: String,
        hour: Int,
        minute: Int,
        repeatInterval: String,
        soundEnabled: Boolean
    ) {
        val cal = Calendar.getInstance()
        try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(scheduledDate)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) { }
        cal.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        cal.set(Calendar.MINUTE, minute.coerceIn(0, 59))
        cal.set(Calendar.SECOND, 0)
        if (cal.timeInMillis <= System.currentTimeMillis() && repeatInterval != "NONE") {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        ReminderScheduler.scheduleReminder(
            context = appContext,
            id = id.hashCode(),
            title = title,
            message = message.ifBlank { title },
            triggerAtMillis = cal.timeInMillis,
            repeatInterval = repeatInterval,
            soundEnabled = soundEnabled && userPrefs.value.soundEnabled
        )
    }

    // Finance
    fun addTransaction(type: String, category: String, title: String, amountTsh: Long, notes: String) = runMutation(
        successMessage = if (isSw) "Muamala umehifadhiwa kwenye wingu." else "Transaction saved to cloud."
    ) {
        repository.addTransaction(type, category, title, amountTsh, DateUtils.todayIso(), notes)
    }

    fun deleteTransaction(tx: TransactionModel) = runMutation(
        successMessage = if (isSw) "Muamala umefutwa." else "Transaction deleted."
    ) {
        repository.deleteTransaction(tx.id)
    }

    fun addBudget(category: String, monthlyLimitTsh: Long) = runMutation(
        successMessage = if (isSw) "Bajeti imehifadhiwa kwenye wingu." else "Budget saved to cloud."
    ) {
        repository.addBudget(category, monthlyLimitTsh)
    }

    fun deleteBudget(budget: BudgetModel) = runMutation(
        successMessage = if (isSw) "Bajeti imefutwa." else "Budget deleted."
    ) {
        repository.deleteBudget(budget.id)
    }

    // Health
    fun updateTodayHealth(
        waterDelta: Int = 0,
        mealsDelta: Int = 0,
        exerciseDelta: Int = 0,
        sleepHours: Float? = null,
        mood: String? = null
    ) = runMutation(
        successMessage = if (isSw) "Kumbukumbu ya afya imehifadhiwa." else "Health log saved to cloud."
    ) {
        val today = DateUtils.todayIso()
        val existing = healthLogs.value.firstOrNull { it.date == today }
        repository.upsertHealthLog(
            date = today,
            waterGlasses = ((existing?.waterGlasses ?: 0) + waterDelta).coerceIn(0, 25),
            sleepHours = (sleepHours?.toDouble() ?: existing?.sleepHours ?: 7.0).coerceIn(0.0, 24.0),
            exerciseMinutes = ((existing?.exerciseMinutes ?: 0) + exerciseDelta).coerceIn(0, 600),
            mealsCount = ((existing?.mealsCount ?: 0) + mealsDelta).coerceIn(0, 12),
            mood = mood ?: existing?.mood ?: "GOOD"
        )
    }

    // Business
    fun addBusinessEntry(itemName: String, entryType: String, quantity: Int, amountTsh: Long, note: String) =
        runMutation(
            successMessage = if (isSw) "Rekodi ya biashara imehifadhiwa." else "Business entry saved to cloud."
        ) {
            repository.addBusinessEntry(itemName, entryType, quantity, amountTsh, note, DateUtils.todayIso())
        }

    fun deleteBusinessEntry(entry: BusinessEntryModel) = runMutation(
        successMessage = if (isSw) "Rekodi imefutwa." else "Business entry deleted."
    ) {
        repository.deleteBusinessEntry(entry.id)
    }

    // Projects
    fun saveProject(
        existing: ProjectModel? = null,
        name: String,
        type: String,
        location: String,
        budgetTsh: Long,
        spentTsh: Long,
        progress: Int,
        nextMilestone: String
    ) = runMutation(
        successMessage = if (isSw) "Mradi umehifadhiwa kwenye wingu." else "Project saved to cloud."
    ) {
        repository.saveProject(existing?.id, name, type, location, budgetTsh, spentTsh, progress, nextMilestone)
    }

    fun deleteProject(project: ProjectModel) = runMutation(
        successMessage = if (isSw) "Mradi umefutwa." else "Project deleted."
    ) {
        repository.deleteProject(project.id)
    }

    // Family Group
    fun createFamilyGroup(name: String) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                repository.createFamilyGroup(name, userDisplayName)
                    .onSuccess {
                        _statusMessage.value = if (isSw) "Kundi la familia limeundwa." else "Family group created."
                    }
                    .onFailure {
                        _statusMessage.value = null
                        _syncError.value = it.localizedMessage ?: "Failed to create family group."
                    }
            } finally {
                _isSaving.value = false
            }
        }
    }

    // AI Life Assistant (strictly analyses real authenticated Firestore data)
    fun sendAiPrompt(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _aiState.value is AiUiState.Loading || _aiState.value is AiUiState.Streaming) return

        val lang = userPrefs.value.languageCode
        val historySnapshot = aiMessages.value.map { AiChatTurn(it.fromUser, it.text) }
        val dataSnapshot = repository.buildGroundedSnapshot(
            displayName = userDisplayName,
            goals = goals.value,
            tasks = tasks.value,
            reminders = reminders.value,
            transactions = transactions.value,
            budgets = budgets.value,
            healthLogs = healthLogs.value,
            businessEntries = businessEntries.value,
            projects = projects.value
        )

        viewModelScope.launch {
            repository.addAiMessage(fromUser = true, text = clean).onFailure { err ->
                _syncError.value = err.localizedMessage ?: "Failed to save message to Firestore."
            }
            _aiState.value = AiUiState.Loading
            try {
                val reply = aiService.streamReply(
                    languageCode = lang,
                    dataSnapshot = dataSnapshot,
                    userPrompt = clean,
                    history = historySnapshot,
                    onChunk = { accumulated -> _aiState.value = AiUiState.Streaming(accumulated) }
                )
                if (reply.isNotBlank()) {
                    repository.addAiMessage(fromUser = false, text = reply).onFailure { err ->
                        _syncError.value = err.localizedMessage ?: "Failed to save AI reply to Firestore."
                    }
                    _aiState.value = AiUiState.Idle
                } else {
                    _aiState.value = AiUiState.Error(
                        if (lang == "sw") "Msaidizi wa AI hakurudisha jibu. Jaribu tena."
                        else "AI Assistant returned an empty response. Please try again."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI timed out", e)
                _aiState.value = AiUiState.Error(
                    if (lang == "sw") "Muda wa kujibu umeisha. Tafadhali jaribu tena."
                    else "Request timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI request failed", e)
                _aiState.value = AiUiState.Error(
                    e.localizedMessage ?: if (lang == "sw") "Imeshindwa kuwasiliana na AI." else "Failed to reach AI Assistant."
                )
            }
        }
    }

    fun clearAiChat() = runMutation {
        _aiState.value = AiUiState.Idle
        repository.clearAiMessages(aiMessages.value.map { it.id })
    }

    fun dismissAiError() {
        _aiState.value = AiUiState.Idle
    }
}
