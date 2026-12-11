package kz.zkatu.fitcoachai.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kz.zkatu.fitcoachai.data.local.entity.AchievementEntity
import kz.zkatu.fitcoachai.data.local.entity.BodyMetricEntity
import kz.zkatu.fitcoachai.data.local.entity.ExerciseEntity
import kz.zkatu.fitcoachai.data.local.entity.ProgramExerciseEntity
import kz.zkatu.fitcoachai.data.local.entity.UserEntity
import kz.zkatu.fitcoachai.data.local.entity.WorkoutEntity
import kz.zkatu.fitcoachai.data.local.entity.WorkoutProgramEntity
import kz.zkatu.fitcoachai.data.local.entity.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY id LIMIT 1") fun observeUser(): Flow<UserEntity?>
    @Query("SELECT * FROM users ORDER BY id LIMIT 1") suspend fun getUser(): UserEntity?
    @Insert suspend fun insert(user: UserEntity): Long
    @Update suspend fun update(user: UserEntity)
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE (:query = '' OR name LIKE '%' || :query || '%') AND (:muscleGroup = '' OR muscleGroup = :muscleGroup) AND (:equipment = '' OR equipment = :equipment) ORDER BY isCustom, name")
    fun observeFiltered(query: String = "", muscleGroup: String = "", equipment: String = ""): Flow<List<ExerciseEntity>>
    @Query("SELECT * FROM exercises WHERE id = :id") suspend fun getById(id: Long): ExerciseEntity?
    @Query("SELECT * FROM exercises ORDER BY name") suspend fun getAll(): List<ExerciseEntity>
    @Insert suspend fun insert(exercise: ExerciseEntity): Long
    @Insert suspend fun insertAll(exercises: List<ExerciseEntity>): List<Long>
    @Update suspend fun update(exercise: ExerciseEntity)
}

@Dao
interface WorkoutProgramDao {
    @Query("SELECT * FROM workout_programs ORDER BY isCustom, title") fun observeAll(): Flow<List<WorkoutProgramEntity>>
    @Query("SELECT * FROM workout_programs WHERE id = :id") suspend fun getById(id: Long): WorkoutProgramEntity?
    @Insert suspend fun insert(program: WorkoutProgramEntity): Long
    @Insert suspend fun insertAll(programs: List<WorkoutProgramEntity>): List<Long>
    @Update suspend fun update(program: WorkoutProgramEntity)
}

@Dao
interface ProgramExerciseDao {
    @Query("SELECT * FROM program_exercises WHERE programId = :programId AND dayNumber = :dayNumber ORDER BY orderIndex")
    fun observeForDay(programId: Long, dayNumber: Int): Flow<List<ProgramExerciseEntity>>
    @Query("SELECT * FROM program_exercises WHERE programId = :programId ORDER BY dayNumber, orderIndex")
    suspend fun getForProgram(programId: Long): List<ProgramExerciseEntity>
    @Insert suspend fun insertAll(entries: List<ProgramExerciseEntity>)
    @Query("DELETE FROM program_exercises WHERE programId = :programId") suspend fun deleteForProgram(programId: Long)
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workouts ORDER BY dateTimestamp DESC") fun observeHistory(): Flow<List<WorkoutEntity>>
    @Query("SELECT * FROM workouts WHERE id = :id") suspend fun getById(id: Long): WorkoutEntity?
    @Insert suspend fun insert(workout: WorkoutEntity): Long
    @Query("SELECT COUNT(*) FROM workouts") suspend fun count(): Int
    @Query("SELECT COALESCE(SUM(totalTonnage), 0) FROM workouts") suspend fun totalTonnage(): Double
}

@Dao
interface WorkoutSetDao {
    @Query("SELECT * FROM workout_sets WHERE workoutId = :workoutId ORDER BY setNumber") fun observeForWorkout(workoutId: Long): Flow<List<WorkoutSetEntity>>
    @Query("SELECT * FROM workout_sets WHERE exerciseId = :exerciseId ORDER BY id DESC LIMIT :limit") suspend fun getRecentForExercise(exerciseId: Long, limit: Int): List<WorkoutSetEntity>
    @Query("SELECT DISTINCT e.muscleGroup FROM workout_sets ws JOIN workouts w ON w.id = ws.workoutId JOIN exercises e ON e.id = ws.exerciseId WHERE w.dateTimestamp >= :since") suspend fun getMuscleGroupsTrainedSince(since: Long): List<String>
    @Insert suspend fun insertAll(sets: List<WorkoutSetEntity>)
}

@Dao
interface BodyMetricDao {
    @Query("SELECT * FROM body_metrics ORDER BY dateTimestamp DESC") fun observeAll(): Flow<List<BodyMetricEntity>>
    @Insert suspend fun insert(metric: BodyMetricEntity): Long
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements ORDER BY id") fun observeAll(): Flow<List<AchievementEntity>>
    @Query("SELECT * FROM achievements WHERE code = :code") suspend fun getByCode(code: String): AchievementEntity?
    @Insert suspend fun insertAll(achievements: List<AchievementEntity>)
    @Query("UPDATE achievements SET isUnlocked = 1, unlockedTimestamp = :timestamp WHERE code = :code AND isUnlocked = 0") suspend fun unlock(code: String, timestamp: Long): Int
}
