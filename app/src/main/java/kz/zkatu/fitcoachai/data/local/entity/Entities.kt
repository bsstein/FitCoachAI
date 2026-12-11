package kz.zkatu.fitcoachai.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val gender: String,
    val age: Int,
    val heightCm: Double,
    val weightKg: Double,
    val activityLevel: Double,
    val goalType: String,
    val dailyKcal: Int
)

@Entity(tableName = "exercises", indices = [Index("muscleGroup"), Index("name")])
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val description: String,
    val isCustom: Boolean = false,
    val aiSupported: Boolean = false
)

@Entity(tableName = "workout_programs")
data class WorkoutProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val difficulty: String,
    val isCustom: Boolean = false,
    val reminderDays: String = ""
)

@Entity(
    tableName = "program_exercises",
    foreignKeys = [
        ForeignKey(entity = WorkoutProgramEntity::class, parentColumns = ["id"], childColumns = ["programId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("programId"), Index("exerciseId")]
)
data class ProgramExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val exerciseId: Long,
    val dayNumber: Int,
    val orderIndex: Int,
    val targetSets: Int,
    val targetReps: Int
)

@Entity(
    tableName = "workouts",
    foreignKeys = [ForeignKey(entity = WorkoutProgramEntity::class, parentColumns = ["id"], childColumns = ["programId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("programId"), Index("dateTimestamp")]
)
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long? = null,
    val dateTimestamp: Long,
    val durationSec: Long,
    val totalTonnage: Double,
    val notes: String = ""
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(entity = WorkoutEntity::class, parentColumns = ["id"], childColumns = ["workoutId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ExerciseEntity::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("workoutId"), Index("exerciseId")]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val exerciseId: Long,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val rpe: Int = 8,
    val isAiCounted: Boolean = false
)

@Entity(tableName = "body_metrics", indices = [Index("dateTimestamp")])
data class BodyMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateTimestamp: Long,
    val weightKg: Double,
    val bodyFatPercent: Double? = null,
    val note: String = ""
)

@Entity(tableName = "achievements", indices = [Index(value = ["code"], unique = true)])
data class AchievementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val title: String,
    val description: String,
    val isUnlocked: Boolean = false,
    val unlockedTimestamp: Long? = null
)
