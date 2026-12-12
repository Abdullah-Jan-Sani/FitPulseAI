package com.fitpulse.ai.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fitpulse.ai.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FitPulseDao {

    // 1. Users
    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    fun observeUser(uid: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    suspend fun getUser(uid: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Query("DELETE FROM users WHERE uid = :uid")
    suspend fun deleteUser(uid: String)

    // 2. Preferences
    @Query("SELECT * FROM user_preferences WHERE userId = :uid LIMIT 1")
    fun observePreferences(uid: String): Flow<UserPreferencesEntity?>

    @Query("SELECT * FROM user_preferences WHERE userId = :uid LIMIT 1")
    suspend fun getPreferences(uid: String): UserPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(prefs: UserPreferencesEntity)

    // 3. Workouts (Routines)
    @Query("SELECT * FROM workouts WHERE userId = :uid ORDER BY updatedAt DESC")
    fun observeRoutines(uid: String): Flow<List<WorkoutRoutineEntity>>

    @Query("SELECT * FROM workouts WHERE id = :id LIMIT 1")
    suspend fun getRoutineById(id: String): WorkoutRoutineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: WorkoutRoutineEntity)

    @Delete
    suspend fun deleteRoutine(routine: WorkoutRoutineEntity)

    // 4. Exercises
    @Query("SELECT * FROM exercises WHERE userId = 'global' OR userId = :uid ORDER BY isCustom DESC, name ASC")
    fun observeExercises(uid: String): Flow<List<ExerciseEntity>>

    @Query("SELECT COUNT(*) FROM exercises WHERE userId = 'global'")
    suspend fun countGlobalExercises(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercise(exercise: ExerciseEntity)

    @Delete
    suspend fun deleteExercise(exercise: ExerciseEntity)

    // 5. Workout Logs
    @Query("SELECT * FROM workout_logs WHERE userId = :uid ORDER BY completedAt DESC")
    fun observeWorkoutLogs(uid: String): Flow<List<WorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkoutLog(log: WorkoutLogEntity)

    @Delete
    suspend fun deleteWorkoutLog(log: WorkoutLogEntity)

    // 6. Set Logs
    @Query("SELECT * FROM set_logs WHERE userId = :uid ORDER BY createdAt DESC")
    fun observeSetLogs(uid: String): Flow<List<SetLogEntity>>

    @Query("SELECT * FROM set_logs WHERE userId = :uid AND exerciseName = :exerciseName ORDER BY createdAt DESC")
    suspend fun getSetLogsForExercise(uid: String, exerciseName: String): List<SetLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetLogs(sets: List<SetLogEntity>)

    @Delete
    suspend fun deleteSetLog(setLog: SetLogEntity)

    // 7. Food Items
    @Query("SELECT * FROM food_items WHERE userId = 'global' OR userId = :uid ORDER BY isCustom DESC, isRegionalPakistani DESC, name ASC")
    fun observeFoodItems(uid: String): Flow<List<FoodItemEntity>>

    @Query("SELECT COUNT(*) FROM food_items WHERE userId = 'global'")
    suspend fun countGlobalFoodItems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodItems(items: List<FoodItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFoodItem(item: FoodItemEntity)

    @Delete
    suspend fun deleteFoodItem(item: FoodItemEntity)

    // 8. Food Logs
    @Query("SELECT * FROM food_logs WHERE userId = :uid ORDER BY createdAt DESC")
    fun observeAllFoodLogs(uid: String): Flow<List<FoodLogEntity>>

    @Query("SELECT * FROM food_logs WHERE userId = :uid AND dateKey = :dateKey ORDER BY createdAt ASC")
    fun observeFoodLogsByDate(uid: String, dateKey: String): Flow<List<FoodLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFoodLog(log: FoodLogEntity)

    @Delete
    suspend fun deleteFoodLog(log: FoodLogEntity)

    // 9. Meals
    @Query("SELECT * FROM meals WHERE userId = :uid ORDER BY createdAt DESC")
    fun observeMeals(uid: String): Flow<List<MealEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeal(meal: MealEntity)

    @Delete
    suspend fun deleteMeal(meal: MealEntity)

    // 10. Nutrition Records
    @Query("SELECT * FROM nutrition_records WHERE userId = :uid ORDER BY dateKey DESC")
    fun observeNutritionRecords(uid: String): Flow<List<NutritionRecordEntity>>

    @Query("SELECT * FROM nutrition_records WHERE id = :id LIMIT 1")
    suspend fun getNutritionRecord(id: String): NutritionRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNutritionRecord(record: NutritionRecordEntity)

    // 11. Recovery Logs
    @Query("SELECT * FROM recovery_logs WHERE userId = :uid ORDER BY createdAt DESC")
    fun observeRecoveryLogs(uid: String): Flow<List<RecoveryLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecoveryLog(log: RecoveryLogEntity)

    @Delete
    suspend fun deleteRecoveryLog(log: RecoveryLogEntity)

    // 12. Progress Records
    @Query("SELECT * FROM progress_records WHERE userId = :uid ORDER BY createdAt DESC")
    fun observeProgressRecords(uid: String): Flow<List<ProgressRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgressRecord(record: ProgressRecordEntity)

    @Delete
    suspend fun deleteProgressRecord(record: ProgressRecordEntity)

    // 13. Habits (Hydration & Daily Habits)
    @Query("SELECT * FROM habits WHERE userId = :uid ORDER BY createdAt DESC")
    fun observeHabits(uid: String): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    // 14. Achievements
    @Query("SELECT * FROM achievements WHERE userId = :uid ORDER BY isUnlocked DESC, title ASC")
    fun observeAchievements(uid: String): Flow<List<AchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(items: List<AchievementEntity>)

    // 15. Workout Calendar
    @Query("SELECT * FROM workout_calendar WHERE userId = :uid ORDER BY dateKey ASC, createdAt ASC")
    fun observeCalendarEntries(uid: String): Flow<List<WorkoutCalendarEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarEntry(entry: WorkoutCalendarEntity)

    @Delete
    suspend fun deleteCalendarEntry(entry: WorkoutCalendarEntity)

    // 16. AI Recommendations
    @Query("SELECT * FROM ai_recommendations WHERE userId = :uid ORDER BY createdAt DESC")
    fun observeAiRecommendations(uid: String): Flow<List<AiRecommendationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiRecommendation(rec: AiRecommendationEntity)

    // 17. Chat History
    @Query("SELECT * FROM chat_history WHERE userId = :uid ORDER BY createdAt ASC")
    fun observeChatHistory(uid: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChatMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_history WHERE userId = :uid")
    suspend fun clearChatHistory(uid: String)

    // 18. Notification Settings
    @Query("SELECT * FROM notification_settings WHERE userId = :uid LIMIT 1")
    fun observeNotificationSettings(uid: String): Flow<NotificationSettingEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotificationSettings(settings: NotificationSettingEntity)

    // Full account wipe for Account Deletion
    @Query("DELETE FROM user_preferences WHERE userId = :uid") suspend fun wipePrefs(uid: String)
    @Query("DELETE FROM workouts WHERE userId = :uid") suspend fun wipeRoutines(uid: String)
    @Query("DELETE FROM exercises WHERE userId = :uid") suspend fun wipeCustomExercises(uid: String)
    @Query("DELETE FROM workout_logs WHERE userId = :uid") suspend fun wipeWorkoutLogs(uid: String)
    @Query("DELETE FROM set_logs WHERE userId = :uid") suspend fun wipeSetLogs(uid: String)
    @Query("DELETE FROM food_items WHERE userId = :uid") suspend fun wipeCustomFoods(uid: String)
    @Query("DELETE FROM food_logs WHERE userId = :uid") suspend fun wipeFoodLogs(uid: String)
    @Query("DELETE FROM meals WHERE userId = :uid") suspend fun wipeMeals(uid: String)
    @Query("DELETE FROM nutrition_records WHERE userId = :uid") suspend fun wipeNutritionRecords(uid: String)
    @Query("DELETE FROM recovery_logs WHERE userId = :uid") suspend fun wipeRecoveryLogs(uid: String)
    @Query("DELETE FROM progress_records WHERE userId = :uid") suspend fun wipeProgressRecords(uid: String)
    @Query("DELETE FROM habits WHERE userId = :uid") suspend fun wipeHabits(uid: String)
    @Query("DELETE FROM achievements WHERE userId = :uid") suspend fun wipeAchievements(uid: String)
    @Query("DELETE FROM workout_calendar WHERE userId = :uid") suspend fun wipeCalendar(uid: String)
    @Query("DELETE FROM ai_recommendations WHERE userId = :uid") suspend fun wipeAiRecs(uid: String)
    @Query("DELETE FROM notification_settings WHERE userId = :uid") suspend fun wipeNotificationSettings(uid: String)
}
