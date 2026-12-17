package com.fitpulse.ai.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fitpulse.ai.ai.GeminiAiService
import com.fitpulse.ai.data.firebase.AuthResult
import com.fitpulse.ai.data.firebase.FirebaseService
import com.fitpulse.ai.data.local.FitPulseDatabase
import com.fitpulse.ai.data.local.SeedData
import com.fitpulse.ai.data.model.*
import com.fitpulse.ai.domain.DateUtils
import com.fitpulse.ai.domain.HealthCalculators
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

private val Context.sessionDataStore by preferencesDataStore(name = "fitpulse_session")

data class WeeklyReportData(
    val completedWorkouts: Int,
    val totalMinutes: Int,
    val totalVolumeKg: Double,
    val averageReadiness: Int?,
    val averageDailyCalories: Int,
    val averageWaterMl: Int,
    val consistencyPercent: Int,
    val unlockedAchievementsCount: Int,
    val topImprovementArea: String,
    val suggestedUpcomingActivities: List<String>
)

class FitPulseRepository(
    private val context: Context,
    val database: FitPulseDatabase,
    val firebase: FirebaseService,
    val aiService: GeminiAiService
) {
    private val dao = database.dao()
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val gson = Gson()

    private val KEY_ACTIVE_UID = stringPreferencesKey("active_uid")
    private val KEY_GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")

    val activeUidFlow: Flow<String?> = context.sessionDataStore.data.map { it[KEY_ACTIVE_UID] }

    suspend fun initializeSeedDataAndKeys() {
        // Always upsert global exercises so newly added muscle groups (Biceps, Triceps, Forearms) apply on existing installs.
        dao.insertExercises(SeedData.defaultExercises())
        if (dao.countGlobalFoodItems() == 0) {
            dao.insertFoodItems(SeedData.defaultFoodItems())
        }
        val savedKey = context.sessionDataStore.data.first()[KEY_GEMINI_API_KEY]
        if (!savedKey.isNullOrBlank()) {
            aiService.runtimeApiKey = savedKey
        }
    }

    suspend fun saveGeminiApiKey(key: String) {
        aiService.runtimeApiKey = key.trim()
        context.sessionDataStore.edit { it[KEY_GEMINI_API_KEY] = key.trim() }
    }

    suspend fun setActiveUid(uid: String?) {
        context.sessionDataStore.edit { prefs ->
            if (uid == null) prefs.remove(KEY_ACTIVE_UID) else prefs[KEY_ACTIVE_UID] = uid
        }
    }

    // --- Authentication & Session ---

    suspend fun registerUser(name: String, email: String, password: String): AuthResult {
        val result = firebase.signUpWithEmail(name, email, password)
        if (result is AuthResult.Success) {
            ensureUserRecords(result)
            setActiveUid(result.uid)
        }
        return result
    }

    suspend fun loginUser(email: String, password: String): AuthResult {
        val result = firebase.loginWithEmail(email, password)
        if (result is AuthResult.Success) {
            ensureUserRecords(result)
            setActiveUid(result.uid)
        }
        return result
    }

    suspend fun loginWithGoogle(activityContext: Context): AuthResult {
        val result = firebase.signInWithGoogle(activityContext)
        if (result is AuthResult.Success) {
            ensureUserRecords(result)
            setActiveUid(result.uid)
        }
        return result
    }

    suspend fun signInAsDemoGuest(): UserEntity {
        val uid = "guest_demo_user"
        val existing = dao.getUser(uid)
        val user = existing ?: UserEntity(
            uid = uid,
            email = "guest@fitpulse.ai",
            displayName = "FitPulse Guest",
            age = 24,
            heightCm = 175.0,
            weightKg = 72.0,
            isEmailVerified = true,
            onboardingCompleted = false,
            authProvider = "guest"
        )
        dao.upsertUser(user)
        if (dao.getPreferences(uid) == null) {
            dao.upsertPreferences(UserPreferencesEntity(userId = uid))
            dao.upsertNotificationSettings(NotificationSettingEntity(userId = uid))
            ensureDefaultAchievements(uid)
        }
        setActiveUid(uid)
        return user
    }

    private suspend fun ensureUserRecords(auth: AuthResult.Success) {
        val existing = dao.getUser(auth.uid)
        val user = existing?.copy(
            email = auth.email,
            displayName = existing.displayName.ifBlank { auth.displayName },
            photoUrl = auth.photoUrl.ifBlank { existing.photoUrl },
            isEmailVerified = auth.isEmailVerified || existing.isEmailVerified,
            updatedAt = System.currentTimeMillis()
        ) ?: UserEntity(
            uid = auth.uid,
            email = auth.email,
            displayName = auth.displayName,
            photoUrl = auth.photoUrl,
            isEmailVerified = auth.isEmailVerified,
            onboardingCompleted = false,
            authProvider = auth.provider
        )
        dao.upsertUser(user)
        firebase.syncDocument(auth.uid, null, auth.uid, user)

        if (dao.getPreferences(auth.uid) == null) {
            val prefs = UserPreferencesEntity(userId = auth.uid)
            dao.upsertPreferences(prefs)
            firebase.syncDocument(auth.uid, "user_preferences", "default", prefs)
        }
        if (dao.observeNotificationSettings(auth.uid).first() == null) {
            val notif = NotificationSettingEntity(userId = auth.uid)
            dao.upsertNotificationSettings(notif)
            firebase.syncDocument(auth.uid, "notification_settings", "default", notif)
        }
        ensureDefaultAchievements(auth.uid)
    }

    suspend fun logout() {
        firebase.signOut()
        setActiveUid(null)
    }

    suspend fun deleteAccount(uid: String) {
        firebase.deleteFirebaseAccount()
        dao.wipePrefs(uid)
        dao.wipeRoutines(uid)
        dao.wipeCustomExercises(uid)
        dao.wipeWorkoutLogs(uid)
        dao.wipeSetLogs(uid)
        dao.wipeCustomFoods(uid)
        dao.wipeFoodLogs(uid)
        dao.wipeMeals(uid)
        dao.wipeNutritionRecords(uid)
        dao.wipeRecoveryLogs(uid)
        dao.wipeProgressRecords(uid)
        dao.wipeHabits(uid)
        dao.wipeAchievements(uid)
        dao.wipeCalendar(uid)
        dao.wipeAiRecs(uid)
        dao.clearChatHistory(uid)
        dao.wipeNotificationSettings(uid)
        dao.deleteUser(uid)
        setActiveUid(null)
    }

    // --- Profile & Preferences ---

    fun observeUser(uid: String) = dao.observeUser(uid)
    fun observePreferences(uid: String) = dao.observePreferences(uid)
    fun observeNotificationSettings(uid: String) = dao.observeNotificationSettings(uid)

    suspend fun saveUser(user: UserEntity) {
        val updated = user.copy(updatedAt = System.currentTimeMillis())
        dao.upsertUser(updated)
        firebase.syncDocument(updated.uid, null, updated.uid, updated)
    }

    suspend fun savePreferences(prefs: UserPreferencesEntity) {
        val updated = prefs.copy(updatedAt = System.currentTimeMillis())
        dao.upsertPreferences(updated)
        firebase.syncDocument(updated.userId, "user_preferences", "default", updated)
    }

    suspend fun saveNotificationSettings(settings: NotificationSettingEntity) {
        val updated = settings.copy(updatedAt = System.currentTimeMillis())
        dao.upsertNotificationSettings(updated)
        firebase.syncDocument(updated.userId, "notification_settings", "default", updated)
    }

    // --- Routines & Exercises CRUD ---

    fun observeRoutines(uid: String) = dao.observeRoutines(uid)
    fun observeExercises(uid: String) = dao.observeExercises(uid)
    fun observeWorkoutLogs(uid: String) = dao.observeWorkoutLogs(uid)
    fun observeSetLogs(uid: String) = dao.observeSetLogs(uid)

    fun parseRoutineExercises(json: String): List<RoutineExerciseItem> {
        return try {
            val type = object : TypeToken<List<RoutineExerciseItem>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeRoutineExercises(items: List<RoutineExerciseItem>): String = gson.toJson(items)

    suspend fun saveRoutine(routine: WorkoutRoutineEntity) {
        val updated = routine.copy(updatedAt = System.currentTimeMillis())
        dao.upsertRoutine(updated)
        firebase.syncDocument(updated.userId, "workouts", updated.id, updated)
    }

    suspend fun deleteRoutine(routine: WorkoutRoutineEntity) {
        dao.deleteRoutine(routine)
        firebase.deleteDocument(routine.userId, "workouts", routine.id)
    }

    suspend fun saveCustomExercise(exercise: ExerciseEntity) {
        dao.upsertExercise(exercise)
        if (exercise.userId != "global") {
            firebase.syncDocument(exercise.userId, "exercises", exercise.id, exercise)
        }
    }

    suspend fun deleteCustomExercise(exercise: ExerciseEntity) {
        dao.deleteExercise(exercise)
        if (exercise.userId != "global") {
            firebase.deleteDocument(exercise.userId, "exercises", exercise.id)
        }
    }

    suspend fun recordCompletedWorkout(
        log: WorkoutLogEntity,
        sets: List<SetLogEntity>
    ) {
        // Save all records locally first so the UI responds immediately.
        dao.upsertWorkoutLog(log)
        if (sets.isNotEmpty()) {
            dao.insertSetLogs(sets)
        }
        // Automatically mark completed in Workout Calendar
        val calEntry = WorkoutCalendarEntity(
            userId = log.userId,
            dateKey = log.dateKey,
            title = log.title,
            entryType = "completed",
            routineId = log.routineId,
            durationMin = log.durationMinutes,
            notes = "${log.totalSets} sets • ${log.totalVolumeKg.toInt()} kg volume"
        )
        dao.upsertCalendarEntry(calEntry)

        // Sync to Firestore & refresh achievements in the background (never block Save Workout).
        syncScope.launch {
            firebase.syncDocument(log.userId, "workout_logs", log.id, log)
            sets.forEach { set ->
                launch { firebase.syncDocument(log.userId, "set_logs", set.id, set) }
            }
            firebase.syncDocument(log.userId, "workout_calendar", calEntry.id, calEntry)
            evaluateAchievements(log.userId)
        }
    }

    suspend fun deleteWorkoutLog(log: WorkoutLogEntity) {
        dao.deleteWorkoutLog(log)
        firebase.deleteDocument(log.userId, "workout_logs", log.id)
    }

    suspend fun deleteSetLog(setLog: SetLogEntity) {
        dao.deleteSetLog(setLog)
        firebase.deleteDocument(setLog.userId, "set_logs", setLog.id)
    }

    // --- Nutrition, Food Database & Hydration ---

    fun observeFoodItems(uid: String) = dao.observeFoodItems(uid)
    fun observeAllFoodLogs(uid: String) = dao.observeAllFoodLogs(uid)
    fun observeFoodLogsByDate(uid: String, dateKey: String) = dao.observeFoodLogsByDate(uid, dateKey)
    fun observeMeals(uid: String) = dao.observeMeals(uid)
    fun observeNutritionRecords(uid: String) = dao.observeNutritionRecords(uid)
    fun observeHabits(uid: String) = dao.observeHabits(uid)

    suspend fun saveCustomFood(item: FoodItemEntity) {
        dao.upsertFoodItem(item)
        if (item.userId != "global") {
            firebase.syncDocument(item.userId, "food_items", item.id, item)
        }
    }

    suspend fun deleteCustomFood(item: FoodItemEntity) {
        dao.deleteFoodItem(item)
        if (item.userId != "global") {
            firebase.deleteDocument(item.userId, "food_items", item.id)
        }
    }

    suspend fun saveFoodLog(entry: FoodLogEntity) {
        dao.upsertFoodLog(entry)
        firebase.syncDocument(entry.userId, "food_logs", entry.id, entry)
        recomputeDailyNutrition(entry.userId, entry.dateKey)
    }

    suspend fun deleteFoodLog(entry: FoodLogEntity) {
        dao.deleteFoodLog(entry)
        firebase.deleteDocument(entry.userId, "food_logs", entry.id)
        recomputeDailyNutrition(entry.userId, entry.dateKey)
    }

    suspend fun logWater(uid: String, amountMl: Int, dateKey: String = DateUtils.todayKey()) {
        val habit = HabitEntity(
            userId = uid,
            habitType = "water",
            amount = amountMl,
            unit = "ml",
            dateKey = dateKey
        )
        dao.upsertHabit(habit)
        firebase.syncDocument(uid, "habits", habit.id, habit)
        recomputeDailyNutrition(uid, dateKey)
        evaluateAchievements(uid)
    }

    suspend fun logSteps(uid: String, steps: Int, dateKey: String = DateUtils.todayKey()) {
        val id = "${uid}_${dateKey}"
        val existing = dao.getNutritionRecord(id) ?: NutritionRecordEntity(id = id, userId = uid, dateKey = dateKey)
        val updated = existing.copy(stepsCount = steps.coerceAtLeast(0), updatedAt = System.currentTimeMillis())
        dao.upsertNutritionRecord(updated)
        firebase.syncDocument(uid, "nutrition_records", id, updated)
    }

    private suspend fun recomputeDailyNutrition(uid: String, dateKey: String) {
        val logs = dao.observeFoodLogsByDate(uid, dateKey).first()
        val habits = dao.observeHabits(uid).first().filter { it.habitType == "water" && it.dateKey == dateKey }
        val id = "${uid}_${dateKey}"
        val existing = dao.getNutritionRecord(id)
        val record = NutritionRecordEntity(
            id = id,
            userId = uid,
            dateKey = dateKey,
            totalCalories = logs.sumOf { it.calories },
            totalProteinG = logs.sumOf { it.proteinG },
            totalCarbsG = logs.sumOf { it.carbsG },
            totalFatG = logs.sumOf { it.fatG },
            totalFiberG = logs.sumOf { it.fiberG },
            waterMl = habits.sumOf { it.amount },
            stepsCount = existing?.stepsCount ?: 0,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertNutritionRecord(record)
        firebase.syncDocument(uid, "nutrition_records", id, record)
    }

    // --- Recovery, Progress, Skill Tree, Calendar, Chat ---

    fun observeRecoveryLogs(uid: String) = dao.observeRecoveryLogs(uid)
    fun observeProgressRecords(uid: String) = dao.observeProgressRecords(uid)
    fun observeAchievements(uid: String) = dao.observeAchievements(uid)
    fun observeCalendarEntries(uid: String) = dao.observeCalendarEntries(uid)
    fun observeAiRecommendations(uid: String) = dao.observeAiRecommendations(uid)
    fun observeChatHistory(uid: String) = dao.observeChatHistory(uid)

    suspend fun saveRecoveryLog(log: RecoveryLogEntity) {
        dao.upsertRecoveryLog(log)
        firebase.syncDocument(log.userId, "recovery_logs", log.id, log)
        evaluateAchievements(log.userId)
    }

    suspend fun saveProgressRecord(record: ProgressRecordEntity) {
        dao.upsertProgressRecord(record)
        firebase.syncDocument(record.userId, "progress_records", record.id, record)
        evaluateAchievements(record.userId)
    }

    suspend fun deleteProgressRecord(record: ProgressRecordEntity) {
        dao.deleteProgressRecord(record)
        firebase.deleteDocument(record.userId, "progress_records", record.id)
    }

    suspend fun saveCalendarEntry(entry: WorkoutCalendarEntity) {
        dao.upsertCalendarEntry(entry)
        firebase.syncDocument(entry.userId, "workout_calendar", entry.id, entry)
        evaluateAchievements(entry.userId)
    }

    suspend fun deleteCalendarEntry(entry: WorkoutCalendarEntity) {
        dao.deleteCalendarEntry(entry)
        firebase.deleteDocument(entry.userId, "workout_calendar", entry.id)
    }

    suspend fun saveAiRecommendation(rec: AiRecommendationEntity) {
        dao.upsertAiRecommendation(rec)
        firebase.syncDocument(rec.userId, "ai_recommendations", rec.id, rec)
    }

    suspend fun saveChatMessage(msg: ChatMessageEntity) {
        dao.upsertChatMessage(msg)
        firebase.syncDocument(msg.userId, "chat_history", msg.id, msg)
    }

    suspend fun clearChatHistory(uid: String) {
        dao.clearChatHistory(uid)
    }

    // --- Achievements Engine (Computed from Real Stored Records) ---

    suspend fun ensureDefaultAchievements(uid: String) {
        evaluateAchievements(uid)
    }

    suspend fun evaluateAchievements(uid: String) {
        val workouts = dao.observeWorkoutLogs(uid).first()
        val sets = dao.observeSetLogs(uid).first()
        val recovery = dao.observeRecoveryLogs(uid).first()
        val calendar = dao.observeCalendarEntries(uid).first()
        val progress = dao.observeProgressRecords(uid).first()
        val habits = dao.observeHabits(uid).first()
        val existingMap = dao.observeAchievements(uid).first().associateBy { it.code }

        val uniqueWorkoutDays = workouts.map { it.dateKey }.distinct().size
        val skillNodesUnlocked = progress.count { it.recordType == "skill_node" }
        val restDaysPlanned = calendar.count { it.entryType == "rest" }
        val hydrationDays = habits.filter { it.habitType == "water" }
            .groupBy { it.dateKey }
            .count { (_, list) -> list.sumOf { it.amount } >= 1500 }
        val prExercisesCount = sets.filter { it.weightKg > 0 }.map { it.exerciseName }.distinct().size
        val weeklyGoalCount = workouts.count { it.dateKey >= DateUtils.daysAgoKey(6) }

        fun build(code: String, title: String, desc: String, cat: String, target: Int, current: Int): AchievementEntity {
            val prev = existingMap[code]
            val unlocked = current >= target || (prev?.isUnlocked == true)
            return AchievementEntity(
                id = "${uid}_$code",
                userId = uid,
                code = code,
                title = title,
                description = desc,
                category = cat,
                targetValue = target,
                currentValue = current.coerceAtMost(target),
                isUnlocked = unlocked,
                unlockedAt = if (unlocked) (prev?.unlockedAt ?: System.currentTimeMillis()) else null
            )
        }

        val updated = listOf(
            build("first_workout", "First Pulse", "Complete your very first tracked workout.", "Milestones", 1, workouts.size),
            build("five_workouts", "Momentum Builder", "Complete 5 total workouts.", "Milestones", 5, workouts.size),
            build("twenty_workouts", "Iron Consistency", "Complete 20 total workouts.", "Milestones", 20, workouts.size),
            build("three_day_habit", "Steady Rhythm", "Train on 3 distinct days.", "Consistency", 3, uniqueWorkoutDays),
            build("weekly_goal", "Weekly Champion", "Complete 3 sustainable workouts in the last 7 days.", "Weekly Goals", 3, weeklyGoalCount),
            build("skill_unlock", "Skill Explorer", "Unlock 3 progression nodes in the Skill Tree.", "Progression", 3, skillNodesUnlocked),
            build("recovery_aware", "Smart Recovery", "Log 3 daily readiness check-ins.", "Recovery", 3, recovery.size),
            build("rest_respect", "Rest Day Advocate", "Schedule a dedicated recovery / rest day.", "Recovery", 1, restDaysPlanned),
            build("hydration_habit", "Hydration Streak", "Log ≥1.5L of water on 3 separate days.", "Activity", 3, hydrationDays),
            build("pr_tracker", "Strength Recorder", "Record weighted strength sets across 3 exercises.", "Personal Records", 3, prExercisesCount)
        )
        dao.upsertAchievements(updated)
        syncScope.launch {
            updated.forEach { ach ->
                launch { firebase.syncDocument(uid, "achievements", ach.code, ach) }
            }
        }
    }

    // --- Real Data Weekly Report ---

    suspend fun computeWeeklyReport(uid: String): WeeklyReportData {
        val cutoff = DateUtils.daysAgoKey(6)
        val workouts = dao.observeWorkoutLogs(uid).first().filter { it.dateKey >= cutoff }
        val recovery = dao.observeRecoveryLogs(uid).first().filter { it.dateKey >= cutoff }
        val nutrition = dao.observeNutritionRecords(uid).first().filter { it.dateKey >= cutoff }
        val achievements = dao.observeAchievements(uid).first()
        val prefs = dao.getPreferences(uid)

        val targetDays = prefs?.availableDaysCsv?.split(",")?.count { it.isNotBlank() }?.coerceIn(1, 7) ?: 3
        val uniqueDays = workouts.map { it.dateKey }.distinct().size
        val consistencyPct = ((uniqueDays.toDouble() / targetDays) * 100).toInt().coerceIn(0, 100)
        val avgReadiness = if (recovery.isNotEmpty()) recovery.map { it.readinessScore }.average().toInt() else null
        val avgCalories = if (nutrition.any { it.totalCalories > 0 }) {
            nutrition.filter { it.totalCalories > 0 }.map { it.totalCalories }.average().toInt()
        } else 0
        val avgWater = if (nutrition.any { it.waterMl > 0 }) {
            nutrition.filter { it.waterMl > 0 }.map { it.waterMl }.average().toInt()
        } else 0

        val improvementArea = when {
            workouts.isEmpty() -> "No workouts recorded this week yet—start with a short 20-minute session to build momentum."
            recovery.isEmpty() -> "Log a quick daily readiness check-in so FitPulse AI can tailor intensity to your energy and soreness."
            avgReadiness != null && avgReadiness < 55 -> "Average readiness is below 55—prioritize sleep, hydration, and light mobility before pushing volume."
            avgWater in 1..1500 -> "Daily logged hydration is averaging ${avgWater} ml—consider enabling hydration reminders."
            consistencyPct < 70 -> "Aim to lock in $targetDays scheduled workouts on your Calendar to hit your weekly consistency target."
            else -> "Strong balance across training and recovery! Consider adding 1–2 reps or a small load step on your main lifts."
        }

        val suggestions = buildList {
            if (workouts.size < targetDays) add("Schedule ${targetDays - workouts.size} more structured session(s) in Workout Calendar.")
            if (recovery.size < 3) add("Complete a 30-second Daily Readiness Check-In before your next session.")
            add("Run an AI Form Checker set on Squats or Push-ups to verify controlled tempo.")
            add("Include 1 dedicated mobility or active recovery day to stay consistent long-term.")
        }

        return WeeklyReportData(
            completedWorkouts = workouts.size,
            totalMinutes = workouts.sumOf { it.durationMinutes },
            totalVolumeKg = workouts.sumOf { it.totalVolumeKg },
            averageReadiness = avgReadiness,
            averageDailyCalories = avgCalories,
            averageWaterMl = avgWater,
            consistencyPercent = consistencyPct,
            unlockedAchievementsCount = achievements.count { it.isUnlocked },
            topImprovementArea = improvementArea,
            suggestedUpcomingActivities = suggestions
        )
    }

    /**
     * Clearly-labeled Optional Demo Data Loader so users can explore populated analytics/charts if desired.
     */
    suspend fun loadSampleDemoData(uid: String) {
        val routines = listOf(
            WorkoutRoutineEntity(
                userId = uid,
                title = "Upper Body Strength Foundation [Demo]",
                description = "Balanced chest, back, and shoulder compound workout.",
                targetMusclesCsv = "Chest,Back,Shoulders,Biceps,Triceps",
                difficulty = "Intermediate",
                estimatedDurationMin = 42,
                isAiGenerated = true,
                exercisesJson = serializeRoutineExercises(
                    listOf(
                        RoutineExerciseItem("ex_pushup", "Standard Push-Up", "Chest", 3, "12-15", 60, "Bodyweight"),
                        RoutineExerciseItem("ex_db_row", "Single-Arm Dumbbell Row", "Back", 3, "10-12", 60, "Dumbbells"),
                        RoutineExerciseItem("ex_db_ohp", "Seated Dumbbell Shoulder Press", "Shoulders", 3, "10", 75, "Dumbbells"),
                        RoutineExerciseItem("ex_db_curl", "Alternating Dumbbell Bicep Curl", "Biceps", 3, "12", 45, "Dumbbells")
                    )
                )
            ),
            WorkoutRoutineEntity(
                userId = uid,
                title = "Lower Body & Core Stability [Demo]",
                description = "Controlled lower-body strength plus trunk stability.",
                targetMusclesCsv = "Legs,Core",
                difficulty = "Beginner",
                estimatedDurationMin = 35,
                isAiGenerated = false,
                exercisesJson = serializeRoutineExercises(
                    listOf(
                        RoutineExerciseItem("ex_goblet_squat", "Dumbbell Goblet Squat", "Legs", 3, "12", 75, "Dumbbells"),
                        RoutineExerciseItem("ex_lunges", "Forward / Reverse Lunges", "Legs", 3, "10/leg", 60, "Bodyweight"),
                        RoutineExerciseItem("ex_plank", "Forearm Plank", "Core", 3, "45 sec", 45, "Bodyweight")
                    )
                )
            )
        )
        routines.forEach { saveRoutine(it) }

        // 4 historical workout logs over past 7 days
        val sampleLogs = listOf(
            Triple(5, "Upper Body Strength [Demo]", 2450.0),
            Triple(3, "Lower Body & Core [Demo]", 3120.0),
            Triple(1, "Full Body Conditioning [Demo]", 2780.0)
        )
        sampleLogs.forEachIndexed { idx, (daysAgo, title, vol) ->
            val logId = UUID.randomUUID().toString()
            val dateKey = DateUtils.daysAgoKey(daysAgo)
            val log = WorkoutLogEntity(
                id = logId,
                userId = uid,
                title = title,
                bodyPartsCsv = if (idx == 0) "Chest,Back" else "Legs,Core",
                durationMinutes = 35 + idx * 6,
                totalSets = 12,
                totalVolumeKg = vol,
                readinessBefore = 78 + idx * 4,
                notes = "Sample demo workout record",
                dateKey = dateKey,
                completedAt = System.currentTimeMillis() - daysAgo * 86_400_000L
            )
            val sets = listOf(
                SetLogEntity(userId = uid, workoutLogId = logId, exerciseId = "ex_db_incline", exerciseName = "Incline Dumbbell Press", setNumber = 1, reps = 10, weightKg = 20.0 + idx * 2.5, createdAt = log.completedAt),
                SetLogEntity(userId = uid, workoutLogId = logId, exerciseId = "ex_goblet_squat", exerciseName = "Dumbbell Goblet Squat", setNumber = 1, reps = 12, weightKg = 24.0 + idx * 2.0, createdAt = log.completedAt)
            )
            recordCompletedWorkout(log, sets)
        }

        // Sample recovery check-ins
        listOf(4 to 74, 2 to 82, 0 to 85).forEach { (daysAgo, _) ->
            val (score, rec) = HealthCalculators.evaluateReadiness(8, 3, 3, 8, false)
            saveRecoveryLog(
                RecoveryLogEntity(
                    userId = uid,
                    dateKey = DateUtils.daysAgoKey(daysAgo),
                    energyLevel = 8,
                    fatigueLevel = 3,
                    muscleSoreness = 3,
                    sleepQuality = 8,
                    sleepHours = 7.8,
                    readinessScore = score,
                    recommendation = rec
                )
            )
        }

        // Sample Pakistani balanced meal diary for today
        val today = DateUtils.todayKey()
        saveFoodLog(FoodLogEntity(userId = uid, dateKey = today, mealType = "Breakfast", foodName = "2-Egg Desi Omelette + Whole Wheat Roti [Demo]", servingDescription = "1 omelette + 1 roti", calories = 380, proteinG = 19.0, carbsG = 38.0, fatG = 17.0, fiberG = 5.4, source = "database"))
        saveFoodLog(FoodLogEntity(userId = uid, dateKey = today, mealType = "Lunch", foodName = "Tarka Daal Masoor + Steamed Basmati Rice [Demo]", servingDescription = "1 bowl + 1 cup", calories = 420, proteinG = 16.3, carbsG = 72.5, fatG = 6.5, fiberG = 7.3, source = "database"))
        logWater(uid, 1250, today)

        // Upcoming calendar schedule
        saveCalendarEntry(WorkoutCalendarEntity(userId = uid, dateKey = DateUtils.daysFromNowKey(1), title = "Push & Core Session [Demo]", entryType = "scheduled", durationMin = 40, reminderTime = "18:00"))
        saveCalendarEntry(WorkoutCalendarEntity(userId = uid, dateKey = DateUtils.daysFromNowKey(2), title = "Active Recovery & Mobility [Demo]", entryType = "rest", durationMin = 20))
    }

    suspend fun exportUserDataJson(uid: String): String {
        val bundle = mapOf(
            "exportedAt" to DateUtils.todayDisplay(),
            "user" to dao.getUser(uid),
            "preferences" to dao.getPreferences(uid),
            "routines" to dao.observeRoutines(uid).first(),
            "workoutLogs" to dao.observeWorkoutLogs(uid).first(),
            "setLogs" to dao.observeSetLogs(uid).first(),
            "foodLogs" to dao.observeAllFoodLogs(uid).first(),
            "nutritionRecords" to dao.observeNutritionRecords(uid).first(),
            "recoveryLogs" to dao.observeRecoveryLogs(uid).first(),
            "progressRecords" to dao.observeProgressRecords(uid).first(),
            "calendar" to dao.observeCalendarEntries(uid).first(),
            "achievements" to dao.observeAchievements(uid).first()
        )
        return gson.toJson(bundle)
    }
}