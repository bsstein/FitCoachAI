package kz.zkatu.fitcoachai.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kz.zkatu.fitcoachai.data.local.entity.ExerciseEntity
import kz.zkatu.fitcoachai.ai.PoseFrame
import kz.zkatu.fitcoachai.ai.PoseLandmarkPoint
import kz.zkatu.fitcoachai.ai.BiomechanicsMode
import kz.zkatu.fitcoachai.domain.FitnessCalculators
import kz.zkatu.fitcoachai.ui.ai.PoseCameraController
import kz.zkatu.fitcoachai.ui.theme.FitGreen
import kz.zkatu.fitcoachai.ui.theme.FitOrange
import kz.zkatu.fitcoachai.ui.theme.FitRed
import kz.zkatu.fitcoachai.ui.viewmodel.ActiveWorkoutViewModel
import kz.zkatu.fitcoachai.ui.viewmodel.AnalyticsViewModel
import kz.zkatu.fitcoachai.ui.viewmodel.ExerciseDetailViewModel
import kz.zkatu.fitcoachai.ui.viewmodel.ExercisesViewModel
import kz.zkatu.fitcoachai.ui.viewmodel.HomeViewModel
import kz.zkatu.fitcoachai.ui.viewmodel.OnboardingViewModel
import kz.zkatu.fitcoachai.ui.viewmodel.ProgramBuilderViewModel
import kz.zkatu.fitcoachai.ui.viewmodel.ProgramsViewModel
import kz.zkatu.fitcoachai.ui.viewmodel.AiPoseCoachViewModel
import kz.zkatu.fitcoachai.notifications.ReminderPreferences
import kz.zkatu.fitcoachai.notifications.ReminderSettings
import kz.zkatu.fitcoachai.notifications.WorkoutReminderScheduler
import kotlinx.coroutines.launch
import java.util.Locale
import java.text.DateFormat
import java.util.Date
import androidx.compose.ui.viewinterop.AndroidView
import androidx.camera.view.PreviewView
import kotlin.math.min

private object Route {
    const val Onboarding = "onboarding"
    const val Home = "home"
    const val Catalog = "catalog"
    const val Programs = "programs"
    const val Analytics = "analytics"
    const val Camera = "camera"
    const val Detail = "detail/{id}"
    const val Builder = "builder"
    const val Workout = "workout/{programId}/{dayNumber}/{exerciseId}"
    const val Pose = "pose/{exerciseId}"
    fun detail(id: Long) = "detail/$id"
    fun workout(programId: Long = 0, dayNumber: Int = 1, exerciseId: Long = 1) = "workout/$programId/$dayNumber/$exerciseId"
    fun pose(id: Long = 1) = "pose/$id"
}

private data class BottomItem(val route: String, val label: String, val icon: @Composable () -> Unit)

@Composable
fun FitCoachApp(modifier: Modifier = Modifier) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route.orEmpty()
    val bottom = listOf(
        BottomItem(Route.Home, "Главная") { Icon(Icons.Default.Home, null) },
        BottomItem(Route.Catalog, "Каталог") { Icon(Icons.Default.FitnessCenter, null) },
        BottomItem(Route.Programs, "Программы") { Icon(Icons.Default.DirectionsRun, null) },
        BottomItem(Route.Camera, "ИИ-камера") { Icon(Icons.Default.CameraAlt, null) },
        BottomItem(Route.Analytics, "Профиль") { Icon(Icons.Default.Person, null) }
    )
    val showBottom = current in bottom.map { it.route }
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        bottomBar = {
            if (showBottom) NavigationBar {
                bottom.forEach { item ->
                    NavigationBarItem(selected = current == item.route, onClick = {
                        nav.navigate(item.route) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true }
                    }, icon = item.icon, label = { Text(item.label, maxLines = 1) }, alwaysShowLabel = false)
                }
            }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = Route.Onboarding, modifier = Modifier.padding(padding)) {
            composable(Route.Onboarding) { OnboardingScreen(onReady = { nav.navigate(Route.Home) { popUpTo(Route.Onboarding) { inclusive = true } } }) }
            composable(Route.Home) { HomeDashboardScreen(onStart = { programId, dayNumber -> nav.navigate(Route.workout(programId, dayNumber)) }, onChangeProgram = { nav.navigate(Route.Programs) }) }
            composable(Route.Catalog) { ExercisesCatalogScreen(onDetail = { nav.navigate(Route.detail(it)) }) }
            composable(Route.Programs) { ProgramsListScreen(onStart = { programId, dayNumber -> nav.navigate(Route.workout(programId, dayNumber)) }, onBuilder = { nav.navigate(Route.Builder) }) }
            composable(Route.Analytics) { AnalyticsAndProfileScreen() }
            composable(Route.Camera) { AiPoseCoachScreen(exerciseId = -1L, onBack = { nav.navigate(Route.Home) { launchSingleTop = true } }, onTransfer = {}) }
            composable(Route.Detail) { entry -> ExerciseDetailScreen(entry.arguments?.getString("id")?.toLongOrNull() ?: 0, onBack = nav::popBackStack, onWorkout = { nav.navigate(Route.workout(exerciseId = it)) }, onPose = { nav.navigate(Route.pose(it)) }) }
            composable(Route.Builder) { ProgramBuilderScreen(onBack = nav::popBackStack) }
            composable(Route.Workout) { entry ->
                val workoutVm: ActiveWorkoutViewModel = viewModel()
                val aiReps by entry.savedStateHandle.getStateFlow("ai_reps", 0).collectAsState()
                LaunchedEffect(aiReps) {
                    if (aiReps > 0) {
                        workoutVm.applyAiRepetitions(aiReps)
                        entry.savedStateHandle["ai_reps"] = 0
                    }
                }
                ActiveWorkoutScreen(programId = entry.arguments?.getString("programId")?.toLongOrNull()?.takeIf { it > 0 }, dayNumber = entry.arguments?.getString("dayNumber")?.toIntOrNull() ?: 1, fallbackExerciseId = entry.arguments?.getString("exerciseId")?.toLongOrNull() ?: 1, onFinish = { nav.navigate(Route.Home) { popUpTo(Route.Home) { inclusive = true } } }, onPose = { nav.navigate(Route.pose(it)) }, vm = workoutVm)
            }
            composable(Route.Pose) { entry -> AiPoseCoachScreen(entry.arguments?.getString("exerciseId")?.toLongOrNull() ?: 1, onBack = nav::popBackStack, onTransfer = { repetitions -> nav.previousBackStackEntry?.savedStateHandle?.set("ai_reps", repetitions); nav.popBackStack() }) }
        }
    }
}

@Composable
private fun OnboardingScreen(onReady: () -> Unit, vm: OnboardingViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    LaunchedEffect(state.profileExists, state.isLoading) { if (!state.isLoading && state.profileExists) onReady() }
    if (state.isLoading) LoadingScreen("Загружаем FitCoach AI…") else LazyColumn(Modifier.fillMaxSize().imePadding().padding(20.dp), contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Добро пожаловать", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); Text("Настроим ваш профиль для персональных рекомендаций") }
        item { LabeledText("Имя", state.name) { vm.update { s -> s.copy(name = it) } } }
        item { ChoiceRow("Пол", listOf("MALE" to "Мужской", "FEMALE" to "Женский"), state.gender) { vm.update { s -> s.copy(gender = it) } } }
        item { NumberRow("Возраст", state.age) { vm.update { s -> s.copy(age = it) } } }
        item { NumberRow("Рост (см)", state.heightCm) { vm.update { s -> s.copy(heightCm = it) } } }
        item { NumberRow("Текущий вес (кг)", state.weightKg, imeAction = ImeAction.Done) { vm.update { s -> s.copy(weightKg = it) } } }
        item { ChoiceRow("Уровень активности", listOf(1.2.toString() to "Низкий", 1.375.toString() to "Лёгкий", 1.55.toString() to "Средний", 1.725.toString() to "Высокий"), state.activityLevel.toString()) { vm.update { s -> s.copy(activityLevel = it.toDouble()) } } }
        item { ChoiceRow("Цель", listOf("BULK" to "Набор мышц", "CUT" to "Снижение веса", "MAINTAIN" to "Поддержание формы"), state.goalType) { vm.update { s -> s.copy(goalType = it) } } }
        item { state.error?.let { ErrorText(it) }; Button(onClick = vm::save, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Сохранить профиль") } }
    }
}

@Composable
private fun HomeDashboardScreen(onStart: (Long, Int) -> Unit, onChangeProgram: () -> Unit, vm: HomeViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val user = state.user
    val macros = user?.let { FitnessCalculators.calculateMacros(it.weightKg, it.dailyKcal, it.goalType) }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Здравствуйте${user?.name?.let { ", $it" }.orEmpty()}!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text("Текущая цель", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary); Text(goalTitle(user?.goalType), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text("${user?.dailyKcal ?: 0} ккал в день"); Row(verticalAlignment = Alignment.CenterVertically) { Text("Белки ${macros?.proteinG ?: 0} г · Жиры ${macros?.fatG ?: 0} г · Углеводы ${macros?.carbsG ?: 0} г"); TermInfoIcon("КБЖУ", INFO_KBZHU) } } } }
        item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text("Ваш прогресс", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary); Text("Тренировок: ${state.workoutsCount}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Row(verticalAlignment = Alignment.CenterVertically) { Text("Последний тоннаж: ${format(state.latestTonnage)} кг"); TermInfoIcon("Тоннаж", INFO_TONNAGE) }; Text("Продолжайте в удобном темпе", style = MaterialTheme.typography.bodySmall) } } }
        item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("Ближайшая тренировка", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary); TextButton(onClick = onChangeProgram) { Text("Сменить") } }; val program = state.activeProgram; Text(program?.let { "${it.title} — День ${state.activeDayNumber}" } ?: "Загружаем программу…", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text(state.muscleGroups.joinToString(" · ").ifBlank { "Упражнения программы" }); val duration = maxOf(25, state.exerciseCount * 12); Text("${state.exerciseCount} упр. · ~${duration} минут", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
        item { Spacer(Modifier.height(8.dp)); Button(onClick = { state.activeProgram?.let { onStart(it.id, state.activeDayNumber) } }, enabled = state.activeProgram != null && state.exerciseCount > 0, modifier = Modifier.fillMaxWidth().height(58.dp)) { Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("Начать тренировку", fontSize = 17.sp) } }
    }
}

@Composable
private fun ExercisesCatalogScreen(onDetail: (Long) -> Unit, vm: ExercisesViewModel = viewModel()) {
    val state by vm.uiState.collectAsState(); var addOpen by remember { mutableStateOf(false) }
    if (addOpen) AddExerciseDialog(onDismiss = { addOpen = false }) { name, group, equipment, description -> vm.addCustom(name, group, equipment, description); addOpen = false }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Каталог упражнений", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        LabeledText("Поиск по названию", state.query, "Например, приседания") { vm.setQuery(it) }
        FilterRow("Мышцы", listOf("" to "Все", "Грудь" to "Грудь", "Спина" to "Спина", "Ноги" to "Ноги", "Плечи" to "Плечи", "Руки" to "Руки", "Пресс" to "Пресс"), state.group, vm::setGroup)
        FilterRow("Инвентарь", listOf("" to "Все", "Штанга" to "Штанга", "Гантели" to "Гантели", "Тренажёр" to "Тренажёр", "Свой вес" to "Свой вес"), state.equipment, vm::setEquipment)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { OutlinedButton(onClick = { addOpen = true }) { Icon(Icons.Default.Add, null); Text(" Своё упражнение") } }
        if (state.exercises.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("Ничего не найдено") }
        else LazyColumn(contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { items(state.exercises, key = { it.id }) { ExerciseCard(it) { onDetail(it.id) } } }
    }
}

@Composable
private fun ExerciseDetailScreen(id: Long, onBack: () -> Unit, onWorkout: (Long) -> Unit, onPose: (Long) -> Unit, vm: ExerciseDetailViewModel = viewModel()) {
    val state by vm.uiState.collectAsState(); val context = LocalContext.current; LaunchedEffect(id) { vm.load(id) }; val exercise = state.exercise
    Scaffold(topBar = { BackTopBar(exercise?.name ?: "Упражнение", onBack) }, containerColor = Color.Transparent) { p ->
        if (exercise == null) LoadingScreen("Загружаем упражнение…", Modifier.padding(p)) else LazyColumn(Modifier.fillMaxSize().padding(p).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Техника выполнения", fontWeight = FontWeight.Bold); Button(onClick = { openExerciseYouTubeVideo(context, exercise.name) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("Смотреть технику на YouTube") } } } }
            item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Tag(exercise.muscleGroup); Tag(exercise.equipment) } }
            item { Text("Техника выполнения", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text(exercise.description.ifBlank { "1. Примите устойчивое положение.\n2. Выполняйте движение плавно и контролируемо.\n3. Сохраняйте нейтральное положение спины." }) }
            item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Text("Текущий рекорд 1ПМ", style = MaterialTheme.typography.labelLarge); TermInfoIcon("1ПМ", INFO_ONE_RM) }; Text("${format(state.oneRepMax)} кг", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) } } }
            item { Text("Рост рабочего веса", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); LineChart(state.progress.ifEmpty { listOf(45.0, 50.0, 50.0, 55.0, 57.5) }, "кг") }
            item { if (exercise.aiSupported) Button(onClick = { onPose(exercise.id) }, modifier = Modifier.fillMaxWidth()) { Text("Проверить технику (ИИ-камера)") } }
            item { Button(onClick = { onWorkout(exercise.id) }, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Добавить в текущую тренировку") } }
        }
    }
}

@Composable
private fun ProgramsListScreen(onStart: (Long, Int) -> Unit, onBuilder: () -> Unit, vm: ProgramsViewModel = viewModel()) {
    val state by vm.uiState.collectAsState(); var generatorOpen by remember { mutableStateOf(false) }
    if (generatorOpen) WorkoutGeneratorDialog(onDismiss = { generatorOpen = false }) { focus, equipment, count -> vm.generatePlan(focus, equipment, count); generatorOpen = false }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Программы", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item { Text("Готовые программы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(state.programs.filterNot { it.isCustom }, key = { it.id }) { program -> ProgramCard(program.title, program.description, program.difficulty, program.id == state.activeProgramId, onStart = { onStart(program.id, if (program.id == state.activeProgramId) state.activeDayNumber else 1) }, onMakeActive = { vm.makeActive(program.id) }) }
        item { Text("Мои программы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (state.programs.none { it.isCustom }) item { Text("Создайте программу под свой график") }
        items(state.programs.filter { it.isCustom }, key = { it.id }) { program -> ProgramCard(program.title, program.description, program.difficulty, program.id == state.activeProgramId, onStart = { onStart(program.id, if (program.id == state.activeProgramId) state.activeDayNumber else 1) }, onMakeActive = { vm.makeActive(program.id) }) }
        item { OutlinedButton(onClick = { generatorOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("Сформировать тренировку с ИИ") } }
        state.generatedPlan?.let { plan -> item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(plan.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text(plan.rationale, style = MaterialTheme.typography.bodySmall); plan.exercises.forEach { Text("• ${it.exercise.name}: ${it.targetSets} × ${it.targetReps}") }; Button(onClick = { vm.startGenerated { id -> onStart(id, 1) } }, modifier = Modifier.fillMaxWidth()) { Text("Начать эту тренировку") } } } } }
        item { Button(onClick = onBuilder, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Создать свою программу") } }
    }
}

@Composable
private fun ProgramBuilderScreen(onBack: () -> Unit, vm: ProgramBuilderViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    Scaffold(topBar = { BackTopBar("Новая программа", onBack) }, containerColor = Color.Transparent) { p -> LazyColumn(Modifier.fillMaxSize().imePadding().padding(p).padding(16.dp), contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { LabeledText("Название программы", state.title) { vm.update { s -> s.copy(title = it) } }; LabeledText("Описание", state.description, imeAction = ImeAction.Done) { vm.update { s -> s.copy(description = it) } } }
        item { Text("Дни напоминаний", fontWeight = FontWeight.Bold); DaysSelector(state.selectedDays) { days -> vm.update { s -> s.copy(selectedDays = days) } } }
        item { Text("Упражнения (${state.selected.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(state.catalog, key = { it.id }) { e ->
            val selected = state.selected.find { it.exercise.id == e.id }
            Card(Modifier.fillMaxWidth().clickable { vm.toggleExercise(e) }) { Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { FilterChip(selected = selected != null, onClick = { vm.toggleExercise(e) }, label = { Text(if (selected != null) "Добавлено" else "Добавить") }); Spacer(Modifier.width(10.dp)); Column { Text(e.name, fontWeight = FontWeight.SemiBold); Text("${e.muscleGroup} · ${e.equipment}", style = MaterialTheme.typography.bodySmall) } } }
        }
        item { Button(onClick = vm::save, enabled = state.title.isNotBlank() && state.selected.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Сохранить программу") } }
    } }
}

@Composable
private fun ActiveWorkoutScreen(programId: Long?, dayNumber: Int, fallbackExerciseId: Long, onFinish: () -> Unit, onPose: (Long) -> Unit, vm: ActiveWorkoutViewModel = viewModel()) {
    val state by vm.uiState.collectAsState(); var elapsed by remember { mutableIntStateOf(0) }; val context = LocalContext.current
    LaunchedEffect(programId, dayNumber, fallbackExerciseId) { vm.loadPlan(programId, dayNumber, fallbackExerciseId) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(1_000); elapsed++ } }
    LaunchedEffect(state.restFinished) { if (state.restFinished) vibrate(context) }
    LaunchedEffect(state.isSaved) { if (state.isSaved) onFinish() }
    LazyColumn(Modifier.fillMaxSize().imePadding().padding(16.dp), contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Активная тренировка", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Timer, null); Text(" ${time(elapsed)}", fontSize = 20.sp, fontWeight = FontWeight.Bold) } } }
        if (state.plan.isNotEmpty()) {
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(state.plan) { item -> val completed = state.sets.count { it.exerciseId == item.exercise.id } >= item.targetSets; AssistChip(onClick = {}, label = { Text("${if (completed) "✓ " else ""}${item.exercise.name}") }) } } }
            state.currentExercise?.let { current ->
                item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Упражнение ${state.currentExerciseIndex + 1} из ${state.plan.size}", style = MaterialTheme.typography.labelLarge); LinearProgressIndicator(progress = { (state.currentExerciseIndex + if (state.isCurrentComplete) 1 else 0).toFloat() / state.plan.size }, modifier = Modifier.fillMaxWidth()); Text(current.exercise.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text("Задание: ${current.targetSets} подх. × ${current.targetReps} повт.", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium); Text(if (state.isCurrentComplete) "Выполнено ${current.targetSets} из ${current.targetSets} подходов ✓" else "Подход ${state.completedSets + 1} из ${current.targetSets}") } } }
            }
        }
        item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text("Подсказка прошлого занятия", style = MaterialTheme.typography.labelLarge); Row(verticalAlignment = Alignment.CenterVertically) { Text(state.previousWorkoutHint); TermInfoIcon("RPE", INFO_RPE) } } } }
        item { Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) { Text("ИИ-подсказка: при уверенном выполнении добавьте +1,0 кг", Modifier.padding(14.dp)) } }
        item { Text("Новый подход", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        item { NumberRow("Вес (кг)", state.weight) { vm.update { s -> s.copy(weight = it) } }; NumberRow("Повторы", state.reps) { vm.update { s -> s.copy(reps = it) } }; Row(verticalAlignment = Alignment.CenterVertically) { Text("RPE (1–10)", style = MaterialTheme.typography.labelLarge); TermInfoIcon("RPE", INFO_RPE) }; NumberRow("RPE (1–10)", state.rpe, imeAction = ImeAction.Done) { vm.update { s -> s.copy(rpe = it) } }; state.error?.let { ErrorText(it) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = vm::addSet, enabled = !state.isCurrentComplete && state.currentExercise != null, modifier = Modifier.weight(1f)) { Text("Добавить подход") }; OutlinedButton(onClick = { state.currentExercise?.let { onPose(it.exercise.id) } }, enabled = state.currentExercise?.exercise?.aiSupported == true, modifier = Modifier.weight(1f)) { Text("ИИ-тренер") } } }
        item { RestTimer(state.restSeconds, state.restRunning, vm::startRest, vm::pauseRest, vm::addRest, vm::resetRest) }
        state.restMessage?.let { message -> item { Card(colors = CardDefaults.cardColors(containerColor = FitGreen.copy(alpha = .12f))) { Text(message, Modifier.padding(14.dp), color = FitGreen, fontWeight = FontWeight.Medium) } } }
        if (state.sets.isNotEmpty()) { item { Text("Выполненные подходы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }; items(state.sets.filter { it.exerciseId == state.currentExercise?.exercise?.id }) { set -> Text("Подход ${set.setNumber}: ${format(set.weightKg)} кг × ${set.reps}, RPE ${set.rpe}", Modifier.fillMaxWidth().background(FitGreen.copy(alpha = .10f), RoundedCornerShape(10.dp)).padding(10.dp)) } }
        if (state.isCurrentComplete) { val isLast = state.currentExerciseIndex == state.plan.lastIndex; item { Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = FitGreen.copy(alpha = .12f))) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Text(if (isLast) "Тренировка полностью выполнена!" else "Отлично! Все ${state.currentExercise?.targetSets} подходов выполнены", color = FitGreen, fontWeight = FontWeight.Bold); if (!isLast) { val next = state.plan.getOrNull(state.currentExerciseIndex + 1); Button(onClick = vm::nextExercise, modifier = Modifier.fillMaxWidth()) { Text("Перейти к упражнению ${state.currentExerciseIndex + 2} из ${state.plan.size}: ${next?.exercise?.name} →") } } } } } }
        item { Button(onClick = vm::save, enabled = state.sets.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(56.dp)) { Text(if (state.isCurrentComplete && state.currentExerciseIndex == state.plan.lastIndex) "Завершить и сохранить тренировку" else "Завершить и сохранить") } }
    }
}

@Composable
private fun AiPoseCoachScreen(exerciseId: Long, onBack: () -> Unit, onTransfer: (Int) -> Unit, vm: AiPoseCoachViewModel = viewModel()) {
    val state by vm.uiState.collectAsState(); val context = LocalContext.current
    var useFrontCamera by remember { mutableStateOf(true) }
    var granted by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var wasRequested by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it; wasRequested = true }
    LaunchedEffect(exerciseId) { vm.loadExercise(exerciseId) }
    Scaffold(topBar = { BackTopBar("ИИ-тренер", onBack) }, containerColor = Color.Transparent) { p -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(p).padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!granted) { Spacer(Modifier.height(36.dp)); Text("Для проверки техники нужен доступ к камере.", textAlign = TextAlign.Center); Button(onClick = { permission.launch(Manifest.permission.CAMERA) }) { Text("Разрешить камеру") }; if (wasRequested) OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }) { Text("Открыть настройки") } }
        else { Text(state.exerciseName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); if (exerciseId <= 0L) LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(state.exercises, key = { it.id }) { exercise -> FilterChip(selected = exercise.id == state.selectedExerciseId, onClick = { vm.selectExercise(exercise.id) }, label = { Text(exercise.name, maxLines = 1) }) } }; LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) { items(BiomechanicsMode.entries.toList()) { mode -> Row(verticalAlignment = Alignment.CenterVertically) { FilterChip(selected = state.mode == mode, onClick = { vm.setMode(mode) }, label = { Text(mode.title, maxLines = 1) }); TermInfoIcon(mode.title, mode.explanation, mode.examples) } } }; Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = .45f)), modifier = Modifier.fillMaxWidth()) { Row(Modifier.padding(8.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Icon(Icons.Default.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)); Column { Text("Как встать перед камерой", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold); Text(state.mode.cameraHint, style = MaterialTheme.typography.bodySmall) } } }; Card(colors = CardDefaults.cardColors(containerColor = if (state.trackingReady) FitGreen.copy(alpha = .14f) else FitOrange.copy(alpha = .16f)), modifier = Modifier.fillMaxWidth()) { Text(state.trackingHint, Modifier.padding(8.dp), color = if (state.trackingReady) FitGreen else FitOrange, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium) }; Box(Modifier.fillMaxWidth().height(360.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF17202A))) { PoseCameraPreview(useFrontCamera = useFrontCamera, onFrame = vm::onPoseFrame, onError = vm::onCameraError, modifier = Modifier.matchParentSize()); PoseSkeletonOverlay(state.frame, Modifier.matchParentSize()); Text("Угол: ${state.currentAngle?.let { "%.0f".format(it) } ?: "—"}° · ${state.phaseLabel}", color = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).background(Color(0xAA17202A), RoundedCornerShape(8.dp)).padding(6.dp), style = MaterialTheme.typography.bodySmall) }
            Card(modifier = Modifier.fillMaxWidth()) { Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) { Column { Text("${state.reps}", fontSize = 48.sp, fontWeight = FontWeight.Bold); Text("Повторений") }; OutlinedButton(onClick = vm::reset) { Text("Сброс") }; OutlinedButton(onClick = { useFrontCamera = !useFrontCamera }) { Text(if (useFrontCamera) "Основн." else "Фронт.") } } }
            if (exerciseId > 0L) Button(onClick = { onTransfer(state.reps) }, enabled = state.reps > 0, modifier = Modifier.fillMaxWidth()) { Text("Перенести повторения в подход") }
        }
    } }
}

@Composable
private fun PoseCameraPreview(useFrontCamera: Boolean, onFrame: (PoseFrame) -> Unit, onError: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestFrame by rememberUpdatedState(onFrame)
    val latestError by rememberUpdatedState(onError)
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    AndroidView(factory = { viewContext ->
        PreviewView(viewContext).also {
            it.scaleType = PreviewView.ScaleType.FIT_CENTER
            it.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            previewView = it
        }
    }, modifier = modifier)
    previewView?.let { view ->
        DisposableEffect(view, lifecycleOwner, useFrontCamera) {
            val controller = PoseCameraController(context, lifecycleOwner, view, useFrontCamera, { latestFrame(it) }, { latestError(it) })
            controller.start()
            onDispose { controller.stop() }
        }
    }
}

@Composable
private fun PoseSkeletonOverlay(frame: PoseFrame?, modifier: Modifier = Modifier) {
    val skeletonColor = FitGreen
    Canvas(modifier) {
        if (frame == null || frame.imageWidth <= 0 || frame.imageHeight <= 0) return@Canvas
        val scale = min(size.width / frame.imageWidth, size.height / frame.imageHeight)
        val drawnWidth = frame.imageWidth * scale
        val drawnHeight = frame.imageHeight * scale
        val left = (size.width - drawnWidth) / 2f
        val top = (size.height - drawnHeight) / 2f
        fun map(point: PoseLandmarkPoint): Offset {
            val sourceX = if (frame.isFrontCamera) frame.imageWidth - point.x else point.x
            return Offset(left + sourceX * scale, top + point.y * scale)
        }
        val points = frame.landmarks.filter { it.confidence >= 0.35f }.associateBy { it.type }
        poseEdges.forEach { (first, second) ->
            val a = points[first]
            val b = points[second]
            if (a != null && b != null) drawLine(skeletonColor, map(a), map(b), strokeWidth = 4f, cap = StrokeCap.Round)
        }
        points.values.forEach { drawCircle(skeletonColor, radius = 5f, center = map(it)) }
    }
}

private val poseEdges = listOf(
    0 to 1, 0 to 2, 1 to 3, 2 to 4, 0 to 5, 0 to 6, 5 to 7, 7 to 9, 6 to 8, 8 to 10,
    5 to 6, 5 to 11, 6 to 12, 11 to 12, 11 to 13, 13 to 15, 12 to 14, 14 to 16,
    11 to 23, 12 to 24, 23 to 24, 23 to 25, 25 to 27, 27 to 29, 27 to 31,
    24 to 26, 26 to 28, 28 to 30, 28 to 32
)

@Composable
private fun AnalyticsAndProfileScreen(vm: AnalyticsViewModel = viewModel()) {
    val state by vm.uiState.collectAsState(); val sections = listOf("Профиль", "История", "Графики", "Калькуляторы", "Награды"); var section by remember { mutableStateOf("Профиль") }; var bmiWeight by remember { mutableStateOf("") }; var bmiHeight by remember { mutableStateOf("") }; var lifted by remember { mutableStateOf("") }; var reps by remember { mutableStateOf("") }; var metricWeight by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().imePadding().padding(16.dp), contentPadding = PaddingValues(bottom = 140.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Профиль и аналитика", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); ScrollableTabRow(selectedTabIndex = sections.indexOf(section), edgePadding = 0.dp) { sections.forEach { title -> Tab(selected = title == section, onClick = { section = title }, text = { Text(title) }) } } }
        when (section) {
            "Профиль" -> { item { state.user?.let { user -> ProfileEditor(user) { name, gender, age, height, newWeight, activity, goal -> vm.updateProfile(name, gender, age, height, newWeight, activity, goal) } } ?: Text("Профиль ещё не создан") }; item { WorkoutReminderCard() } }
            "История" -> { item { MetricCard("История тренировок", "Проведено занятий: ${state.workoutCount}") }; if (state.history.isEmpty()) item { Text("Здесь появятся ваши завершённые тренировки.") } else items(state.history, key = { it.id }) { workout -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) { Text(DateFormat.getDateInstance(DateFormat.MEDIUM, Locale("ru")).format(Date(workout.dateTimestamp)), fontWeight = FontWeight.Bold); Text("${time(workout.durationSec.toInt())} · тоннаж ${format(workout.totalTonnage)} кг") } } } }
            "Графики" -> { item { Text("Масса тела", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); LineChart(state.metrics.reversed().map { it.weightKg }.ifEmpty { listOf(70.0, 70.0) }, "кг") }; item { NumberRow("Записать вес (кг)", metricWeight) { metricWeight = it }; Button(onClick = { metricWeight.replace(',', '.').toDoubleOrNull()?.let(vm::recordWeight) }, modifier = Modifier.fillMaxWidth()) { Text("Записать вес") } }; item { Text("Недельный тоннаж", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); LineChart(listOf(0.0, state.workoutCount * 600.0, state.workoutCount * 950.0), "кг") } }
            "Калькуляторы" -> { item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { TermTitle("Калькулятор ИМТ", "ИМТ", INFO_BMI); NumberRow("Вес (кг)", bmiWeight) { bmiWeight = it }; NumberRow("Рост (см)", bmiHeight, imeAction = ImeAction.Done) { bmiHeight = it }; Button(onClick = { vm.calculate(bmiWeight, bmiHeight, "", "") }, modifier = Modifier.fillMaxWidth()) { Text("Рассчитать ИМТ") }; val bmi = state.bmi; if (bmi > 0) Text("${format(bmi)} — ${bmiLabel(bmi)}", fontWeight = FontWeight.Bold) } } }; item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { TermTitle("Калькулятор 1ПМ", "1ПМ", INFO_ONE_RM); NumberRow("Вес в подходе (кг)", lifted) { lifted = it }; NumberRow("Повторы", reps, imeAction = ImeAction.Done) { reps = it }; Button(onClick = { vm.calculate("", "", lifted, reps) }, modifier = Modifier.fillMaxWidth()) { Text("Рассчитать 1ПМ") }; if (state.oneRepMax > 0) Text("Предположительный максимум на 1 повтор: ${format(state.oneRepMax)} кг", fontWeight = FontWeight.Bold) } } } }
            else -> { item { MetricCard("Достижения", "Открыто: ${state.achievementCount} из 5") }; items(state.achievements, key = { it.id }) { achievement -> Card { Text("${if (achievement.isUnlocked) "✓" else "○"} ${achievement.title}", Modifier.padding(14.dp), fontWeight = FontWeight.Medium, color = if (achievement.isUnlocked) FitGreen else MaterialTheme.colorScheme.onSurfaceVariant) } } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun BackTopBar(title: String, onBack: () -> Unit) = CenterAlignedTopAppBar(title = { Text(title) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад") } }, colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background))
@Composable private fun LoadingScreen(text: String, modifier: Modifier = Modifier) = Box(Modifier.fillMaxSize().then(modifier), contentAlignment = Alignment.Center) { Text(text) }
@Composable private fun DashboardCard(title: String, main: String, detail: String, footer: String) = Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary); Text(main, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text(detail); Text(footer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
@Composable private fun MetricCard(title: String, value: String) = Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text(title, style = MaterialTheme.typography.labelLarge); Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) } }
@Composable private fun Tag(value: String) = AssistChip(onClick = {}, label = { Text(value, maxLines = 1, softWrap = false) })
@Composable private fun ErrorText(text: String) = Text(text, color = FitRed, style = MaterialTheme.typography.bodySmall)
@Composable private fun LabeledText(label: String, value: String, placeholder: String = "", imeAction: ImeAction = ImeAction.Next, onChange: (String) -> Unit) { val focusManager = LocalFocusManager.current; OutlinedTextField(value = value, onValueChange = onChange, label = { Text(label) }, placeholder = { Text(placeholder) }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(imeAction = imeAction), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus() })) }
@Composable private fun NumberRow(label: String, value: String, imeAction: ImeAction = ImeAction.Next, onChange: (String) -> Unit) { val focusManager = LocalFocusManager.current; OutlinedTextField(value = value, onValueChange = onChange, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction), keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }, onDone = { focusManager.clearFocus() })) }
@Composable private fun ChoiceRow(label: String, values: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) { Text(label, fontWeight = FontWeight.Medium); LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(values) { (key, text) -> FilterChip(selected = selected == key, onClick = { onSelect(key) }, label = { Text(text) }) } } }
@Composable private fun FilterRow(label: String, values: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) { if (label.isNotBlank()) Text(label, style = MaterialTheme.typography.labelLarge); LazyRow(contentPadding = PaddingValues(horizontal = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(values) { (key, text) -> FilterChip(selected = selected == key, onClick = { onSelect(key) }, label = { Text(text, maxLines = 1, softWrap = false) }) } } }
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun ExerciseCard(e: ExerciseEntity, onClick: () -> Unit) { val context = LocalContext.current; Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) { Text(e.name, modifier = Modifier.weight(1f), maxLines = 2, fontWeight = FontWeight.Bold); Spacer(Modifier.width(8.dp)); OutlinedButton(onClick = { openExerciseYouTubeVideo(context, e.name) }) { Text("YouTube", maxLines = 1, softWrap = false) } }; FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Tag(e.muscleGroup); Tag(e.equipment); if (e.aiSupported) Tag("ИИ-камера") } } } }
@Composable private fun ProgramCard(title: String, description: String, difficulty: String, isActive: Boolean, onStart: () -> Unit, onMakeActive: () -> Unit) = Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(title, fontWeight = FontWeight.Bold); Text(description.ifBlank { "Тренировочная программа" }); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Tag(difficulty); OutlinedButton(onClick = onStart) { Text("Начать") } }; if (isActive) AssistChip(onClick = {}, label = { Text("В плане ✓") }) else TextButton(onClick = onMakeActive) { Text("Сделать основной") } } }
@Composable private fun DaysSelector(days: Set<Int>, onChange: (Set<Int>) -> Unit) { val labels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"); LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(labels.indices.toList()) { index -> val day = index + 1; FilterChip(selected = day in days, onClick = { onChange(if (day in days) days - day else days + day) }, label = { Text(labels[index]) }) } } }

@Composable private fun RestTimer(seconds: Int, running: Boolean, start: (Int) -> Unit, pause: () -> Unit, add: () -> Unit, reset: () -> Unit) = Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Отдых", fontWeight = FontWeight.Bold); Text(time(seconds), fontSize = 38.sp, color = if (seconds <= 10 && seconds > 0) FitOrange else MaterialTheme.colorScheme.primary); Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf(60, 90, 120, 180).forEach { Button(onClick = { start(it) }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("$it") } } }; Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedButton(onClick = add) { Text("+15 сек") }; OutlinedButton(onClick = pause, enabled = running) { Text("Пауза") }; OutlinedButton(onClick = reset) { Text("Сброс") } } } }

@Composable private fun LineChart(values: List<Double>, suffix: String) { val primary = MaterialTheme.colorScheme.primary; val outline = MaterialTheme.colorScheme.outlineVariant; Column { Text("Значение, $suffix", style = MaterialTheme.typography.labelSmall); Canvas(Modifier.fillMaxWidth().height(180.dp).border(1.dp, outline, RoundedCornerShape(12.dp)).padding(8.dp)) { val left = 32f; val bottom = size.height - 24f; val width = size.width - left - 8f; val height = bottom - 8f; val min = values.minOrNull() ?: 0.0; val max = (values.maxOrNull() ?: 1.0).let { if (it == min) it + 1 else it }; repeat(4) { i -> val y = 8f + height * i / 3; drawLine(Color.LightGray, Offset(left, y), Offset(left + width, y), 1f) }; val path = Path(); values.forEachIndexed { i, value -> val x = left + width * i / (values.size - 1).coerceAtLeast(1); val y = bottom - ((value - min) / (max - min)).toFloat() * height; if (i == 0) path.moveTo(x, y) else path.lineTo(x, y); drawCircle(primary, 5f, Offset(x, y)) }; drawPath(path, primary, style = Stroke(4f, cap = StrokeCap.Round)) }; Text("Замеры →   ${format(values.lastOrNull() ?: 0.0)} $suffix", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp)) } }

@Composable private fun ProfileEditor(user: kz.zkatu.fitcoachai.data.local.entity.UserEntity, onSave: (String, String, String, String, String, String, String) -> Unit) { var name by remember(user.id) { mutableStateOf(user.name) }; var gender by remember(user.id) { mutableStateOf(user.gender) }; var age by remember(user.id) { mutableStateOf(user.age.toString()) }; var height by remember(user.id) { mutableStateOf(user.heightCm.toString()) }; var weight by remember(user.id) { mutableStateOf(user.weightKg.toString()) }; var activity by remember(user.id) { mutableStateOf(user.activityLevel.toString()) }; var goal by remember(user.id) { mutableStateOf(user.goalType) }; Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Редактировать профиль", fontWeight = FontWeight.Bold); LabeledText("Имя", name) { name = it }; ChoiceRow("Пол", listOf("MALE" to "Мужской", "FEMALE" to "Женский"), gender) { gender = it }; NumberRow("Возраст", age) { age = it }; NumberRow("Рост (см)", height) { height = it }; NumberRow("Вес (кг)", weight, imeAction = ImeAction.Done) { weight = it }; ChoiceRow("Уровень активности", listOf("1.2" to "Низкий", "1.375" to "Лёгкий", "1.55" to "Средний", "1.725" to "Высокий"), activity) { activity = it }; ChoiceRow("Цель", listOf("BULK" to "Набор мышц", "CUT" to "Снижение веса", "MAINTAIN" to "Поддержание формы"), goal) { goal = it }; Button(onClick = { onSave(name, gender, age, height, weight, activity, goal) }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить изменения") } } } }

@Composable private fun WorkoutReminderCard() {
    val context = LocalContext.current; val scope = rememberCoroutineScope(); val preferences = remember { ReminderPreferences(context) }
    val settings by preferences.settings.collectAsState(initial = ReminderSettings())
    var pendingTest by remember { mutableStateOf(false) }
    fun apply(value: ReminderSettings) { scope.launch { preferences.save(value); WorkoutReminderScheduler.scheduleWeeklyReminders(context, value.enabled, value.days, value.hour, value.minute); WorkoutReminderScheduler.syncActiveProgramDays(context, value.days) } }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { if (pendingTest) WorkoutReminderScheduler.sendTestNotification(context) else apply(settings.copy(enabled = true)) }
        pendingTest = false
    }
    fun withPermission(test: Boolean) {
        pendingTest = test
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else if (test) WorkoutReminderScheduler.sendTestNotification(context) else apply(settings.copy(enabled = true))
    }
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) { Text("Напоминания о тренировках", fontWeight = FontWeight.Bold); Switch(checked = settings.enabled, onCheckedChange = { enabled -> if (enabled) withPermission(false) else apply(settings.copy(enabled = false)) }) }
        Text("Дни недели", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")) { label -> val day = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").indexOf(label) + 1; FilterChip(selected = day in settings.days, onClick = { val days = if (day in settings.days) settings.days - day else settings.days + day; apply(settings.copy(days = days)) }, label = { Text(label, maxLines = 1, softWrap = false) }) } }
        Text("Время напоминания", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(listOf(17, 18, 19, 20)) { hour -> FilterChip(selected = settings.hour == hour, onClick = { apply(settings.copy(hour = hour, minute = 0)) }, label = { Text("%02d:00".format(hour)) }) } }
        OutlinedButton(onClick = { withPermission(true) }, modifier = Modifier.fillMaxWidth()) { Text("Проверить уведомление") }
    } }
}

@Composable private fun TermInfoIcon(termTitle: String, explanation: String, examples: List<String> = emptyList()) { val context = LocalContext.current; var shown by remember { mutableStateOf(false) }; IconButton(onClick = { shown = true }, modifier = Modifier.size(28.dp)) { Icon(Icons.Outlined.Info, contentDescription = "Что такое $termTitle", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary) }; if (shown) androidx.compose.material3.AlertDialog(onDismissRequest = { shown = false }, title = { Text(termTitle) }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(explanation); examples.forEach { name -> OutlinedButton(onClick = { openExerciseYouTubeVideo(context, name) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.PlayArrow, null); Text(" $name — видео") } } } }, confirmButton = { Button(onClick = { shown = false }) { Text("Понятно") } }) }
@Composable private fun TermTitle(title: String, term: String, explanation: String) = Row(verticalAlignment = Alignment.CenterVertically) { Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); TermInfoIcon(term, explanation) }

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun WorkoutGeneratorDialog(onDismiss: () -> Unit, onGenerate: (String, Set<String>, Int) -> Unit) { var focus by remember { mutableStateOf("Всё тело") }; var equipment by remember { mutableStateOf("Любой (зал)") }; var duration by remember { mutableStateOf(5) }; androidx.compose.material3.AlertDialog(onDismissRequest = onDismiss, title = { Text("Настроить ИИ-тренировку") }, text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { ChipChoiceFlow("Акцент", listOf("Всё тело" to "Всё тело", "Грудь" to "Грудь", "Спина" to "Спина", "Ноги" to "Ноги", "Плечи" to "Плечи", "Руки" to "Руки", "Пресс" to "Пресс"), focus) { focus = it }; ChipChoiceFlow("Инвентарь", listOf("Любой (зал)" to "Любой (зал)", "Штанга" to "Штанга", "Гантели" to "Гантели", "Тренажёр" to "Тренажёр", "Свой вес / Турник" to "Свой вес / Турник"), equipment) { equipment = it }; ChipChoiceFlow("Длительность", listOf("4" to "Короткая (4 упр.)", "5" to "Оптимальная (5 упр.)", "6" to "Интенсивная (6 упр.)"), duration.toString()) { duration = it.toInt() } } }, confirmButton = { Button(onClick = { val mapped = when (equipment) { "Свой вес / Турник" -> setOf("Свой вес", "Турник/Брусья"); "Любой (зал)" -> emptySet(); else -> setOf(equipment) }; onGenerate(focus, mapped, duration) }) { Text("Сформировать") } }, dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Отмена") } }) }

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun ChipChoiceFlow(label: String, values: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { Text(label, fontWeight = FontWeight.Medium); FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { values.forEach { (key, text) -> FilterChip(selected = selected == key, onClick = { onSelect(key) }, label = { Text(text) }) } } } }

@Composable private fun AddExerciseDialog(onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) { var name by remember { mutableStateOf("") }; var group by remember { mutableStateOf("Грудь") }; var equipment by remember { mutableStateOf("Свой вес") }; var description by remember { mutableStateOf("") }; androidx.compose.material3.AlertDialog(onDismissRequest = onDismiss, title = { Text("Новое упражнение") }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { LabeledText("Название", name) { name = it }; ChoiceRow("Мышцы", listOf("Грудь" to "Грудь", "Спина" to "Спина", "Ноги" to "Ноги", "Плечи" to "Плечи", "Руки" to "Руки", "Пресс" to "Пресс"), group) { group = it }; ChoiceRow("Инвентарь", listOf("Свой вес" to "Свой вес", "Штанга" to "Штанга", "Гантели" to "Гантели", "Тренажёр" to "Тренажёр"), equipment) { equipment = it }; LabeledText("Описание", description) { description = it } } }, confirmButton = { Button(onClick = { onSave(name, group, equipment, description) }, enabled = name.isNotBlank()) { Text("Сохранить") } }, dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Отмена") } }) }

private fun goalTitle(goal: String?) = when (goal) { "BULK" -> "Набор мышечной массы"; "CUT" -> "Снижение веса"; else -> "Поддержание формы" }
private fun bmiLabel(bmi: Double) = when { bmi < 18.5 -> "Недостаточный вес"; bmi < 25 -> "Нормальный вес"; bmi < 30 -> "Избыточный вес"; else -> "Ожирение" }
private fun format(value: Double) = String.format(Locale.getDefault(), "%.1f", value)
private fun time(seconds: Int): String = "%02d:%02d".format(seconds / 60, seconds % 60)
private fun openExerciseYouTubeVideo(context: Context, exerciseName: String) {
    try {
        val query = Uri.encode("техника выполнения $exerciseName")
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$query")))
    } catch (_: Exception) {
        Toast.makeText(context, "Не удалось открыть YouTube. Проверьте интернет", Toast.LENGTH_SHORT).show()
    }
}
private fun vibrate(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION") (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
        }
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) vibrator.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE))
            else @Suppress("DEPRECATION") vibrator.vibrate(250)
        }
    } catch (_: Exception) {
        // Some devices and policy-managed profiles deny vibration; the timer must still complete.
    }
}

private const val INFO_KBZHU = "Калории, Белки, Жиры и Углеводы. Суточная норма энергии и строительных элементов, рассчитанная под твой вес, рост, активность и цель (набор, похудение или поддержание формы)."
private const val INFO_RPE = "Шкала субъективной тяжести подхода от 1 до 10. Показывает, сколько повторений осталось в запасе: 10 — полный отказ, 9 — остался 1 повтор, 8 — в запасе 2 повтора (оптимально для роста мышц), 7 — лёгкий разминочный вес."
private const val INFO_TONNAGE = "Суммарный вес, поднятый за тренировку (вес снаряда × количество повторений во всех подходах). Помогает отслеживать общий объём нагрузки."
private const val INFO_BMI = "Индекс массы тела — соотношение веса и роста человека (вес в кг / рост в метрах²). Помогает ориентировочно оценить, находится ли вес в пределах нормы."
private const val INFO_ONE_RM = "Одноповторный максимум — расчётный максимальный вес, который ты сможешь поднять технически чисто один раз. Вычисляется по рабочему весу и повторениям без риска травмы."
