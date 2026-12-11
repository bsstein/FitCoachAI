# Техническое задание на разработку Android-приложения «FitCoach AI»

Разработай полноценное автономное (100% offline-first, без интернета и платных API) Android-приложение **«FitCoach AI»** на языке **Kotlin** с использованием **Jetpack Compose** и **Material Design 3**, полностью соответствующее структуре и сущностям ниже.

## 1. Сборка, зависимости и общие правила
- **Package name:** `kz.zkatu.fitcoachai`
- **Min SDK:** 26 (Android 8.0), **Target SDK:** 35 (Android 15)
- **Язык интерфейса:** полностью русский.
- **Правила Gradle:**
  - Не меняй базовые версии AGP, Gradle и Kotlin, которые уже сгенерированы в `gradle/libs.versions.toml`.
  - Подключи совместимые с текущей версией Kotlin зависимости: `KSP` (для компиляции Room), `androidx.room` (`room-runtime`, `room-ktx`, `room-compiler`), `androidx.navigation:navigation-compose`, `androidx.compose.material:material-icons-extended`, `androidx.datastore:datastore-preferences`, `androidx.work:work-runtime-ktx`, `androidx.camera` (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) и `com.google.mlkit:pose-detection`.
  - Для графиков прогресса используй нативный Jetpack Compose `Canvas` (линейные графики с сеткой, подписями осей и точками значений), чтобы избежать конфликтов сторонних графических библиотек.
  - После каждого этапа разработки запускай `./gradlew assembleDebug` и устраняй все ошибки компиляции до получения успешной сборки.
- **Архитектура:** MVVM + Clean Architecture с разделением на пакеты `ui`, `domain`, `ai`, `data`. Реактивная передача состояния экрана через `StateFlow` и `Flow`.
- **Дизайн и UX:** спокойный синий основной акцент (`#1E56A0`), нейтральный светлый фон карточек (`#F6F8FB`), зелёный цвет (`#2E7D32`) для выполненных подходов и правильной техники, оранжевый/красный (`#E65100` / `#C62828`) для предупреждений таймера и ошибок техники. Крупные кнопки действий в нижней части экрана для управления одной рукой в зале.

---

## 2. Локальная база данных Jetpack Room (8 таблиц в 3НФ)
Создай сущности в пакете `kz.zkatu.fitcoachai.data.local.entity`:

1. `UserEntity` (`tableName = "users"`):
   - `id: Long` (PK, autoGenerate = true)
   - `name: String`
   - `gender: String` (`"MALE"` / `"FEMALE"`)
   - `age: Int`
   - `heightCm: Double`
   - `weightKg: Double`
   - `activityLevel: Double` (`1.2`, `1.375`, `1.55`, `1.725`)
   - `goalType: String` (`"BULK"`, `"CUT"`, `"MAINTAIN"`)
   - `dailyKcal: Int`

2. `ExerciseEntity` (`tableName = "exercises"`):
   - `id: Long` (PK, autoGenerate = true)
   - `name: String`
   - `muscleGroup: String` (`"Грудь"`, `"Спина"`, `"Ноги"`, `"Плечи"`, `"Руки"`, `"Пресс"`)
   - `equipment: String` (`"Штанга"`, `"Гантели"`, `"Тренажёр"`, `"Свой вес"`, `"Турник/Брусья"`)
   - `description: String`
   - `isCustom: Boolean = false`
   - `aiSupported: Boolean = false`

3. `WorkoutProgramEntity` (`tableName = "workout_programs"`):
   - `id: Long` (PK, autoGenerate = true)
   - `title: String`
   - `description: String`
   - `difficulty: String` (`"Начальный"`, `"Средний"`, `"Продвинутый"`)
   - `isCustom: Boolean = false`
   - `reminderDays: String = ""`

4. `ProgramExerciseEntity` (`tableName = "program_exercises"`):
   - `id: Long` (PK, autoGenerate = true)
   - `programId: Long` (FK -> `workout_programs.id`, CASCADE)
   - `exerciseId: Long` (FK -> `exercises.id`, CASCADE)
   - `dayNumber: Int`
   - `orderIndex: Int`
   - `targetSets: Int`
   - `targetReps: Int`

5. `WorkoutEntity` (`tableName = "workouts"`):
   - `id: Long` (PK, autoGenerate = true)
   - `programId: Long? = null` (FK -> `workout_programs.id`, SET_NULL)
   - `dateTimestamp: Long`
   - `durationSec: Long`
   - `totalTonnage: Double`
   - `notes: String = ""`

6. `WorkoutSetEntity` (`tableName = "workout_sets"`):
   - `id: Long` (PK, autoGenerate = true)
   - `workoutId: Long` (FK -> `workouts.id`, CASCADE)
   - `exerciseId: Long` (FK -> `exercises.id`, CASCADE)
   - `setNumber: Int`
   - `weightKg: Double`
   - `reps: Int`
   - `rpe: Int = 8`
   - `isAiCounted: Boolean = false`

7. `BodyMetricEntity` (`tableName = "body_metrics"`):
   - `id: Long` (PK, autoGenerate = true)
   - `dateTimestamp: Long`
   - `weightKg: Double`
   - `bodyFatPercent: Double? = null`
   - `note: String = ""`

8. `AchievementEntity` (`tableName = "achievements"`):
   - `id: Long` (PK, autoGenerate = true)
   - `code: String`
   - `title: String`
   - `description: String`
   - `isUnlocked: Boolean = false`
   - `unlockedTimestamp: Long? = null`

### Предзаполнение базы при первом запуске (`RoomDatabase.Callback`):
- **24 базовых упражнения** по 4 на каждую из 6 мышечных групп (Грудь, Спина, Ноги, Плечи, Руки, Пресс). Для упражнений «Приседания со штангой», «Приседания с собственным весом» и «Отжимания от пола» установить `aiSupported = true`.
- **3 готовые программы тренировок** со связанными записями в `program_exercises`:
  1. `Full Body (3 дня в неделю)`
  2. `Верх / Низ (4 дня в неделю)`
  3. `Тяни / Толкай / Ноги (PPL)`
- **5 достижений** в таблице `achievements`:
  1. `FIRST_WORKOUT` — «Первая тренировка»
  2. `STREAK_5` — «Серия из 5 тренировок»
  3. `STREAK_10` — «Серия из 10 тренировок»
  4. `TONNAGE_10K` — «Тоннаж 10 000 кг»
  5. `NEW_PR` — «Новый личный рекорд (1ПМ)»

---

## 3. Схема навигации и 9 экранов (Composable)
Нижняя навигационная панель (`NavigationBar`) отображается на основных экранах и содержит 4 вкладки: **«Главная»**, **«Каталог»**, **«Программы»**, **«Профиль»**.

1. **`Splash / OnboardingScreen`**:
   - Проверяет наличие записи в `users`. Если профиль уже создан — сразу переходит на `HomeDashboardScreen`.
   - При первом запуске показывает экран настройки профиля: поля «Имя», «Пол» (Мужской/Женский), «Возраст», «Рост (см)», «Текущий вес (кг)», «Уровень активности», «Цель» (`Набор мышечной массы`, `Снижение веса`, `Поддержание формы`). Кнопка **«Сохранить профиль»** сохраняет пользователя (и первую запись в `body_metrics`) и открывает `HomeDashboardScreen`.

2. **`HomeDashboardScreen`** (вкладка «Главная»):
   - Карточка текущей цели, суточная норма калорий и БЖУ, сводка последних тренировок, карточка ближайшей тренировки по программе и крупная кнопка **«Начать тренировку»**.

3. **`ExercisesCatalogScreen`** (вкладка «Каталог»):
   - Строка поиска по названию, горизонтальные чипы фильтрации по мышечным группам (`Все`, `Грудь`, `Спина`, `Ноги`, `Плечи`, `Руки`, `Пресс`) и инвентарю.
   - Кнопка **«+ Своё упражнение»** (открывает диалог добавления упражнения с выбором мышц и инвентаря, сохраняет с `isCustom = true`).
   - Нажатие на упражнение открывает `ExerciseDetailScreen`.

4. **`ExerciseDetailScreen`**:
   - Название, теги мышечной группы и оборудования, пошаговое описание техники, текущий рекорд 1ПМ, график роста рабочего веса/1ПМ (на Compose `Canvas`).
   - Кнопка **«Проверить технику (ИИ-камера)»** (активна при `aiSupported = true` -> переход на `AiPoseCoachScreen`) и кнопка **«Добавить в текущую тренировку»**.

5. **`ProgramsListScreen`** (вкладка «Программы»):
   - Разделы «Готовые программы» и «Мои программы» с возможностью запустить тренировку по выбранному дню.
   - Кнопка **«Сформировать тренировку с ИИ»** (генерирует персональный план из 5–6 упражнений под цель и доступный инвентарь, исключая мышечные группы, которые тренировались менее 48 часов назад).
   - Кнопка **«Создать свою программу»** -> переход на `ProgramBuilderScreen`.

6. **`ProgramBuilderScreen`**:
   - Поле названия программы, выбор дней недели для локальных напоминаний (через `WorkManager` `PeriodicWorkRequestBuilder`), выбор упражнений из каталога с настройкой целевого числа подходов (`targetSets`) и повторений (`targetReps`), кнопка **«Сохранить программу»**.

7. **`ActiveWorkoutScreen`**:
   - Секундомер длительности тренировки в шапке экрана.
   - Список упражнений тренировки с подсказкой результатов прошлого занятия.
   - **ИИ-подсказка рабочего веса:** если за последние 2 тренировки по упражнению во всех подходах достигнута верхняя граница целевых повторений при `RPE <= 8`, отображается плашка с рекомендацией прибавить `+2,5 кг` (для базовых упражнений со штангой) или `+1,0 кг` (для остальных).
   - Поля ввода веса (кг), повторений и RPE с валидацией (блокировка пустых значений и чисел `<= 0` с текстовой подсказкой об ошибке).
   - Встроенный **таймер отдыха** на корутинах (`viewModelScope`, шаг 1 сек) с кнопками `60`, `90`, `120`, `180` сек, `+15 сек`, паузой/сбросом и вибросигналом (`Vibrator`) по истечении времени.
   - Кнопка **«ИИ-тренер (Камера)»** рядом с поддерживаемыми упражнениями -> переход на `AiPoseCoachScreen`.
   - Кнопка **«Завершить и сохранить»** -> сохраняет `WorkoutEntity` и `WorkoutSetEntity`, обновляет достижения и возвращает на главный экран.

8. **`AiPoseCoachScreen`**:
   - Запрос разрешения `android.permission.CAMERA`. При отказе — аккуратный экран с пояснением и кнопкой перехода в настройки приложения (без вылетов).
   - Поток `CameraX` (`ImageAnalysis.Analyzer`) + локальный детектор позы `Google ML Kit Pose Detection` (`PoseDetectorOptions.STREAM_MODE`).
   - Отрисовка 33 ключевых точек и соединительных линий скелета поверх `PreviewView` через Compose `Canvas` с корректным масштабированием координат под размеры превью и зеркалированием для фронтальной камеры.
   - Крупный счётчик повторений и цветовая плашка подсказок техники в реальном времени.
   - Кнопка **«Перенести повторения в подход»** -> передаёт `repCount` обратно в `ActiveWorkoutScreen` (с отметкой `isAiCounted = true`).

9. **`AnalyticsAndProfileScreen`** (вкладка «Профиль»):
   - Вкладки/секции:
     - **История тренировок:** список прошедших занятий с датой, длительностью, тоннажем и просмотром всех подходов по клику.
     - **Графики прогресса:** 1ПМ по выбранному упражнению, недельный тоннаж и график массы тела (`BodyMetricEntity` + кнопка «Записать вес»).
     - **Калькуляторы:** интерактивные калькуляторы ИМТ, 1ПМ (по Эпли и Бжицки) и суточной нормы КБЖУ.
     - **Достижения и профиль:** карточки 5 наград (открытые/закрытые) и форма редактирования параметров пользователя.

---

## 4. Математическая и ИИ-логика (`domain` и `ai`)

### Формулы расчёта:
- **Тоннаж:** $$T = \sum_{i=1}^{N} w_i \cdot r_i$$
- **1ПМ по Эпли:** $$1RM_{\text{Epley}} = w \cdot \left(1 + \frac{r}{30}\right)$$
- **1ПМ по Бжицки:** $$1RM_{\text{Brzycki}} = w \cdot \frac{36}{37 - r}, \quad r < 37$$
- **ИМТ:** $$BMI = \frac{m}{h^2}$$
- **Базовый обмен (Миффлин — Сан Жеор):** $$BMR = 10 \cdot m + 6{,}25 \cdot H - 5 \cdot A + s$$

### `FitnessCalculators.kt` (пакет `kz.zkatu.fitcoachai.domain`):
```kotlin
object FitnessCalculators {
    fun calculateTonnage(sets: List<Pair<Double, Int>>): Double =
        sets.sumOf { (weight, reps) -> weight * reps }

    fun calculateOneRepMaxEpley(weightKg: Double, reps: Int): Double {
        if (reps <= 0 || weightKg <= 0.0) return 0.0
        return if (reps == 1) weightKg else weightKg * (1.0 + reps / 30.0)
    }

    fun calculateOneRepMaxBrzycki(weightKg: Double, reps: Int): Double {
        if (reps <= 0 || reps >= 37 || weightKg <= 0.0) return 0.0
        return if (reps == 1) weightKg else weightKg * (36.0 / (37.0 - reps))
    }

    fun calculateBmi(weightKg: Double, heightCm: Double): Double {
        if (heightCm <= 0.0) return 0.0
        val heightM = heightCm / 100.0
        return weightKg / (heightM * heightM)
    }

    fun calculateDailyCalories(
        gender: String, age: Int, heightCm: Double, weightKg: Double,
        activityFactor: Double, goalType: String
    ): Int {
        val sexOffset = if (gender == "MALE") 5.0 else -161.0
        val bmr = 10.0 * weightKg + 6.25 * heightCm - 5.0 * age + sexOffset
        val tdee = bmr * activityFactor
        val goalMultiplier = when (goalType) {
            "BULK" -> 1.15   // Набор мышечной массы
            "CUT" -> 0.85    // Снижение веса
            else -> 1.0      // Поддержание формы
        }
        return (tdee * goalMultiplier).toInt()
    }
}
```

### `PoseRepetitionAnalyzer.kt` (пакет `kz.zkatu.fitcoachai.ai`):
```kotlin
class PoseRepetitionAnalyzer {
    enum class Phase { STANDING, DESCENDING, BOTTOM_REACHED }
    private var currentPhase = Phase.STANDING
    var repCount = 0
        private set

    fun reset() {
        currentPhase = Phase.STANDING
        repCount = 0
    }

    fun calculateAngle(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float): Double {
        val rad = kotlin.math.atan2(cy - by, cx - bx) - kotlin.math.atan2(ay - by, ax - bx)
        var deg = kotlin.math.abs(rad * 180.0 / kotlin.math.PI)
        if (deg > 180.0) deg = 360.0 - deg
        return deg
    }

    fun processKneeAngle(kneeAngle: Double, torsoAngle: Double): String {
        var feedback = "Техника корректна"
        when (currentPhase) {
            Phase.STANDING -> if (kneeAngle < 155.0) currentPhase = Phase.DESCENDING
            Phase.DESCENDING -> {
                if (torsoAngle < 45.0) feedback = "Ошибка: чрезмерный наклон корпуса вперёд"
                if (kneeAngle < 95.0) currentPhase = Phase.BOTTOM_REACHED
                else if (kneeAngle > 160.0) {
                    currentPhase = Phase.STANDING
                    feedback = "Ошибка: недостаточная глубина приседа"
                }
            }
            Phase.BOTTOM_REACHED -> {
                if (kneeAngle > 160.0) {
                    repCount++
                    currentPhase = Phase.STANDING
                }
            }
        }
        return feedback
    }

    fun processElbowAngle(elbowAngle: Double): String {
        var feedback = "Техника корректна"
        when (currentPhase) {
            Phase.STANDING -> if (elbowAngle < 155.0) currentPhase = Phase.DESCENDING
            Phase.DESCENDING -> {
                if (elbowAngle < 90.0) currentPhase = Phase.BOTTOM_REACHED
                else if (elbowAngle > 160.0) {
                    currentPhase = Phase.STANDING
                    feedback = "Ошибка: неполная амплитуда опускания"
                }
            }
            Phase.BOTTOM_REACHED -> {
                if (elbowAngle > 160.0) {
                    repCount++
                    currentPhase = Phase.STANDING
                }
            }
        }
        return feedback
    }
}
```