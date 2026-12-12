package com.fitpulse.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.fitpulse.ai.data.model.*

@Database(
    entities = [
        UserEntity::class,
        UserPreferencesEntity::class,
        WorkoutRoutineEntity::class,
        ExerciseEntity::class,
        WorkoutLogEntity::class,
        SetLogEntity::class,
        FoodItemEntity::class,
        FoodLogEntity::class,
        MealEntity::class,
        NutritionRecordEntity::class,
        RecoveryLogEntity::class,
        ProgressRecordEntity::class,
        HabitEntity::class,
        AchievementEntity::class,
        WorkoutCalendarEntity::class,
        AiRecommendationEntity::class,
        ChatMessageEntity::class,
        NotificationSettingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FitPulseDatabase : RoomDatabase() {
    abstract fun dao(): FitPulseDao

    companion object {
        @Volatile
        private var INSTANCE: FitPulseDatabase? = null

        fun getInstance(context: Context): FitPulseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FitPulseDatabase::class.java,
                    "fitpulse_ai.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
