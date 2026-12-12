package com.fitpulse.ai.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

// 1. users
@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String = "",
    val age: Int = 0,
    val dateOfBirth: String = "",
    val biologicalSex: String = "Prefer not to say", // For BMR/pediatric BMI reference when provided
    val heightCm: Double = 0.0,
    val weightKg: Double = 0.0,
    val isEmailVerified: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val authProvider: String = "email", // email, google, guest
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 2. user_preferences
@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val userId: String,
    val experienceLevel: String = "Beginner", // Beginner, Intermediate, Advanced
    val fitnessPreferencesCsv: String = "",   // Gym training, Home training, Calisthenics, etc.
    val fitnessGoalsCsv: String = "",         // General fitness, Strength development, etc.
    val equipmentCategory: String = "Bodyweight only", // Full commercial gym, Local gym, Dumbbells, etc.
    val equipmentItemsCsv: String = "",       // Specific commercial/local gym machines + custom equipment
    val availableDaysCsv: String = "Mon,Wed,Fri",
    val preferredDurationMin: Int = 45,
    val trainingSchedule: String = "Evening", // Morning, Afternoon, Evening, Flexible
    val dailyWaterTargetMl: Int = 2500,
    val dailyCalorieTarget: Int = 0,          // 0 = auto/not set (never restrictive for minors)
    val dailyStepsGoal: Int = 8000,
    val allowAiContextSharing: Boolean = true,
    val allowCloudCameraUpload: Boolean = false,
    val themeMode: String = "DARK",           // DARK, LIGHT, SYSTEM
    val updatedAt: Long = System.currentTimeMillis()
)

// 3. workouts (Saved Workout Routines & AI-Generated Plans)
@Entity(tableName = "workouts")
data class WorkoutRoutineEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val title: String,
    val description: String = "",
    val targetMusclesCsv: String = "",
    val difficulty: String = "Intermediate",
    val estimatedDurationMin: Int = 40,
    val isAiGenerated: Boolean = false,
    val exercisesJson: String = "[]", // Serialized List<RoutineExerciseItem>
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class RoutineExerciseItem(
    val exerciseId: String,
    val name: String,
    val targetMuscle: String,
    val sets: Int = 3,
    val reps: String = "10-12",
    val restSeconds: Int = 60,
    val equipment: String = "Bodyweight",
    val instructions: String = "",
    val easierAlternative: String = "",
    val progressionSuggestion: String = ""
)

// 4. exercises (Built-in & Custom Exercise Library)
@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = "global", // "global" for built-in library, uid for custom exercises
    val name: String,
    val muscleGroup: String,       // Chest, Back, Shoulders, Arms, Legs, Core, Cardio, Mobility
    val secondaryMuscles: String = "",
    val equipment: String,         // Commercial Gym, Local Gym, Dumbbells, Resistance Bands, Pull-up Bar, Bodyweight
    val specificMachine: String = "",
    val difficulty: String = "Beginner", // Beginner, Intermediate, Advanced
    val instructions: String,
    val easierAlternative: String = "",
    val progressionTip: String = "",
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// 5. workout_logs (Completed Workout Sessions)
@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val routineId: String? = null,
    val title: String,
    val bodyPartsCsv: String = "",
    val durationMinutes: Int,
    val totalSets: Int,
    val totalVolumeKg: Double,
    val readinessBefore: Int = 7,
    val notes: String = "",
    val dateKey: String, // yyyy-MM-dd
    val completedAt: Long = System.currentTimeMillis()
)

// 6. set_logs (Individual Set Performance Records)
@Entity(tableName = "set_logs")
data class SetLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val workoutLogId: String,
    val exerciseId: String,
    val exerciseName: String,
    val setNumber: Int,
    val reps: Int,
    val weightKg: Double,
    val durationSeconds: Int = 0,
    val completed: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

// 7. food_items (Searchable Global + Pakistani + Custom Food DB)
@Entity(tableName = "food_items")
data class FoodItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = "global",
    val name: String,
    val brand: String = "",
    val category: String, // Fruits, Vegetables, Grains, Dairy, Meat and alternatives, Legumes, Nuts and seeds, Beverages, Prepared meals
    val servingSize: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val isRegionalPakistani: Boolean = false,
    val isEstimate: Boolean = true,
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// 8. food_logs (Daily Diary Food Entries)
@Entity(tableName = "food_logs")
data class FoodLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val dateKey: String, // yyyy-MM-dd
    val mealType: String, // Breakfast, Lunch, Dinner, Snacks
    val foodName: String,
    val servingDescription: String,
    val servingsMultiplier: Double = 1.0,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val source: String = "database", // database, ai_vision, custom, manual
    val isEstimate: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

// 9. meals (Saved Custom Meal Combos)
@Entity(tableName = "meals")
data class MealEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val name: String,
    val mealType: String,
    val itemsJson: String = "[]",
    val totalCalories: Int,
    val totalProteinG: Double,
    val totalCarbsG: Double,
    val totalFatG: Double,
    val createdAt: Long = System.currentTimeMillis()
)

// 10. nutrition_records (Daily Aggregated Nutrition & Hydration Snapshot)
@Entity(tableName = "nutrition_records")
data class NutritionRecordEntity(
    @PrimaryKey val id: String, // "${userId}_${dateKey}"
    val userId: String,
    val dateKey: String,
    val totalCalories: Int = 0,
    val totalProteinG: Double = 0.0,
    val totalCarbsG: Double = 0.0,
    val totalFatG: Double = 0.0,
    val totalFiberG: Double = 0.0,
    val waterMl: Int = 0,
    val stepsCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

// 11. recovery_logs (Daily Readiness, Fatigue, Soreness & Sleep)
@Entity(tableName = "recovery_logs")
data class RecoveryLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val dateKey: String,
    val energyLevel: Int,        // 1..10
    val fatigueLevel: Int,       // 1..10 (higher = more fatigued)
    val muscleSoreness: Int,     // 1..10
    val sleepQuality: Int,       // 1..10
    val sleepHours: Double = 7.5,
    val soreMusclesCsv: String = "",
    val hasPainOrInjury: Boolean = false,
    val readinessScore: Int,     // 0..100 computed
    val recommendation: String,
    val createdAt: Long = System.currentTimeMillis()
)

// 12. progress_records (BMI History, Skill Tree Milestones, Form Sessions, Body Metrics)
@Entity(tableName = "progress_records")
data class ProgressRecordEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val recordType: String, // "bmi", "skill_node", "form_check", "body_weight"
    val label: String,
    val numericValue: Double,
    val secondaryValue: Double = 0.0,
    val notes: String = "",
    val dateKey: String,
    val createdAt: Long = System.currentTimeMillis()
)

// 13. habits (Hydration Entries & Daily Consistency Habits)
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val habitType: String, // "water", "steps", "mobility", "sleep"
    val amount: Int,
    val unit: String,      // "ml", "steps", "min"
    val dateKey: String,
    val createdAt: Long = System.currentTimeMillis()
)

// 14. achievements
@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String, // "${userId}_${code}"
    val userId: String,
    val code: String,
    val title: String,
    val description: String,
    val category: String,
    val targetValue: Int,
    val currentValue: Int,
    val isUnlocked: Boolean = false,
    val unlockedAt: Long? = null
)

// 15. workout_calendar
@Entity(tableName = "workout_calendar")
data class WorkoutCalendarEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val dateKey: String, // yyyy-MM-dd
    val title: String,
    val entryType: String, // "scheduled", "completed", "rest"
    val routineId: String? = null,
    val durationMin: Int = 45,
    val reminderTime: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

// 16. ai_recommendations
@Entity(tableName = "ai_recommendations")
data class AiRecommendationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val category: String, // "workout", "recovery", "weekly_report", "schedule"
    val title: String,
    val summary: String,
    val payloadJson: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

// 17. chat_history (GymGPT Conversation History)
@Entity(tableName = "chat_history")
data class ChatMessageEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val role: String, // "user", "assistant"
    val message: String,
    val sourceEngine: String = "local", // "gemini", "local"
    val createdAt: Long = System.currentTimeMillis()
)

// 18. notification_settings
@Entity(tableName = "notification_settings")
data class NotificationSettingEntity(
    @PrimaryKey val userId: String,
    val workoutRemindersEnabled: Boolean = true,
    val workoutReminderTime: String = "18:00",
    val hydrationRemindersEnabled: Boolean = true,
    val hydrationIntervalHours: Int = 2,
    val recoveryCheckInReminder: Boolean = true,
    val weeklyReportNotification: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
