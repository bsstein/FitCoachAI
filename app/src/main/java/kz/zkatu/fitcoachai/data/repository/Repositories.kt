package kz.zkatu.fitcoachai.data.repository

import androidx.room.withTransaction
import kz.zkatu.fitcoachai.data.local.AppDatabase
import kz.zkatu.fitcoachai.data.local.entity.BodyMetricEntity
import kz.zkatu.fitcoachai.data.local.entity.ExerciseEntity
import kz.zkatu.fitcoachai.data.local.entity.ProgramExerciseEntity
import kz.zkatu.fitcoachai.data.local.entity.UserEntity
import kz.zkatu.fitcoachai.data.local.entity.WorkoutEntity
import kz.zkatu.fitcoachai.data.local.entity.WorkoutProgramEntity
import kz.zkatu.fitcoachai.data.local.entity.WorkoutSetEntity
import kz.zkatu.fitcoachai.domain.FitnessCalculators
import kotlinx.coroutines.flow.Flow

class UserRepository(private val database: AppDatabase) {
    fun observeUser(): Flow<UserEntity?> = database.userDao().observeUser()

    suspend fun saveProfile(user: UserEntity): Long = database.withTransaction {
        val dailyKcal = FitnessCalculators.calculateDailyCalories(user.gender, user.age, user.heightCm, user.weightKg, user.activityLevel, user.goalType)
        val saved = user.copy(dailyKcal = dailyKcal)
        val id = if (saved.id == 0L) database.userDao().insert(saved) else {
            database.userDao().update(saved)
            saved.id
        }
        if (user.id == 0L) database.bodyMetricDao().insert(BodyMetricEntity(dateTimestamp = System.currentTimeMillis(), weightKg = user.weightKg))
        id
    }
}

class ExerciseRepository(private val database: AppDatabase) {
    fun observeExercises(query: String = "", muscleGroup: String = "", equipment: String = ""): Flow<List<ExerciseEntity>> =
        database.exerciseDao().observeFiltered(query, muscleGroup, equipment)

    suspend fun getExercise(id: Long) = database.exerciseDao().getById(id)
    suspend fun getAllExercises(): List<ExerciseEntity> = database.exerciseDao().getAll()
    suspend fun addCustomExercise(exercise: ExerciseEntity): Long = database.exerciseDao().insert(exercise.copy(id = 0, isCustom = true))
}

class WorkoutProgramRepository(private val database: AppDatabase) {
    fun observePrograms(): Flow<List<WorkoutProgramEntity>> = database.workoutProgramDao().observeAll()
    fun observeDay(programId: Long, dayNumber: Int): Flow<List<ProgramExerciseEntity>> = database.programExerciseDao().observeForDay(programId, dayNumber)

    suspend fun saveProgram(program: WorkoutProgramEntity, exercises: List<ProgramExerciseEntity>): Long = database.withTransaction {
        val programId = if (program.id == 0L) database.workoutProgramDao().insert(program) else {
            database.workoutProgramDao().update(program)
            database.programExerciseDao().deleteForProgram(program.id)
            program.id
        }
        database.programExerciseDao().insertAll(exercises.map { it.copy(id = 0, programId = programId) })
        programId
    }
}

data class WorkoutDraft(
    val programId: Long? = null,
    val startedAt: Long,
    val durationSec: Long,
    val notes: String = "",
    val sets: List<PendingWorkoutSet>
)

data class PendingWorkoutSet(
    val exerciseId: Long,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val rpe: Int = 8,
    val isAiCounted: Boolean = false
)

class WorkoutRepository(private val database: AppDatabase) {
    fun observeHistory(): Flow<List<WorkoutEntity>> = database.workoutDao().observeHistory()
    fun observeSets(workoutId: Long): Flow<List<WorkoutSetEntity>> = database.workoutSetDao().observeForWorkout(workoutId)
    suspend fun getMusclesTrainedSince(timestamp: Long): Set<String> = database.workoutSetDao().getMuscleGroupsTrainedSince(timestamp).toSet()

    suspend fun saveWorkout(draft: WorkoutDraft): Long {
        require(draft.durationSec >= 0) { "Длительность не может быть отрицательной" }
        require(draft.sets.all { it.weightKg > 0 && it.reps > 0 && it.rpe in 1..10 }) { "Заполните корректный вес, повторы и RPE" }
        return database.withTransaction {
            val tonnage = FitnessCalculators.calculateTonnage(draft.sets.map { it.weightKg to it.reps })
            val workoutId = database.workoutDao().insert(WorkoutEntity(programId = draft.programId, dateTimestamp = draft.startedAt, durationSec = draft.durationSec, totalTonnage = tonnage, notes = draft.notes))
            database.workoutSetDao().insertAll(draft.sets.map {
                WorkoutSetEntity(workoutId = workoutId, exerciseId = it.exerciseId, setNumber = it.setNumber, weightKg = it.weightKg, reps = it.reps, rpe = it.rpe, isAiCounted = it.isAiCounted)
            })
            updateAchievements()
            workoutId
        }
    }

    private suspend fun updateAchievements() {
        val now = System.currentTimeMillis()
        if (database.workoutDao().count() >= 1) database.achievementDao().unlock("FIRST_WORKOUT", now)
        if (database.workoutDao().totalTonnage() >= 10_000.0) database.achievementDao().unlock("TONNAGE_10K", now)
    }
}

class BodyMetricRepository(private val database: AppDatabase) {
    fun observeMetrics(): Flow<List<BodyMetricEntity>> = database.bodyMetricDao().observeAll()
    suspend fun record(metric: BodyMetricEntity): Long = database.bodyMetricDao().insert(metric.copy(id = 0))
}

class AchievementRepository(private val database: AppDatabase) {
    fun observeAchievements() = database.achievementDao().observeAll()
}
