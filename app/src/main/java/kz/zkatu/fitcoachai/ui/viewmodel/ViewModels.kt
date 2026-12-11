package kz.zkatu.fitcoachai.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kz.zkatu.fitcoachai.FitCoachApplication
import kz.zkatu.fitcoachai.ai.PoseFrame
import kz.zkatu.fitcoachai.ai.BiomechanicsMode
import kz.zkatu.fitcoachai.ai.PoseLandmarkId
import kz.zkatu.fitcoachai.ai.PoseLandmarkPoint
import kz.zkatu.fitcoachai.ai.PoseRepetitionAnalyzer
import kz.zkatu.fitcoachai.data.preferences.ActiveProgramStore
import kz.zkatu.fitcoachai.data.local.entity.BodyMetricEntity
import kz.zkatu.fitcoachai.data.local.entity.AchievementEntity
import kz.zkatu.fitcoachai.data.local.entity.ExerciseEntity
import kz.zkatu.fitcoachai.data.local.entity.ProgramExerciseEntity
import kz.zkatu.fitcoachai.data.local.entity.UserEntity
import kz.zkatu.fitcoachai.data.local.entity.WorkoutProgramEntity
import kz.zkatu.fitcoachai.data.local.entity.WorkoutEntity
import kz.zkatu.fitcoachai.data.repository.AchievementRepository
import kz.zkatu.fitcoachai.data.repository.BodyMetricRepository
import kz.zkatu.fitcoachai.data.repository.ExerciseRepository
import kz.zkatu.fitcoachai.data.repository.PendingWorkoutSet
import kz.zkatu.fitcoachai.data.repository.UserRepository
import kz.zkatu.fitcoachai.data.repository.WorkoutDraft
import kz.zkatu.fitcoachai.data.repository.WorkoutProgramRepository
import kz.zkatu.fitcoachai.data.repository.WorkoutRepository
import kz.zkatu.fitcoachai.domain.AiWorkoutGenerator
import kz.zkatu.fitcoachai.domain.FitnessCalculators
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private fun Application.database() = (this as FitCoachApplication).database

data class OnboardingUiState(
    val isLoading: Boolean = true,
    val profileExists: Boolean = false,
    val name: String = "",
    val gender: String = "MALE",
    val age: String = "25",
    val heightCm: String = "175",
    val weightKg: String = "70",
    val activityLevel: Double = 1.55,
    val goalType: String = "MAINTAIN",
    val error: String? = null
)

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = UserRepository(application.database())
    private val mutableState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = mutableState

    init {
        viewModelScope.launch {
            repository.observeUser().collect { user ->
                mutableState.value = mutableState.value.copy(isLoading = false, profileExists = user != null)
            }
        }
    }

    fun update(transform: (OnboardingUiState) -> OnboardingUiState) { mutableState.value = transform(mutableState.value).copy(error = null) }

    fun save() = viewModelScope.launch {
        val state = mutableState.value
        val age = state.age.toIntOrNull()
        val height = state.heightCm.replace(',', '.').toDoubleOrNull()
        val weight = state.weightKg.replace(',', '.').toDoubleOrNull()
        if (state.name.isBlank() || age == null || age <= 0 || height == null || height <= 0 || weight == null || weight <= 0) {
            mutableState.value = state.copy(error = "Заполните имя и корректные параметры профиля")
            return@launch
        }
        repository.saveProfile(UserEntity(name = state.name.trim(), gender = state.gender, age = age, heightCm = height, weightKg = weight, activityLevel = state.activityLevel, goalType = state.goalType, dailyKcal = 0))
    }
}

data class HomeUiState(
    val user: UserEntity? = null,
    val workoutsCount: Int = 0,
    val latestTonnage: Double = 0.0,
    val activeProgram: WorkoutProgramEntity? = null,
    val activeDayNumber: Int = 1,
    val exerciseCount: Int = 0,
    val muscleGroups: List<String> = emptyList()
)
class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val database = application.database()
    private val users = UserRepository(database)
    private val workouts = WorkoutRepository(database)
    private val programs = WorkoutProgramRepository(database)
    private val activeProgram = ActiveProgramStore(application)

    init {
        // The database is pre-populated asynchronously, so persist the first real program once it exists.
        viewModelScope.launch {
            combine(programs.observePrograms(), activeProgram.selection) { list, selection -> list to selection }
                .collect { (list, selection) ->
                    if (list.isNotEmpty() && list.none { it.id == selection.programId }) {
                        activeProgram.setActive(list.first().id, 1)
                    }
                }
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        users.observeUser(), workouts.observeHistory(), programs.observePrograms(), activeProgram.selection
    ) { user, history, programList, selection ->
        val selected = programList.firstOrNull { it.id == selection.programId } ?: programList.firstOrNull()
        val entries = selected?.let { program ->
            database.programExerciseDao().getForProgram(program.id)
                .filter { it.dayNumber == selection.dayNumber }
                .sortedBy { it.orderIndex }
        }.orEmpty()
        val muscleGroups = entries.mapNotNull { database.exerciseDao().getById(it.exerciseId)?.muscleGroup }
            .distinct()
        HomeUiState(
            user = user,
            workoutsCount = history.size,
            latestTonnage = history.firstOrNull()?.totalTonnage ?: 0.0,
            activeProgram = selected,
            activeDayNumber = selection.dayNumber,
            exerciseCount = entries.size,
            muscleGroups = muscleGroups
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}

data class ExercisesUiState(val query: String = "", val group: String = "", val equipment: String = "", val exercises: List<ExerciseEntity> = emptyList())
class ExercisesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ExerciseRepository(application.database())
    private val filter = MutableStateFlow(Triple("", "", ""))
    val uiState: StateFlow<ExercisesUiState> = filter.flatMapLatest { (query, group, equipment) ->
        repository.observeExercises(query, group, equipment)
    }.combine(filter) { exercises, values -> ExercisesUiState(values.first, values.second, values.third, exercises) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExercisesUiState())
    fun setQuery(query: String) { filter.value = filter.value.copy(first = query) }
    fun setGroup(group: String) { filter.value = filter.value.copy(second = group) }
    fun setEquipment(equipment: String) { filter.value = filter.value.copy(third = equipment) }
    fun addCustom(name: String, group: String, equipment: String, description: String) = viewModelScope.launch {
        if (name.isNotBlank()) repository.addCustomExercise(ExerciseEntity(name = name.trim(), muscleGroup = group, equipment = equipment, description = description))
    }
}

data class ExerciseDetailUiState(val exercise: ExerciseEntity? = null, val oneRepMax: Double = 0.0, val progress: List<Double> = emptyList())
class ExerciseDetailViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ExerciseRepository(application.database())
    private val mutableState = MutableStateFlow(ExerciseDetailUiState())
    val uiState: StateFlow<ExerciseDetailUiState> = mutableState
    fun load(id: Long) = viewModelScope.launch {
        mutableState.value = ExerciseDetailUiState(exercise = repository.getExercise(id))
    }
}

data class ProgramsUiState(
    val programs: List<WorkoutProgramEntity> = emptyList(),
    val generatedPlan: AiWorkoutGenerator.GeneratedWorkout? = null,
    val user: UserEntity? = null,
    val activeProgramId: Long = 0L,
    val activeDayNumber: Int = 1
)
class ProgramsViewModel(application: Application) : AndroidViewModel(application) {
    private val database = application.database()
    private val repository = WorkoutProgramRepository(database)
    private val workouts = WorkoutRepository(database)
    private val users = UserRepository(database)
    private val activeProgram = ActiveProgramStore(application)
    private val mutableGenerated = MutableStateFlow<AiWorkoutGenerator.GeneratedWorkout?>(null)
    init {
        viewModelScope.launch {
            combine(repository.observePrograms(), activeProgram.selection) { list, selection -> list to selection }
                .collect { (list, selection) ->
                    if (list.isNotEmpty() && list.none { it.id == selection.programId }) {
                        activeProgram.setActive(list.first().id, 1)
                    }
                }
        }
    }
    val uiState: StateFlow<ProgramsUiState> = combine(repository.observePrograms(), mutableGenerated, users.observeUser(), activeProgram.selection) { programs, generated, user, selection ->
        ProgramsUiState(programs, generated, user, selection.programId, selection.dayNumber)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgramsUiState())
    fun makeActive(programId: Long) = viewModelScope.launch { activeProgram.setActive(programId, 1) }
    fun generatePlan(focus: String, equipment: Set<String>, exerciseCount: Int) = viewModelScope.launch {
        val catalog = database.exerciseDao().getAll()
        val user = database.userDao().getUser()
        val muscles = workouts.getMusclesTrainedSince(System.currentTimeMillis() - 48 * 60 * 60 * 1_000L)
        mutableGenerated.value = AiWorkoutGenerator().generate(AiWorkoutGenerator.Request(user?.goalType ?: "MAINTAIN", equipment, muscles, focus, exerciseCount), catalog)
    }
    fun startGenerated(onStarted: (Long) -> Unit) = viewModelScope.launch {
        val plan = mutableGenerated.value ?: return@launch
        val programId = repository.saveProgram(
            WorkoutProgramEntity(title = plan.title, description = plan.rationale, difficulty = "Персональная", isCustom = true),
            plan.exercises.mapIndexed { index, item -> ProgramExerciseEntity(programId = 0, exerciseId = item.exercise.id, dayNumber = 1, orderIndex = index, targetSets = item.targetSets, targetReps = item.targetReps) }
        )
        activeProgram.setActive(programId, 1)
        onStarted(programId)
    }
}

data class BuilderExercise(val exercise: ExerciseEntity, val sets: Int = 3, val reps: Int = 10)
data class ProgramBuilderUiState(val title: String = "", val description: String = "", val selectedDays: Set<Int> = setOf(1, 3, 5), val catalog: List<ExerciseEntity> = emptyList(), val selected: List<BuilderExercise> = emptyList(), val saved: Boolean = false)
class ProgramBuilderViewModel(application: Application) : AndroidViewModel(application) {
    private val database = application.database()
    private val repository = WorkoutProgramRepository(database)
    private val mutableState = MutableStateFlow(ProgramBuilderUiState())
    val uiState: StateFlow<ProgramBuilderUiState> = mutableState
    init { viewModelScope.launch { mutableState.value = mutableState.value.copy(catalog = database.exerciseDao().getAll()) } }
    fun update(transform: (ProgramBuilderUiState) -> ProgramBuilderUiState) { mutableState.value = transform(mutableState.value).copy(saved = false) }
    fun toggleExercise(exercise: ExerciseEntity) {
        val state = mutableState.value
        val selected = if (state.selected.any { it.exercise.id == exercise.id }) state.selected.filterNot { it.exercise.id == exercise.id } else state.selected + BuilderExercise(exercise)
        mutableState.value = state.copy(selected = selected)
    }
    fun save() = viewModelScope.launch {
        val state = mutableState.value
        if (state.title.isBlank() || state.selected.isEmpty()) return@launch
        val id = repository.saveProgram(WorkoutProgramEntity(title = state.title, description = state.description, difficulty = "Начальный", isCustom = true, reminderDays = state.selectedDays.sorted().joinToString(",")), state.selected.mapIndexed { index, item ->
            ProgramExerciseEntity(programId = 0, exerciseId = item.exercise.id, dayNumber = 1, orderIndex = index, targetSets = item.sets, targetReps = item.reps)
        })
        mutableState.value = state.copy(saved = id > 0)
    }
}

data class PlannedWorkoutExercise(val exercise: ExerciseEntity, val targetSets: Int, val targetReps: Int)
data class ActiveWorkoutUiState(
    val programId: Long? = null,
    val dayNumber: Int = 1,
    val plan: List<PlannedWorkoutExercise> = emptyList(),
    val currentExerciseIndex: Int = 0,
    val sets: List<PendingWorkoutSet> = emptyList(),
    val weight: String = "", val reps: String = "", val rpe: String = "8",
    val restSeconds: Int = 0, val restRunning: Boolean = false, val restFinished: Boolean = false, val restMessage: String? = null,
    val previousWorkoutHint: String = "Начните с комфортного веса и оцените RPE",
    val isAiCounted: Boolean = false, val error: String? = null, val isSaved: Boolean = false
) {
    val currentExercise: PlannedWorkoutExercise? get() = plan.getOrNull(currentExerciseIndex)
    val completedSets: Int get() = currentExercise?.let { item -> sets.count { it.exerciseId == item.exercise.id } } ?: 0
    val isCurrentComplete: Boolean get() = currentExercise?.let { completedSets >= it.targetSets } == true
}
class ActiveWorkoutViewModel(application: Application) : AndroidViewModel(application) {
    private val database = application.database()
    private val repository = WorkoutRepository(database)
    private val activeProgram = ActiveProgramStore(application)
    private val mutableState = MutableStateFlow(ActiveWorkoutUiState())
    val uiState: StateFlow<ActiveWorkoutUiState> = mutableState
    private var restJob: Job? = null
    private var restSession = 0
    private val startedAt = System.currentTimeMillis()
    fun loadPlan(programId: Long?, dayNumber: Int, fallbackExerciseId: Long) = viewModelScope.launch {
        val programEntries = programId?.let { database.programExerciseDao().getForProgram(it) }.orEmpty()
        val plan = programEntries.filter { it.dayNumber == dayNumber }.sortedBy { it.orderIndex }.mapNotNull { entry ->
            database.exerciseDao().getById(entry.exerciseId)?.let { exercise ->
                val defaults = defaultTargets(exercise)
                PlannedWorkoutExercise(exercise, entry.targetSets.takeIf { it > 0 } ?: defaults.first, entry.targetReps.takeIf { it > 0 } ?: defaults.second)
            }
        }.ifEmpty {
            database.exerciseDao().getById(fallbackExerciseId)?.let { exercise ->
                val defaults = defaultTargets(exercise)
                listOf(PlannedWorkoutExercise(exercise, defaults.first, defaults.second))
            }.orEmpty()
        }
        val first = plan.firstOrNull()
        mutableState.value = ActiveWorkoutUiState(programId = programId, dayNumber = dayNumber, plan = plan, reps = first?.targetReps?.toString().orEmpty(), previousWorkoutHint = first?.let { previousHint(it.exercise.id) } ?: "Начните с комфортного веса и оцените RPE")
    }
    fun update(transform: (ActiveWorkoutUiState) -> ActiveWorkoutUiState) { mutableState.value = transform(mutableState.value).copy(error = null, isSaved = false) }
    fun addSet() {
        val state = mutableState.value
        val current = state.currentExercise ?: run { mutableState.value = state.copy(error = "Не удалось загрузить упражнение"); return }
        val weight = state.weight.replace(',', '.').toDoubleOrNull()
        val reps = state.reps.toIntOrNull()
        val rpe = state.rpe.toIntOrNull()
        if (weight == null || weight <= 0 || reps == null || reps <= 0 || rpe == null || rpe !in 1..10) {
            mutableState.value = state.copy(error = "Введите вес и повторы больше нуля, RPE — от 1 до 10")
            return
        }
        val exerciseId = current.exercise.id
        mutableState.value = state.copy(sets = state.sets + PendingWorkoutSet(exerciseId, state.sets.count { it.exerciseId == exerciseId } + 1, weight, reps, rpe, state.isAiCounted), weight = "", reps = current.targetReps.toString(), isAiCounted = false, error = null)
    }
    fun nextExercise() = viewModelScope.launch {
        val state = mutableState.value
        if (!state.isCurrentComplete || state.currentExerciseIndex >= state.plan.lastIndex) return@launch
        val nextIndex = state.currentExerciseIndex + 1
        val next = state.plan[nextIndex]
        mutableState.value = state.copy(currentExerciseIndex = nextIndex, weight = "", reps = next.targetReps.toString(), rpe = "8", previousWorkoutHint = previousHint(next.exercise.id), isAiCounted = false, error = null, restMessage = null)
    }
    fun startRest(seconds: Int) {
        restJob?.cancel()
        val session = ++restSession
        mutableState.value = mutableState.value.copy(restSeconds = seconds.coerceAtLeast(0), restRunning = seconds > 0, restFinished = false, restMessage = null)
        restJob = viewModelScope.launch {
            while (isActive && session == restSession && mutableState.value.restSeconds > 0) {
                delay(1_000)
                if (!isActive || session != restSession) return@launch
                val current = mutableState.value
                if (current.restSeconds > 0) mutableState.value = current.copy(restSeconds = current.restSeconds - 1)
            }
            if (isActive && session == restSession && mutableState.value.restSeconds == 0) {
                mutableState.value = mutableState.value.copy(restRunning = false, restFinished = true, restMessage = "Время отдыха вышло — можно начинать следующий подход")
                restJob = null
            }
        }
    }
    fun pauseRest() { ++restSession; restJob?.cancel(); restJob = null; mutableState.value = mutableState.value.copy(restRunning = false) }
    fun addRest(seconds: Int = 15) { mutableState.value = mutableState.value.copy(restSeconds = (mutableState.value.restSeconds + seconds).coerceAtLeast(0), restFinished = false, restMessage = null) }
    fun resetRest() { ++restSession; restJob?.cancel(); restJob = null; mutableState.value = mutableState.value.copy(restSeconds = 0, restRunning = false, restFinished = false, restMessage = null) }
    fun applyAiRepetitions(repetitions: Int) {
        if (repetitions > 0) mutableState.value = mutableState.value.copy(reps = repetitions.toString(), isAiCounted = true, error = null)
    }
    fun save() = viewModelScope.launch {
        val state = mutableState.value
        if (state.sets.isEmpty()) { mutableState.value = state.copy(error = "Добавьте хотя бы один подход") ; return@launch }
        repository.saveWorkout(WorkoutDraft(programId = state.programId, startedAt = startedAt, durationSec = (System.currentTimeMillis() - startedAt) / 1_000, sets = state.sets))
        val savedProgramId = state.programId
        if (savedProgramId != null && activeProgram.selection.first().programId == savedProgramId) {
            val days = database.programExerciseDao().getForProgram(savedProgramId)
                .map { it.dayNumber }.filter { it > 0 }.distinct().sorted()
            val nextDay = days.firstOrNull { it > state.dayNumber } ?: days.firstOrNull() ?: 1
            activeProgram.setActive(savedProgramId, nextDay)
        }
        mutableState.value = state.copy(isSaved = true)
    }
    override fun onCleared() { restJob?.cancel(); super.onCleared() }

    private fun defaultTargets(exercise: ExerciseEntity): Pair<Int, Int> {
        val basic = listOf("жим", "присед", "тяга", "подтяг").any { exercise.name.contains(it, ignoreCase = true) }
        return 3 to if (basic) 10 else 12
    }
    private suspend fun previousHint(exerciseId: Long): String = database.workoutSetDao().getRecentForExercise(exerciseId, 1).firstOrNull()?.let {
        "Прошлый подход: ${it.weightKg} кг × ${it.reps}, RPE ${it.rpe}"
    } ?: "Начните с комфортного веса и оцените RPE"
}

data class AnalyticsUiState(val user: UserEntity? = null, val metrics: List<BodyMetricEntity> = emptyList(), val history: List<WorkoutEntity> = emptyList(), val achievements: List<AchievementEntity> = emptyList(), val workoutCount: Int = 0, val achievementCount: Int = 0, val bmi: Double = 0.0, val oneRepMax: Double = 0.0)
class AnalyticsViewModel(application: Application) : AndroidViewModel(application) {
    private val database = application.database()
    private val users = UserRepository(database)
    private val metrics = BodyMetricRepository(database)
    private val workouts = WorkoutRepository(database)
    private val achievements = AchievementRepository(database)
    private val mutableCalculator = MutableStateFlow(0.0 to 0.0)
    val uiState: StateFlow<AnalyticsUiState> = combine(users.observeUser(), metrics.observeMetrics(), workouts.observeHistory(), achievements.observeAchievements(), mutableCalculator) { user, metricList, history, awardList, calculation ->
        AnalyticsUiState(user, metricList, history, awardList, history.size, awardList.count { it.isUnlocked }, calculation.first, calculation.second)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState())
    fun calculate(weight: String, height: String, lifted: String, reps: String) {
        val bmi = FitnessCalculators.calculateBmi(weight.replace(',', '.').toDoubleOrNull() ?: 0.0, height.replace(',', '.').toDoubleOrNull() ?: 0.0)
        val max = FitnessCalculators.calculateOneRepMaxEpley(lifted.replace(',', '.').toDoubleOrNull() ?: 0.0, reps.toIntOrNull() ?: 0)
        mutableCalculator.value = bmi to max
    }
    fun recordWeight(value: Double) = viewModelScope.launch { if (value > 0) metrics.record(BodyMetricEntity(dateTimestamp = System.currentTimeMillis(), weightKg = value)) }
    fun updateProfile(name: String, gender: String, age: String, height: String, weight: String, activity: String, goal: String) = viewModelScope.launch {
        val current = currentUser ?: return@launch
        val parsedAge = age.toIntOrNull()
        val parsedHeight = height.replace(',', '.').toDoubleOrNull()
        val parsedWeight = weight.replace(',', '.').toDoubleOrNull()
        val parsedActivity = activity.toDoubleOrNull()
        if (name.isNotBlank() && parsedAge != null && parsedAge > 0 && parsedHeight != null && parsedHeight > 0 && parsedWeight != null && parsedWeight > 0 && parsedActivity != null) {
            users.saveProfile(current.copy(name = name.trim(), gender = gender, age = parsedAge, heightCm = parsedHeight, weightKg = parsedWeight, activityLevel = parsedActivity, goalType = goal))
        }
    }
    private val currentUser get() = uiState.value.user
}

data class AiPoseUiState(
    val reps: Int = 0,
    val feedback: String = "Наведите камеру на упражнение",
    val frame: PoseFrame? = null,
    val cameraError: String? = null,
    val exerciseName: String = "ИИ-тренер",
    val mode: BiomechanicsMode = BiomechanicsMode.KNEE_DOMINANT,
    val trackingReady: Boolean = false,
    val trackingHint: String = "Верните рабочие суставы в кадр",
    val exercises: List<ExerciseEntity> = emptyList(),
    val selectedExerciseId: Long = 0L,
    val currentAngle: Double? = null,
    val phaseLabel: String = "Исходное положение"
)
class AiPoseCoachViewModel(application: Application) : AndroidViewModel(application) {
    private val exercises = ExerciseRepository(application.database())
    private val mutableState = MutableStateFlow(AiPoseUiState())
    val uiState: StateFlow<AiPoseUiState> = mutableState
    private val analyzer = PoseRepetitionAnalyzer()
    private var referenceHipY: Float? = null
    private var referenceElbowY: Float? = null

    fun loadExercise(exerciseId: Long) = viewModelScope.launch {
        val catalog = exercises.getAllExercises()
        val exercise = if (exerciseId > 0) exercises.getExercise(exerciseId) else
            catalog.firstOrNull { it.name == "Приседания со штангой" } ?: catalog.firstOrNull()
        val mode = exercise?.name?.let(::modeForExercise) ?: BiomechanicsMode.KNEE_DOMINANT
        analyzer.reset()
        referenceHipY = null; referenceElbowY = null
        mutableState.value = mutableState.value.copy(
            reps = 0,
            feedback = "Расположитесь в кадре целиком",
            exerciseName = exercise?.name ?: "Упражнение не найдено",
            mode = mode,
            exercises = catalog,
            selectedExerciseId = exercise?.id ?: 0L
        )
    }

    fun selectExercise(exerciseId: Long) { loadExercise(exerciseId) }

    fun setMode(mode: BiomechanicsMode) {
        if (mode == mutableState.value.mode) return
        analyzer.reset()
        referenceHipY = null; referenceElbowY = null
        mutableState.value = mutableState.value.copy(reps = 0, mode = mode, feedback = "Режим изменён: ${mode.title}", currentAngle = null, phaseLabel = "Исходное положение")
    }

    fun onPoseFrame(frame: PoseFrame) {
        val result = analyze(frame.landmarks, frame.imageHeight.toFloat())
        mutableState.value = mutableState.value.copy(reps = analyzer.repCount, feedback = result.feedback, trackingReady = result.ready, trackingHint = result.hint, currentAngle = analyzer.currentAngle, phaseLabel = when (analyzer.phase) { PoseRepetitionAnalyzer.Phase.STANDING -> "Исходное положение"; PoseRepetitionAnalyzer.Phase.DESCENDING -> "Опускание"; PoseRepetitionAnalyzer.Phase.BOTTOM_REACHED -> "Нижняя точка" }, frame = frame, cameraError = null)
    }

    fun onCameraError(message: String) { mutableState.value = mutableState.value.copy(cameraError = message) }
    fun reset() {
        analyzer.reset()
        referenceHipY = null; referenceElbowY = null
        mutableState.value = mutableState.value.copy(reps = 0, feedback = "Счётчик сброшен", currentAngle = null, phaseLabel = "Исходное положение")
    }

    private data class AnalysisResult(val feedback: String, val ready: Boolean, val hint: String)

    private fun analyze(points: List<PoseLandmarkPoint>, frameHeight: Float): AnalysisResult {
        val mode = mutableState.value.mode
        val side = selectWorkingSide(points, mode) ?: run {
            val missing = missingWorkingJoints(points, mode)
            return AnalysisResult("Верните в кадр: $missing", false, "Верните в кадр: $missing")
        }
        val angle = when (mode) {
            BiomechanicsMode.KNEE_DOMINANT -> analyzer.calculateAngle(side.hip!!.x, side.hip.y, side.knee!!.x, side.knee.y, side.ankle!!.x, side.ankle.y)
            BiomechanicsMode.HIP_DOMINANT -> analyzer.calculateAngle(side.shoulder!!.x, side.shoulder.y, side.hip!!.x, side.hip.y, side.knee!!.x, side.knee.y)
            else -> analyzer.calculateAngle(side.shoulder!!.x, side.shoulder.y, side.elbow!!.x, side.elbow.y, side.wrist!!.x, side.wrist.y)
        }
        val check = validatePattern(mode, side, frameHeight)
        val feedback = analyzer.process(mode, angle, check.first, check.second)
        return AnalysisResult(feedback, true, "Рабочие суставы в кадре — можно начинать")
    }

    private data class WorkingSide(
        val shoulder: PoseLandmarkPoint?, val elbow: PoseLandmarkPoint?, val wrist: PoseLandmarkPoint?,
        val hip: PoseLandmarkPoint?, val knee: PoseLandmarkPoint?, val ankle: PoseLandmarkPoint?
    )

    /** Selects one side once per frame by total landmark likelihood; no second state-machine call is made. */
    private fun selectWorkingSide(points: List<PoseLandmarkPoint>, mode: BiomechanicsMode): WorkingSide? {
        val byType = points.associateBy { it.type }
        fun side(shoulderId: Int, elbowId: Int, wristId: Int, hipId: Int, kneeId: Int, ankleId: Int): Pair<Float, WorkingSide>? {
            val shoulder = byType[shoulderId]; val elbow = byType[elbowId]; val wrist = byType[wristId]
            val hip = byType[hipId]; val knee = byType[kneeId]; val ankle = byType[ankleId]
            val relevant = when (mode) {
                BiomechanicsMode.KNEE_DOMINANT -> listOf(hip, knee, ankle)
                BiomechanicsMode.HIP_DOMINANT -> listOf(shoulder, hip, knee)
                else -> listOf(shoulder, elbow, wrist)
            }
            if (relevant.any { it == null || it.confidence < MIN_CONFIDENCE }) return null
            return relevant.filterNotNull().sumOf { it.confidence.toDouble() }.toFloat() to WorkingSide(shoulder, elbow, wrist, hip, knee, ankle)
        }
        val left = side(PoseLandmarkId.LEFT_SHOULDER, PoseLandmarkId.LEFT_ELBOW, PoseLandmarkId.LEFT_WRIST, PoseLandmarkId.LEFT_HIP, PoseLandmarkId.LEFT_KNEE, PoseLandmarkId.LEFT_ANKLE)
        val right = side(PoseLandmarkId.RIGHT_SHOULDER, PoseLandmarkId.RIGHT_ELBOW, PoseLandmarkId.RIGHT_WRIST, PoseLandmarkId.RIGHT_HIP, PoseLandmarkId.RIGHT_KNEE, PoseLandmarkId.RIGHT_ANKLE)
        return listOfNotNull(left, right).maxByOrNull { it.first }?.second
    }

    private fun missingWorkingJoints(points: List<PoseLandmarkPoint>, mode: BiomechanicsMode): String {
        val byType = points.associateBy { it.type }
        val requirements = when (mode) {
            BiomechanicsMode.KNEE_DOMINANT -> listOf("таз" to PoseLandmarkId.LEFT_HIP, "колено" to PoseLandmarkId.LEFT_KNEE, "голеностоп" to PoseLandmarkId.LEFT_ANKLE)
            BiomechanicsMode.HIP_DOMINANT -> listOf("плечо" to PoseLandmarkId.LEFT_SHOULDER, "таз" to PoseLandmarkId.LEFT_HIP, "колено" to PoseLandmarkId.LEFT_KNEE)
            else -> listOf("плечо" to PoseLandmarkId.LEFT_SHOULDER, "локоть" to PoseLandmarkId.LEFT_ELBOW, "запястье" to PoseLandmarkId.LEFT_WRIST)
        }
        return requirements.filter { (_, leftId) -> byType[leftId]?.confidence ?: 0f < MIN_CONFIDENCE }
            .map { it.first }.joinToString(", ").ifBlank { "плечо, локоть и запястье" }
    }

    /** Supplemental joints guard against a squat being counted as a press, pull, or curl. */
    private fun validatePattern(mode: BiomechanicsMode, side: WorkingSide, frameHeight: Float): Pair<Boolean, String> {
        val shoulder = side.shoulder
        val hip = side.hip
        val wrist = side.wrist
        val torsoHeight = if (shoulder != null && hip != null) kotlin.math.abs(hip.y - shoulder.y).coerceAtLeast(1f) else 1f
        when (mode) {
            BiomechanicsMode.KNEE_DOMINANT -> {
                if (shoulder != null && hip != null && shoulder.y >= hip.y) return false to "Держите плечи выше таза"
                val previous = referenceHipY
                if (analyzer.phase == PoseRepetitionAnalyzer.Phase.STANDING) referenceHipY = hip?.y
                if (previous != null && hip != null && hip.y <= previous + torsoHeight * .04f && analyzer.phase != PoseRepetitionAnalyzer.Phase.STANDING) return false to "Опускайте таз вниз при приседании"
            }
            BiomechanicsMode.HIP_DOMINANT -> Unit
            BiomechanicsMode.HORIZONTAL_PUSH -> {
                if (shoulder != null && hip != null && kotlin.math.abs(shoulder.y - hip.y) >= kotlin.math.abs(shoulder.x - hip.x) * 1.4f) return false to "Примите упор лёжа"
            }
            BiomechanicsMode.VERTICAL_PUSH -> {
                if (wrist == null || shoulder == null || wrist.y >= shoulder.y) return false to "Поднимите кисти выше уровня плеч"
            }
            BiomechanicsMode.HORIZONTAL_PULL -> {
                if (wrist != null && shoulder != null && wrist.y < shoulder.y - .05f) return false to "Не поднимайте руки над головой"
            }
            BiomechanicsMode.VERTICAL_PULL -> {
                if (wrist == null || shoulder == null || wrist.y >= shoulder.y) return false to "Поднимите кисти выше плеч"
            }
            BiomechanicsMode.ISOLATION -> {
                val elbow = side.elbow
                if (elbow != null) {
                    if (analyzer.phase == PoseRepetitionAnalyzer.Phase.STANDING) referenceElbowY = elbow.y
                    if (referenceElbowY != null && kotlin.math.abs(elbow.y - referenceElbowY!!) >= frameHeight * .14f) return false to "Держите локоть и корпус неподвижно"
                }
            }
        }
        return true to ""
    }

    private fun modeForExercise(name: String): BiomechanicsMode {
        val normalized = name.lowercase()
        return when {
            normalized.contains("присед") || normalized.contains("выпад") || normalized.contains("жим ног") || normalized.contains("разгибан") -> BiomechanicsMode.KNEE_DOMINANT
            normalized.contains("станов") || normalized.contains("румын") || normalized.contains("наклон") || normalized.contains("гиперэкст") || normalized.contains("сгибан ног") -> BiomechanicsMode.HIP_DOMINANT
            (normalized.contains("отжим") && !normalized.contains("брусь")) || (normalized.contains("жим") && normalized.contains("лёж")) -> BiomechanicsMode.HORIZONTAL_PUSH
            normalized.contains("армей") || normalized.contains("жим гантелей сидя") || normalized.contains("махи") -> BiomechanicsMode.VERTICAL_PUSH
            normalized.contains("подтяг") || normalized.contains("верхн") -> BiomechanicsMode.VERTICAL_PULL
            normalized.contains("тяга") -> BiomechanicsMode.HORIZONTAL_PULL
            else -> BiomechanicsMode.ISOLATION
        }
    }

    private companion object {
        const val MIN_CONFIDENCE = 0.35f
    }
}
