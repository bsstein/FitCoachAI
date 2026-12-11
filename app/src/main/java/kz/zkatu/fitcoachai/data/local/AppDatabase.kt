package kz.zkatu.fitcoachai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import kz.zkatu.fitcoachai.data.local.dao.AchievementDao
import kz.zkatu.fitcoachai.data.local.dao.BodyMetricDao
import kz.zkatu.fitcoachai.data.local.dao.ExerciseDao
import kz.zkatu.fitcoachai.data.local.dao.ProgramExerciseDao
import kz.zkatu.fitcoachai.data.local.dao.UserDao
import kz.zkatu.fitcoachai.data.local.dao.WorkoutDao
import kz.zkatu.fitcoachai.data.local.dao.WorkoutProgramDao
import kz.zkatu.fitcoachai.data.local.dao.WorkoutSetDao
import kz.zkatu.fitcoachai.data.local.entity.AchievementEntity
import kz.zkatu.fitcoachai.data.local.entity.ExerciseEntity
import kz.zkatu.fitcoachai.data.local.entity.ProgramExerciseEntity
import kz.zkatu.fitcoachai.data.local.entity.WorkoutProgramEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        kz.zkatu.fitcoachai.data.local.entity.UserEntity::class,
        ExerciseEntity::class,
        WorkoutProgramEntity::class,
        ProgramExerciseEntity::class,
        kz.zkatu.fitcoachai.data.local.entity.WorkoutEntity::class,
        kz.zkatu.fitcoachai.data.local.entity.WorkoutSetEntity::class,
        kz.zkatu.fitcoachai.data.local.entity.BodyMetricEntity::class,
        AchievementEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutProgramDao(): WorkoutProgramDao
    abstract fun programExerciseDao(): ProgramExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun workoutSetDao(): WorkoutSetDao
    abstract fun bodyMetricDao(): BodyMetricDao
    abstract fun achievementDao(): AchievementDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        private val databaseScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun getInstance(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "fitcoach.db")
                .addCallback(object : Callback() {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        super.onCreate(db)
                        databaseScope.launch {
                            val database = INSTANCE
                            if (database != null) seedDatabase(database)
                        }
                    }
                })
                .fallbackToDestructiveMigration()
                .build()
                .also { INSTANCE = it }
        }

        private suspend fun seedDatabase(database: AppDatabase) = database.withTransaction {
            val exerciseIds = database.exerciseDao().insertAll(defaultExercises)
            val programIds = database.workoutProgramDao().insertAll(defaultPrograms)
            database.programExerciseDao().insertAll(defaultProgramExercises(programIds, exerciseIds))
            database.achievementDao().insertAll(defaultAchievements)
        }

        private val defaultExercises = listOf(
            // Ноги
            ExerciseEntity(name = "Приседания со штангой", muscleGroup = "Ноги", equipment = "Штанга", description = "Сядьте до параллели, удерживая колени по направлению носков.", aiSupported = true),
            ExerciseEntity(name = "Приседания с собственным весом", muscleGroup = "Ноги", equipment = "Свой вес", description = "Опускайтесь подконтрольно с ровной спиной.", aiSupported = true),
            ExerciseEntity(name = "Жим ногами в тренажёре", muscleGroup = "Ноги", equipment = "Тренажёр", description = "Опускайте платформу без отрыва таза от сиденья."),
            ExerciseEntity(name = "Румынская тяга со штангой", muscleGroup = "Ноги", equipment = "Штанга", description = "Отводите таз назад и сохраняйте лёгкий сгиб коленей."),
            ExerciseEntity(name = "Разгибания ног сидя в тренажёре", muscleGroup = "Ноги", equipment = "Тренажёр", description = "Разгибайте колени плавно, не отрывая таз от сиденья."),
            ExerciseEntity(name = "Сгибания ног лёжа в тренажёре", muscleGroup = "Ноги", equipment = "Тренажёр", description = "Сгибайте ноги без рывка, удерживая таз на скамье."),
            ExerciseEntity(name = "Подъёмы на носки стоя в тренажёре", muscleGroup = "Ноги", equipment = "Тренажёр", description = "Поднимайтесь на носки с полной амплитудой и контролем."),
            // Грудь
            ExerciseEntity(name = "Жим штанги лёжа", muscleGroup = "Грудь", equipment = "Штанга", description = "Лягте на скамью, сведите лопатки и выжмите штангу вверх."),
            ExerciseEntity(name = "Жим гантелей на наклонной скамье", muscleGroup = "Грудь", equipment = "Гантели", description = "Контролируемо опускайте гантели к верхней части груди и выжимайте вверх."),
            ExerciseEntity(name = "Жим в тренажёре сидя", muscleGroup = "Грудь", equipment = "Тренажёр", description = "Сохраняйте лопатки сведёнными и выжимайте рукояти без рывка."),
            ExerciseEntity(name = "Сведения рук в кроссовере / бабочке", muscleGroup = "Грудь", equipment = "Тренажёр", description = "Сводите руки перед грудью, сохраняя мягкий сгиб в локтях."),
            ExerciseEntity(name = "Отжимания от пола", muscleGroup = "Грудь", equipment = "Свой вес", description = "Держите корпус прямым, опускайтесь грудью к полу.", aiSupported = true),
            // Спина
            ExerciseEntity(name = "Подтягивания широким хватом", muscleGroup = "Спина", equipment = "Турник/Брусья", description = "Тянитесь грудью к перекладине, не раскачиваясь."),
            ExerciseEntity(name = "Тяга верхнего блока к груди", muscleGroup = "Спина", equipment = "Тренажёр", description = "Тяните рукоять к верхней части груди, сводя лопатки."),
            ExerciseEntity(name = "Тяга штанги в наклоне", muscleGroup = "Спина", equipment = "Штанга", description = "Сохраняйте нейтральную спину и тяните штангу к поясу."),
            ExerciseEntity(name = "Тяга горизонтального блока к поясу", muscleGroup = "Спина", equipment = "Тренажёр", description = "Тяните рукоять к поясу и сводите лопатки."),
            ExerciseEntity(name = "Тяга гантели в наклоне одной рукой", muscleGroup = "Спина", equipment = "Гантели", description = "Тяните локоть назад, не разворачивая корпус."),
            ExerciseEntity(name = "Гиперэкстензия", muscleGroup = "Спина", equipment = "Свой вес", description = "Разгибайте корпус до нейтрального положения без переразгибания."),
            // Плечи
            ExerciseEntity(name = "Армейский жим штанги стоя", muscleGroup = "Плечи", equipment = "Штанга", description = "Выжимайте штангу над головой, не прогибаясь в пояснице."),
            ExerciseEntity(name = "Жим гантелей сидя", muscleGroup = "Плечи", equipment = "Гантели", description = "Выжимайте гантели по дуге над плечами."),
            ExerciseEntity(name = "Махи гантелями в стороны", muscleGroup = "Плечи", equipment = "Гантели", description = "Поднимайте руки до уровня плеч без раскачивания."),
            ExerciseEntity(name = "Тяга штанги к подбородку", muscleGroup = "Плечи", equipment = "Штанга", description = "Тяните штангу вдоль корпуса, сохраняя контроль плеч."),
            ExerciseEntity(name = "Обратные разведения в тренажёре", muscleGroup = "Плечи", equipment = "Тренажёр", description = "Сводите лопатки, разводя рукояти назад для задней дельты."),
            // Руки
            ExerciseEntity(name = "Подъём штанги на бицепс стоя", muscleGroup = "Руки", equipment = "Штанга", description = "Сгибайте локти без движения плечами."),
            ExerciseEntity(name = "Подъём гантелей на бицепс («Молотки»)", muscleGroup = "Руки", equipment = "Гантели", description = "Поднимайте гантели нейтральным хватом без раскачивания."),
            ExerciseEntity(name = "Французский жим лёжа", muscleGroup = "Руки", equipment = "Штанга", description = "Сгибайте руки в локтях, удерживая плечи неподвижными."),
            ExerciseEntity(name = "Разгибания рук на верхнем блоке", muscleGroup = "Руки", equipment = "Тренажёр", description = "Прижимайте локти к корпусу и полностью разгибайте руки."),
            ExerciseEntity(name = "Отжимания на брусьях (акцент на трицепс)", muscleGroup = "Руки", equipment = "Турник/Брусья", description = "Опускайтесь плавно, удерживая корпус ближе к вертикали."),
            // Пресс
            ExerciseEntity(name = "Скручивания на полу", muscleGroup = "Пресс", equipment = "Свой вес", description = "Скручивайте корпус за счёт мышц живота."),
            ExerciseEntity(name = "Подъём ног в висе", muscleGroup = "Пресс", equipment = "Турник/Брусья", description = "Поднимайте ноги без раскачивания тела."),
            ExerciseEntity(name = "Планка", muscleGroup = "Пресс", equipment = "Свой вес", description = "Удерживайте прямую линию от плеч до пяток; считайте секунды как повторы."),
            ExerciseEntity(name = "Скручивания в блочном тренажёре", muscleGroup = "Пресс", equipment = "Тренажёр", description = "Скручивайте грудную клетку к тазу с округлением спины.")
        )

        private val defaultPrograms = listOf(
            WorkoutProgramEntity(title = "Full Body (3 дня в неделю)", description = "Тренировка всего тела через день.", difficulty = "Начальный", reminderDays = "1,3,5"),
            WorkoutProgramEntity(title = "Верх / Низ (4 дня в неделю)", description = "Чередование тренировок верха и низа тела.", difficulty = "Средний", reminderDays = "1,2,4,5"),
            WorkoutProgramEntity(title = "Тяни / Толкай / Ноги (PPL)", description = "Классический трёхдневный сплит.", difficulty = "Продвинутый", reminderDays = "1,3,5")
        )

        private fun defaultProgramExercises(programIds: List<Long>, exerciseIds: List<Long>): List<ProgramExerciseEntity> {
            fun entry(program: Int, day: Int, order: Int, exercise: Int, sets: Int = 3, reps: Int = 10) =
                ProgramExerciseEntity(programId = programIds[program], exerciseId = exerciseIds[exercise], dayNumber = day, orderIndex = order, targetSets = sets, targetReps = reps)
            return listOf(
                // Full Body — дни 1–3
                entry(0, 1, 1, 0, 4, 8), entry(0, 1, 2, 7, 4, 8), entry(0, 1, 3, 13, 3, 10), entry(0, 1, 4, 19, 3, 10), entry(0, 1, 5, 23, 3, 12), entry(0, 1, 6, 28, 3, 15),
                entry(0, 2, 1, 3, 4, 8), entry(0, 2, 2, 8, 3, 10), entry(0, 2, 3, 15, 3, 10), entry(0, 2, 4, 20, 3, 15), entry(0, 2, 5, 26, 3, 12), entry(0, 2, 6, 29, 3, 12),
                entry(0, 3, 1, 2, 4, 10), entry(0, 3, 2, 12, 3, 8), entry(0, 3, 3, 9, 3, 10), entry(0, 3, 4, 5, 3, 12), entry(0, 3, 5, 24, 3, 12), entry(0, 3, 6, 31, 3, 15),
                // Верх / Низ — дни 1–4
                entry(1, 1, 1, 7, 4, 8), entry(1, 1, 2, 14, 4, 8), entry(1, 1, 3, 19, 3, 10), entry(1, 1, 4, 13, 3, 10), entry(1, 1, 5, 23, 3, 12), entry(1, 1, 6, 26, 3, 12),
                entry(1, 2, 1, 0, 4, 8), entry(1, 2, 2, 3, 3, 10), entry(1, 2, 3, 4, 3, 12), entry(1, 2, 4, 5, 3, 12), entry(1, 2, 5, 6, 4, 15), entry(1, 2, 6, 29, 3, 12),
                entry(1, 3, 1, 8, 4, 10), entry(1, 3, 2, 12, 4, 8), entry(1, 3, 3, 18, 3, 8), entry(1, 3, 4, 15, 3, 12), entry(1, 3, 5, 20, 3, 15), entry(1, 3, 6, 25, 3, 12),
                entry(1, 4, 1, 2, 4, 10), entry(1, 4, 2, 5, 4, 12), entry(1, 4, 3, 4, 3, 15), entry(1, 4, 4, 17, 3, 15), entry(1, 4, 5, 6, 4, 15), entry(1, 4, 6, 31, 3, 15),
                // Тяни / Толкай / Ноги — дни 1–3
                entry(2, 1, 1, 7, 4, 8), entry(2, 1, 2, 8, 3, 10), entry(2, 1, 3, 10, 3, 12), entry(2, 1, 4, 18, 3, 8), entry(2, 1, 5, 20, 4, 15), entry(2, 1, 6, 26, 3, 12),
                entry(2, 2, 1, 12, 4, 8), entry(2, 2, 2, 14, 4, 8), entry(2, 2, 3, 15, 3, 10), entry(2, 2, 4, 22, 3, 15), entry(2, 2, 5, 23, 3, 12), entry(2, 2, 6, 24, 3, 12),
                entry(2, 3, 1, 0, 4, 8), entry(2, 3, 2, 2, 3, 10), entry(2, 3, 3, 3, 3, 10), entry(2, 3, 4, 4, 3, 12), entry(2, 3, 5, 5, 3, 12), entry(2, 3, 6, 6, 4, 15), entry(2, 3, 7, 29, 3, 15)
            )
        }

        private val defaultAchievements = listOf(
            AchievementEntity(code = "FIRST_WORKOUT", title = "Первая тренировка", description = "Завершите первую тренировку."),
            AchievementEntity(code = "STREAK_5", title = "Серия из 5 тренировок", description = "Тренируйтесь пять дней подряд."),
            AchievementEntity(code = "STREAK_10", title = "Серия из 10 тренировок", description = "Тренируйтесь десять дней подряд."),
            AchievementEntity(code = "TONNAGE_10K", title = "Тоннаж 10 000 кг", description = "Наберите суммарный тоннаж 10 000 кг."),
            AchievementEntity(code = "NEW_PR", title = "Новый личный рекорд (1ПМ)", description = "Установите новый личный рекорд.")
        )
    }
}
