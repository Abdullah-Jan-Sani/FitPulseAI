package com.fitpulse.ai.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitpulse.ai.ai.FoodVisionCandidate
import com.fitpulse.ai.ai.GeneratedWorkoutPlan
import com.fitpulse.ai.ai.WorkoutGenerationInput
import com.fitpulse.ai.data.firebase.AuthResult
import com.fitpulse.ai.data.model.*
import com.fitpulse.ai.data.repository.FitPulseRepository
import com.fitpulse.ai.data.repository.WeeklyReportData
import com.fitpulse.ai.domain.DateUtils
import com.fitpulse.ai.domain.HealthCalculators
import com.fitpulse.ai.ui.theme.AppThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class ActiveSetRow(
    val setNumber: Int,
    val reps: Int,
    val weightKg: Double,
    val completed: Boolean = false
)

data class ActiveExerciseSession(
    val exerciseId: String,
    val name: String,
    val targetMuscle: String,
    val instructions: String,
    val restSeconds: Int,
    val previousBest: String,
    val sets: List<ActiveSetRow>
)

data class ActiveWorkoutState(
    val routineId: String? = null,
    val title: String = "",
    val bodyParts: List<String> = emptyList(),
    val readinessBefore: Int = 75,
    val exercises: List<ActiveExerciseSession> = emptyList(),
    val currentExerciseIndex: Int = 0,
    val isPaused: Boolean = false,
    val startedAtMs: Long = System.currentTimeMillis(),
    val restRemainingSeconds: Int = 0,
    val notes: String = ""
)

data class WorkoutCompletionSummary(
    val title: String,
    val durationMinutes: Int,
    val totalSets: Int,
    val totalVolumeKg: Double,
    val exercisesCompleted: Int,
    val prsCount: Int
)

data class InAppNotification(
    val id: String,
    val title: String,
    val message: String,
    val timestampLabel: String,
    val isRead: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class FitPulseViewModel(val repository: FitPulseRepository) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    val activeUid: StateFlow<String?> = repository.activeUidFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val currentUser: StateFlow<UserEntity?> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(null) else repository.observeUser(uid)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val preferences: StateFlow<UserPreferencesEntity?> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(null) else repository.observePreferences(uid)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val themeMode: StateFlow<AppThemeMode> = preferences.map { pref ->
        when (pref?.themeMode) {
            "LIGHT" -> AppThemeMode.LIGHT
            "SYSTEM" -> AppThemeMode.SYSTEM
            else -> AppThemeMode.DARK
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppThemeMode.DARK)

    val routines: StateFlow<List<WorkoutRoutineEntity>> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeRoutines(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exercises: StateFlow<List<ExerciseEntity>> = activeUid.flatMapLatest { uid ->
        repository.observeExercises(uid ?: "global")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutLogs: StateFlow<List<WorkoutLogEntity>> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeWorkoutLogs(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val setLogs: StateFlow<List<SetLogEntity>> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeSetLogs(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val foodItems: StateFlow<List<FoodItemEntity>> = activeUid.flatMapLatest { uid ->
        repository.observeFoodItems(uid ?: "global")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedNutritionDate = MutableStateFlow(DateUtils.todayKey())

    val foodLogsForSelectedDate: StateFlow<List<FoodLogEntity>> = combine(activeUid, selectedNutritionDate) { uid, date ->
        uid to date
    }.flatMapLatest { (uid, date) ->
        if (uid == null) flowOf(emptyList()) else repository.observeFoodLogsByDate(uid, date)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFoodLogs: StateFlow<List<FoodLogEntity>> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeAllFoodLogs(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nutritionRecords: StateFlow<List<NutritionRecordEntity>> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeNutritionRecords(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recoveryLogs: StateFlow<List<RecoveryLogEntity>> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeRecoveryLogs(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val progressRecords: StateFlow<List<ProgressRecordEntity>> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeProgressRecords(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeHabits(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<AchievementEntity>> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeAchievements(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calendarEntries: StateFlow<List<WorkoutCalendarEntity>> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeCalendarEntries(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatHistory: StateFlow<List<ChatMessageEntity>> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeChatHistory(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notificationSettings: StateFlow<NotificationSettingEntity?> = activeUid.flatMapLatest { uid ->
        if (uid == null) flowOf(null) else repository.observeNotificationSettings(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // --- Interactive Workflow States ---
    private val _activeWorkout = MutableStateFlow<ActiveWorkoutState?>(null)
    val activeWorkout: StateFlow<ActiveWorkoutState?> = _activeWorkout.asStateFlow()

    private val _lastCompletionSummary = MutableStateFlow<WorkoutCompletionSummary?>(null)
    val lastCompletionSummary: StateFlow<WorkoutCompletionSummary?> = _lastCompletionSummary.asStateFlow()

    private val _generatedWorkout = MutableStateFlow<GeneratedWorkoutPlan?>(null)
    val generatedWorkout: StateFlow<GeneratedWorkoutPlan?> = _generatedWorkout.asStateFlow()

    private val _isGeneratingWorkout = MutableStateFlow(false)
    val isGeneratingWorkout: StateFlow<Boolean> = _isGeneratingWorkout.asStateFlow()

    private val _isChatTyping = MutableStateFlow(false)
    val isChatTyping: StateFlow<Boolean> = _isChatTyping.asStateFlow()

    private val _weeklyReport = MutableStateFlow<WeeklyReportData?>(null)
    val weeklyReport: StateFlow<WeeklyReportData?> = _weeklyReport.asStateFlow()

    private val _foodVisionCandidates = MutableStateFlow<List<FoodVisionCandidate>>(emptyList())
    val foodVisionCandidates: StateFlow<List<FoodVisionCandidate>> = _foodVisionCandidates.asStateFlow()

    private val _foodVisionStatus = MutableStateFlow<String?>(null)
    val foodVisionStatus: StateFlow<String?> = _foodVisionStatus.asStateFlow()

    private val _isAnalyzingFood = MutableStateFlow(false)
    val isAnalyzingFood: StateFlow<Boolean> = _isAnalyzingFood.asStateFlow()

    private val _notifications = MutableStateFlow(
        listOf(
            InAppNotification("n1", "Welcome to FITPULSE AI", "Complete a quick readiness check-in before starting today's session.", "Today"),
            InAppNotification("n2", "Hydration Tip", "Tap +250 ml on the Dashboard anytime to keep your hydration log accurate.", "Today")
        )
    )
    val notifications: StateFlow<List<InAppNotification>> = _notifications.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeSeedDataAndKeys()
            // Restore active Firebase user if present
            val fbUser = repository.firebase.currentFirebaseUser()
            if (fbUser != null && repository.activeUidFlow.first() == null) {
                repository.setActiveUid(fbUser.uid)
            }
        }
    }

    fun clearStatusMessage() { _statusMessage.value = null }
    fun postStatus(msg: String) { _statusMessage.value = msg }
    fun clearAuthError() { _authError.value = null }

    fun markNotificationsRead() {
        _notifications.value = _notifications.value.map { it.copy(isRead = true) }
    }

    // --- Auth Actions ---

    fun signUp(name: String, email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            when (val res = repository.registerUser(name, email, password)) {
                is AuthResult.Success -> {
                    _statusMessage.value = "Account created! Welcome to FITPULSE AI."
                    onSuccess()
                }
                is AuthResult.Error -> _authError.value = res.message
            }
            _authLoading.value = false
        }
    }

    fun login(email: String, password: String, onSuccess: (Boolean) -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            when (val res = repository.loginUser(email, password)) {
                is AuthResult.Success -> {
                    val user = repository.observeUser(res.uid).first()
                    onSuccess(user?.onboardingCompleted == true)
                }
                is AuthResult.Error -> _authError.value = res.message
            }
            _authLoading.value = false
        }
    }

    fun signInWithGoogle(activityContext: Context, onSuccess: (Boolean) -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            when (val res = repository.loginWithGoogle(activityContext)) {
                is AuthResult.Success -> {
                    val user = repository.observeUser(res.uid).first()
                    _statusMessage.value = "Signed in with Google as ${res.displayName}"
                    onSuccess(user?.onboardingCompleted == true)
                }
                is AuthResult.Error -> _authError.value = res.message
            }
            _authLoading.value = false
        }
    }

    fun continueAsDemoGuest(onSuccess: (Boolean) -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            val user = repository.signInAsDemoGuest()
            _authLoading.value = false
            onSuccess(user.onboardingCompleted)
        }
    }

    fun sendPasswordReset(email: String, onSent: (String) -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            val res = repository.firebase.sendPasswordReset(email)
            _authLoading.value = false
            res.onSuccess { onSent(it) }
                .onFailure { _authError.value = it.localizedMessage ?: "Unable to send reset email." }
        }
    }

    fun updatePassword(newPassword: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            val res = repository.firebase.updatePassword(newPassword)
            _authLoading.value = false
            res.onSuccess { onDone(it) }
                .onFailure { _authError.value = it.localizedMessage ?: "Unable to update password." }
        }
    }

    fun sendEmailVerification() {
        viewModelScope.launch {
            val res = repository.firebase.sendEmailVerification()
            _statusMessage.value = res.getOrElse { it.localizedMessage ?: "Failed to send verification email." }
        }
    }

    fun refreshEmailVerification(onVerified: () -> Unit) {
        viewModelScope.launch {
            val verified = repository.firebase.reloadEmailVerifiedStatus()
            val u = currentUser.value
            if (u != null && verified) {
                repository.saveUser(u.copy(isEmailVerified = true))
                onVerified()
            } else {
                _statusMessage.value = "Email not verified yet. Check your inbox and tap again."
            }
        }
    }

    fun completeOnboarding(
        name: String,
        age: Int,
        dob: String,
        biologicalSex: String,
        heightCm: Double,
        weightKg: Double,
        experience: String,
        preferencesList: List<String>,
        goalsList: List<String>,
        equipmentCategory: String,
        equipmentItems: List<String>,
        availableDays: List<String>,
        durationMin: Int,
        schedule: String,
        loadDemoData: Boolean,
        onFinished: () -> Unit
    ) {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            val existing = currentUser.value ?: return@launch
            repository.saveUser(
                existing.copy(
                    displayName = name.ifBlank { existing.displayName },
                    age = age,
                    dateOfBirth = dob,
                    biologicalSex = biologicalSex,
                    heightCm = heightCm,
                    weightKg = weightKg,
                    onboardingCompleted = true
                )
            )
            repository.savePreferences(
                UserPreferencesEntity(
                    userId = uid,
                    experienceLevel = experience,
                    fitnessPreferencesCsv = preferencesList.joinToString(","),
                    fitnessGoalsCsv = goalsList.joinToString(","),
                    equipmentCategory = equipmentCategory,
                    equipmentItemsCsv = equipmentItems.joinToString(","),
                    availableDaysCsv = availableDays.joinToString(","),
                    preferredDurationMin = durationMin,
                    trainingSchedule = schedule,
                    themeMode = preferences.value?.themeMode ?: "DARK"
                )
            )
            if (loadDemoData) {
                repository.loadSampleDemoData(uid)
            }
            _statusMessage.value = "Your personalized FITPULSE AI workspace is ready!"
            onFinished()
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.logout()
            _activeWorkout.value = null
            _generatedWorkout.value = null
            onDone()
        }
    }

    fun deleteAccount(onDone: () -> Unit) {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            repository.deleteAccount(uid)
            _activeWorkout.value = null
            _generatedWorkout.value = null
            _statusMessage.value = "Account and all associated records deleted."
            onDone()
        }
    }

    // --- Active Workout & Readiness->BodyPart->Exercise Flow ---

    fun startWorkoutFromExercises(
        title: String,
        bodyParts: List<String>,
        readinessScore: Int,
        selectedExercises: List<RoutineExerciseItem>,
        routineId: String? = null
    ) {
        viewModelScope.launch {
            val existingSets = setLogs.value
            val sessions = selectedExercises.map { ex ->
                val prevSets = existingSets.filter { it.exerciseName.equals(ex.name, true) }.take(3)
                val prevBest = prevSets.maxByOrNull { it.weightKg * it.reps }?.let {
                    if (it.weightKg > 0) "Prev: ${it.reps} reps @ ${it.weightKg} kg" else "Prev: ${it.reps} reps"
                } ?: "No previous log"
                val defaultReps = ex.reps.filter { it.isDigit() || it == '-' }.substringBefore("-").toIntOrNull() ?: 10
                val defaultWeight = prevSets.firstOrNull()?.weightKg ?: 0.0
                ActiveExerciseSession(
                    exerciseId = ex.exerciseId,
                    name = ex.name,
                    targetMuscle = ex.targetMuscle,
                    instructions = ex.instructions.ifBlank { "Keep movement smooth and controlled." },
                    restSeconds = ex.restSeconds,
                    previousBest = prevBest,
                    sets = (1..ex.sets.coerceIn(1, 8)).map { setNum ->
                        ActiveSetRow(setNumber = setNum, reps = defaultReps, weightKg = defaultWeight)
                    }
                )
            }
            _lastCompletionSummary.value = null
            _activeWorkout.value = ActiveWorkoutState(
                routineId = routineId,
                title = title,
                bodyParts = bodyParts,
                readinessBefore = readinessScore,
                exercises = sessions,
                currentExerciseIndex = 0,
                startedAtMs = System.currentTimeMillis()
            )
        }
    }

    fun updateActiveSet(exerciseIdx: Int, setIdx: Int, reps: Int, weightKg: Double, completed: Boolean) {
        val state = _activeWorkout.value ?: return
        val updatedExercises = state.exercises.mapIndexed { eIdx, ex ->
            if (eIdx != exerciseIdx) ex else {
                ex.copy(sets = ex.sets.mapIndexed { sIdx, s ->
                    if (sIdx != setIdx) s else s.copy(reps = reps.coerceAtLeast(0), weightKg = weightKg.coerceAtLeast(0.0), completed = completed)
                })
            }
        }
        val triggerRest = completed && state.exercises.getOrNull(exerciseIdx)?.sets?.getOrNull(setIdx)?.completed == false
        val restSecs = if (triggerRest) state.exercises[exerciseIdx].restSeconds else state.restRemainingSeconds
        _activeWorkout.value = state.copy(exercises = updatedExercises, restRemainingSeconds = restSecs)
    }

    fun addSetToActiveExercise(exerciseIdx: Int) {
        val state = _activeWorkout.value ?: return
        val updated = state.exercises.mapIndexed { idx, ex ->
            if (idx != exerciseIdx) ex else {
                val last = ex.sets.lastOrNull()
                ex.copy(sets = ex.sets + ActiveSetRow(ex.sets.size + 1, last?.reps ?: 10, last?.weightKg ?: 0.0))
            }
        }
        _activeWorkout.value = state.copy(exercises = updated)
    }

    fun removeSetFromActiveExercise(exerciseIdx: Int, setIdx: Int) {
        val state = _activeWorkout.value ?: return
        val updated = state.exercises.mapIndexed { idx, ex ->
            if (idx != exerciseIdx || ex.sets.size <= 1) ex else {
                val filtered = ex.sets.filterIndexed { i, _ -> i != setIdx }
                    .mapIndexed { newIdx, s -> s.copy(setNumber = newIdx + 1) }
                ex.copy(sets = filtered)
            }
        }
        _activeWorkout.value = state.copy(exercises = updated)
    }

    fun selectActiveExercise(index: Int) {
        val state = _activeWorkout.value ?: return
        _activeWorkout.value = state.copy(currentExerciseIndex = index.coerceIn(0, (state.exercises.size - 1).coerceAtLeast(0)))
    }

    fun togglePauseActiveWorkout() {
        val state = _activeWorkout.value ?: return
        _activeWorkout.value = state.copy(isPaused = !state.isPaused)
    }

    fun adjustRestTimer(newSeconds: Int) {
        val state = _activeWorkout.value ?: return
        _activeWorkout.value = state.copy(restRemainingSeconds = newSeconds.coerceAtLeast(0))
    }

    fun updateActiveWorkoutNotes(notes: String) {
        val state = _activeWorkout.value ?: return
        _activeWorkout.value = state.copy(notes = notes)
    }

    fun finishActiveWorkout(onFinished: () -> Unit) {
        viewModelScope.launch {
            val state = _activeWorkout.value ?: return@launch
            val uid = activeUid.value ?: return@launch
            val logId = UUID.randomUUID().toString()
            val durationMin = (((System.currentTimeMillis() - state.startedAtMs) / 60_000L).toInt()).coerceAtLeast(1)

            val completedSets = mutableListOf<SetLogEntity>()
            var totalVol = 0.0
            var prs = 0
            val existingSets = setLogs.value

            state.exercises.forEach { ex ->
                val prevMax = existingSets.filter { it.exerciseName == ex.name }.maxOfOrNull { it.weightKg } ?: 0.0
                var brokePr = false
                ex.sets.filter { it.completed }.forEach { s ->
                    totalVol += if (s.weightKg > 0) s.weightKg * s.reps else s.reps * 10.0
                    if (s.weightKg > prevMax && prevMax > 0.0) brokePr = true
                    completedSets.add(
                        SetLogEntity(
                            userId = uid,
                            workoutLogId = logId,
                            exerciseId = ex.exerciseId,
                            exerciseName = ex.name,
                            setNumber = s.setNumber,
                            reps = s.reps,
                            weightKg = s.weightKg,
                            completed = true
                        )
                    )
                }
                if (brokePr) prs++
            }

            val log = WorkoutLogEntity(
                id = logId,
                userId = uid,
                routineId = state.routineId,
                title = state.title,
                bodyPartsCsv = state.bodyParts.joinToString(","),
                durationMinutes = durationMin,
                totalSets = completedSets.size,
                totalVolumeKg = totalVol,
                readinessBefore = state.readinessBefore,
                notes = state.notes,
                dateKey = DateUtils.todayKey()
            )
            repository.recordCompletedWorkout(log, completedSets)

            _lastCompletionSummary.value = WorkoutCompletionSummary(
                title = state.title,
                durationMinutes = durationMin,
                totalSets = completedSets.size,
                totalVolumeKg = totalVol,
                exercisesCompleted = state.exercises.count { ex -> ex.sets.any { it.completed } },
                prsCount = prs
            )
            _activeWorkout.value = null
            _statusMessage.value = "Workout logged & synced!"
            onFinished()
        }
    }

    fun cancelActiveWorkout() {
        _activeWorkout.value = null
    }

    // --- AI Workout Generator ---

    fun generateAiWorkout(input: WorkoutGenerationInput) {
        viewModelScope.launch {
            _isGeneratingWorkout.value = true
            val plan = repository.aiService.generateWorkout(input, exercises.value)
            _generatedWorkout.value = plan
            activeUid.value?.let { uid ->
                repository.saveAiRecommendation(
                    AiRecommendationEntity(
                        userId = uid,
                        category = "workout",
                        title = plan.title,
                        summary = "${plan.exercises.size} exercises • ${plan.estimatedDurationMin} min (${plan.sourceEngine})"
                    )
                )
            }
            _isGeneratingWorkout.value = false
        }
    }

    fun replaceGeneratedExercise(index: Int) {
        val plan = _generatedWorkout.value ?: return
        val current = plan.exercises.getOrNull(index) ?: return
        val currentNames = plan.exercises.map { it.name }.toSet()
        val replacement = exercises.value.firstOrNull {
            it.muscleGroup.equals(current.targetMuscle, true) && it.name !in currentNames
        } ?: exercises.value.firstOrNull { it.name !in currentNames } ?: return

        val updatedList = plan.exercises.toMutableList()
        updatedList[index] = current.copy(
            exerciseId = replacement.id,
            name = replacement.name,
            equipment = replacement.equipment,
            instructions = replacement.instructions,
            easierAlternative = replacement.easierAlternative,
            progressionSuggestion = replacement.progressionTip
        )
        _generatedWorkout.value = plan.copy(exercises = updatedList)
        _statusMessage.value = "Swapped to ${replacement.name}"
    }

    fun updateGeneratedExercise(index: Int, sets: Int, reps: String, restSec: Int) {
        val plan = _generatedWorkout.value ?: return
        val updated = plan.exercises.mapIndexed { idx, item ->
            if (idx != index) item else item.copy(sets = sets.coerceIn(1, 8), reps = reps, restSeconds = restSec.coerceIn(15, 240))
        }
        _generatedWorkout.value = plan.copy(exercises = updated)
    }

    fun saveGeneratedWorkout() {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            val plan = _generatedWorkout.value ?: return@launch
            val entity = WorkoutRoutineEntity(
                userId = uid,
                title = plan.title,
                description = plan.coachNotes,
                targetMusclesCsv = plan.targetMuscles.joinToString(","),
                difficulty = plan.difficulty,
                estimatedDurationMin = plan.estimatedDurationMin,
                isAiGenerated = true,
                exercisesJson = repository.serializeRoutineExercises(plan.exercises)
            )
            repository.saveRoutine(entity)
            _statusMessage.value = "Saved \"${plan.title}\" to your routines!"
        }
    }

    // --- Routines & Exercise Library CRUD ---

    fun saveRoutine(routine: WorkoutRoutineEntity) {
        viewModelScope.launch {
            repository.saveRoutine(routine)
            _statusMessage.value = "Routine saved."
        }
    }

    fun deleteRoutine(routine: WorkoutRoutineEntity) {
        viewModelScope.launch {
            repository.deleteRoutine(routine)
            _statusMessage.value = "Routine deleted."
        }
    }

    fun deleteWorkoutLog(log: WorkoutLogEntity) {
        viewModelScope.launch {
            repository.deleteWorkoutLog(log)
            _statusMessage.value = "Workout record deleted."
        }
    }

    fun saveCustomExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            repository.saveCustomExercise(exercise)
            _statusMessage.value = "Exercise saved to library."
        }
    }

    fun deleteCustomExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            repository.deleteCustomExercise(exercise)
            _statusMessage.value = "Custom exercise deleted."
        }
    }

    // --- GymGPT AI Coach ---

    fun sendChatMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            repository.saveChatMessage(ChatMessageEntity(userId = uid, role = "user", message = trimmed))
            _isChatTyping.value = true
            val allowContext = preferences.value?.allowAiContextSharing ?: true
            val (reply, engine) = repository.aiService.chatWithGymGpt(
                userMessage = trimmed,
                allowUserContext = allowContext,
                user = currentUser.value,
                prefs = preferences.value,
                recentWorkouts = workoutLogs.value,
                latestRecovery = recoveryLogs.value.firstOrNull()
            )
            repository.saveChatMessage(ChatMessageEntity(userId = uid, role = "assistant", message = reply, sourceEngine = engine))
            _isChatTyping.value = false
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            activeUid.value?.let { repository.clearChatHistory(it) }
            _statusMessage.value = "Chat history cleared."
        }
    }

    // --- Nutrition, Food Vision, Hydration ---

    fun logFoodEntry(entry: FoodLogEntity) {
        viewModelScope.launch {
            repository.saveFoodLog(entry)
            _statusMessage.value = "Logged ${entry.foodName}."
        }
    }

    fun deleteFoodEntry(entry: FoodLogEntity) {
        viewModelScope.launch {
            repository.deleteFoodLog(entry)
            _statusMessage.value = "Food entry removed."
        }
    }

    fun saveCustomFood(item: FoodItemEntity) {
        viewModelScope.launch {
            repository.saveCustomFood(item)
            _statusMessage.value = "Added ${item.name} to food database."
        }
    }

    fun deleteCustomFood(item: FoodItemEntity) {
        viewModelScope.launch {
            repository.deleteCustomFood(item)
            _statusMessage.value = "Deleted ${item.name}."
        }
    }

    fun analyzeFoodPhoto(bitmap: Bitmap) {
        viewModelScope.launch {
            _isAnalyzingFood.value = true
            _foodVisionStatus.value = null
            val res = repository.aiService.analyzeFoodImage(bitmap)
            res.onSuccess { list ->
                _foodVisionCandidates.value = list
                _foodVisionStatus.value = "AI identified ${list.size} item(s). Review and edit portions before saving."
            }.onFailure { err ->
                _foodVisionCandidates.value = emptyList()
                _foodVisionStatus.value = err.message ?: "Unable to analyze meal image automatically."
            }
            _isAnalyzingFood.value = false
        }
    }

    fun clearFoodVisionState() {
        _foodVisionCandidates.value = emptyList()
        _foodVisionStatus.value = null
    }

    fun logWater(amountMl: Int) {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            repository.logWater(uid, amountMl, selectedNutritionDate.value)
            _statusMessage.value = "+$amountMl ml water logged!"
        }
    }

    fun logDailySteps(steps: Int) {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            repository.logSteps(uid, steps, DateUtils.todayKey())
            _statusMessage.value = "Updated today's steps to $steps."
        }
    }

    // --- Recovery, Progress, Skill Tree, Calendar, Weekly Report ---

    fun submitRecoveryCheckIn(
        energy: Int,
        fatigue: Int,
        soreness: Int,
        sleepQuality: Int,
        sleepHours: Double,
        soreMuscles: List<String>,
        hasPainOrInjury: Boolean
    ) {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            val (score, advice) = HealthCalculators.evaluateReadiness(
                energy = energy,
                fatigue = fatigue,
                soreness = soreness,
                sleepQuality = sleepQuality,
                hasPainOrInjury = hasPainOrInjury
            )
            repository.saveRecoveryLog(
                RecoveryLogEntity(
                    userId = uid,
                    dateKey = DateUtils.todayKey(),
                    energyLevel = energy,
                    fatigueLevel = fatigue,
                    muscleSoreness = soreness,
                    sleepQuality = sleepQuality,
                    sleepHours = sleepHours,
                    soreMusclesCsv = soreMuscles.joinToString(","),
                    hasPainOrInjury = hasPainOrInjury,
                    readinessScore = score,
                    recommendation = advice
                )
            )
            _statusMessage.value = "Readiness check-in saved ($score/100)."
        }
    }

    fun saveBmiRecord(bmi: Double, weightKg: Double, note: String) {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            repository.saveProgressRecord(
                ProgressRecordEntity(
                    userId = uid,
                    recordType = "bmi",
                    label = "BMI Check",
                    numericValue = bmi,
                    secondaryValue = weightKg,
                    notes = note,
                    dateKey = DateUtils.todayKey()
                )
            )
            _statusMessage.value = "BMI record saved."
        }
    }

    fun saveFormCheckSession(exerciseName: String, repsOrSec: Int, isTimed: Boolean, note: String) {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            repository.saveProgressRecord(
                ProgressRecordEntity(
                    userId = uid,
                    recordType = "form_check",
                    label = exerciseName,
                    numericValue = repsOrSec.toDouble(),
                    notes = if (isTimed) "$repsOrSec sec hold • $note" else "$repsOrSec reps • $note",
                    dateKey = DateUtils.todayKey()
                )
            )
            _statusMessage.value = "Form check summary saved."
        }
    }

    fun toggleSkillNode(nodeId: String, title: String) {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            val existing = progressRecords.value.firstOrNull { it.recordType == "skill_node" && it.label == nodeId }
            if (existing != null) {
                repository.deleteProgressRecord(existing)
                _statusMessage.value = "Marked \"$title\" as in-progress."
            } else {
                repository.saveProgressRecord(
                    ProgressRecordEntity(
                        userId = uid,
                        recordType = "skill_node",
                        label = nodeId,
                        numericValue = 1.0,
                        notes = title,
                        dateKey = DateUtils.todayKey()
                    )
                )
                _statusMessage.value = "Milestone unlocked: $title!"
            }
        }
    }

    fun saveCalendarEntry(entry: WorkoutCalendarEntity) {
        viewModelScope.launch {
            repository.saveCalendarEntry(entry)
            _statusMessage.value = "Calendar updated."
        }
    }

    fun deleteCalendarEntry(entry: WorkoutCalendarEntity) {
        viewModelScope.launch {
            repository.deleteCalendarEntry(entry)
            _statusMessage.value = "Removed from calendar."
        }
    }

    fun generateAiCalendarRecommendations() {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            val prefDays = preferences.value?.availableDaysCsv?.split(",")?.filter { it.isNotBlank() }?.size ?: 3
            val dur = preferences.value?.preferredDurationMin ?: 45
            val reminder = notificationSettings.value?.workoutReminderTime ?: "18:00"
            val planLabels = listOf(
                0 to ("Upper Body Push & Pull" to "scheduled"),
                1 to ("Active Mobility & Rest" to "rest"),
                2 to ("Lower Body Strength" to "scheduled"),
                4 to ("Full Body Conditioning & Core" to "scheduled"),
                5 to ("Rest & Recovery Day" to "rest")
            )
            val existingKeys = calendarEntries.value.map { "${it.dateKey}_${it.title}" }.toSet()
            planLabels.take(prefDays + 2).forEach { (offset, pair) ->
                val dk = DateUtils.daysFromNowKey(offset)
                if ("${dk}_${pair.first}" !in existingKeys) {
                    repository.saveCalendarEntry(
                        WorkoutCalendarEntity(
                            userId = uid,
                            dateKey = dk,
                            title = pair.first,
                            entryType = pair.second,
                            durationMin = if (pair.second == "rest") 20 else dur,
                            reminderTime = if (pair.second == "rest") "" else reminder,
                            notes = "AI Schedule Recommendation"
                        )
                    )
                }
            }
            _statusMessage.value = "AI schedule recommendations added for the upcoming week!"
        }
    }

    fun refreshWeeklyReport() {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            _weeklyReport.value = repository.computeWeeklyReport(uid)
        }
    }

    // --- Profile & Settings Updates ---

    fun updateProfile(name: String, age: Int, heightCm: Double, weightKg: Double, biologicalSex: String) {
        viewModelScope.launch {
            val u = currentUser.value ?: return@launch
            repository.saveUser(u.copy(displayName = name, age = age, heightCm = heightCm, weightKg = weightKg, biologicalSex = biologicalSex))
            _statusMessage.value = "Profile updated."
        }
    }

    fun updatePreferences(transform: (UserPreferencesEntity) -> UserPreferencesEntity) {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            val current = preferences.value ?: UserPreferencesEntity(userId = uid)
            repository.savePreferences(transform(current))
        }
    }

    fun updateNotificationSettings(transform: (NotificationSettingEntity) -> NotificationSettingEntity) {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            val current = notificationSettings.value ?: NotificationSettingEntity(userId = uid)
            repository.saveNotificationSettings(transform(current))
            _statusMessage.value = "Notification preferences saved."
        }
    }

    fun updateGeminiApiKey(key: String) {
        viewModelScope.launch {
            repository.saveGeminiApiKey(key)
            _statusMessage.value = if (key.isBlank()) "Cleared Gemini API key (Offline Adaptive mode)." else "Gemini API key saved securely on device."
        }
    }

    fun loadDemoDataNow() {
        viewModelScope.launch {
            val uid = activeUid.value ?: return@launch
            repository.loadSampleDemoData(uid)
            _statusMessage.value = "Sample demo data loaded across Workouts, Nutrition, Recovery & Calendar."
        }
    }

    suspend fun exportDataJson(): String {
        val uid = activeUid.value ?: return "{}"
        return repository.exportUserDataJson(uid)
    }

    class Factory(private val repo: FitPulseRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FitPulseViewModel(repo) as T
        }
    }
}
