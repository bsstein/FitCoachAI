package kz.zkatu.fitcoachai.ai

import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.atan2

enum class BiomechanicsMode(val title: String, val explanation: String, val cameraHint: String, val examples: List<String>) {
    KNEE_DOMINANT("Колено-доминантные", "Упражнения, где основное движение происходит в коленном суставе (приседания со штангой и без веса, выпады, жим ногами, разгибания ног). Главная нагрузка идёт на квадрицепсы и ягодицы.", "Встаньте боком в 2–2,5 м: в кадре должны быть таз, колени и стопы.", listOf("Приседания со штангой", "Жим ногами в тренажёре")),
    HIP_DOMINANT("Тазово-доминантные", "Движения за счёт сгибания и разгибания в тазобедренном суставе с отведением таза назад (румынская тяга, становая тяга, гиперэкстензия, сгибания ног). Работают бицепс бедра, ягодицы и разгибатели спины.", "Встаньте боком в 2–2,5 м, чтобы были видны плечо, таз и колени.", listOf("Румынская тяга со штангой", "Гиперэкстензия")),
    HORIZONTAL_PUSH("Горизонтальный жим", "Толкающие движения руками вперёд от корпуса (отжимания от пола, жим штанги лёжа, жим гантелей на наклонной скамье). Развивают грудные мышцы, передние дельты и трицепс.", "Поставьте телефон сбоку или под углом 45°, чтобы были видны плечо, локоть и кисть.", listOf("Отжимания от пола", "Жим штанги лёжа")),
    VERTICAL_PUSH("Вертикальный жим", "Толкающие движения руками вертикально вверх над головой (армейский жим стоя, жим гантелей сидя, махи в стороны). Основная нагрузка приходится на дельтовидные мышцы и трицепс.", "Встаньте в 1,5–2 м: плечи, локти и кисти должны помещаться в кадр.", listOf("Армейский жим штанги стоя", "Жим гантелей сидя")),
    HORIZONTAL_PULL("Горизонтальная тяга", "Тянущие движения снаряда к животу или поясу в горизонтальной плоскости (тяга штанги в наклоне, тяга горизонтального блока, тяга гантели к поясу). Прорабатывают толщину спины и задние дельты.", "Встаньте боком или под углом 45°, чтобы были видны плечо, локоть и кисть.", listOf("Тяга штанги в наклоне", "Тяга горизонтального блока к поясу")),
    VERTICAL_PULL("Вертикальная тяга", "Тянущие движения сверху вниз в вертикальной плоскости (подтягивания широким хватом, тяга верхнего блока к груди). Развивают широчайшие мышцы спины и бицепс.", "Встаньте в 1,5–2 м: руки целиком должны помещаться в кадр.", listOf("Подтягивания широким хватом", "Тяга верхнего блока к груди")),
    ISOLATION("Изоляция", "Прицельные односуставные упражнения на отдельную мышечную группу (подъём на бицепс, молотки, французский жим, разгибания на трицепс, скручивания на пресс).", "Встаньте боком или под углом 45°, чтобы были видны плечо, локоть и запястье.", listOf("Подъём штанги на бицепс стоя", "Разгибания рук на верхнем блоке"))
}

/**
 * Single-joint, debounced repetition state machine. The caller supplies exactly one selected
 * body side per frame; invalid or low-confidence frames deliberately leave this state untouched.
 */
class PoseRepetitionAnalyzer {
    enum class Phase { STANDING, DESCENDING, BOTTOM_REACHED }

    private var currentPhase = Phase.STANDING
    private var smoothedAngle: Double? = null
    private var bottomFrames = 0
    private var lastRepTimeMs = Long.MIN_VALUE
    var repCount: Int = 0
        private set
    var currentAngle: Double? = null
        private set
    val phase: Phase get() = currentPhase

    fun reset() {
        currentPhase = Phase.STANDING
        smoothedAngle = null
        bottomFrames = 0
        lastRepTimeMs = Long.MIN_VALUE
        repCount = 0
        currentAngle = null
    }

    fun calculateAngle(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float): Double {
        val radians = atan2(cy - by, cx - bx) - atan2(ay - by, ax - bx)
        var degrees = abs(radians * 180.0 / Math.PI)
        if (degrees > 180.0) degrees = 360.0 - degrees
        return degrees
    }

    fun process(
        mode: BiomechanicsMode,
        rawAngle: Double,
        patternValid: Boolean = true,
        invalidFeedback: String = "Скорректируйте положение для выбранного паттерна",
        nowMs: Long = SystemClock.elapsedRealtime()
    ): String {
        if (!patternValid) return invalidFeedback
        val angle = smoothedAngle?.let { previous -> (previous + rawAngle) / 2.0 } ?: rawAngle
        smoothedAngle = angle
        currentAngle = angle
        val (bottomThreshold, returnThreshold) = when (mode) {
            BiomechanicsMode.KNEE_DOMINANT -> 115.0 to 148.0
            BiomechanicsMode.HIP_DOMINANT -> 130.0 to 152.0
            BiomechanicsMode.HORIZONTAL_PUSH, BiomechanicsMode.VERTICAL_PUSH, BiomechanicsMode.HORIZONTAL_PULL, BiomechanicsMode.VERTICAL_PULL -> 110.0 to 145.0
            BiomechanicsMode.ISOLATION -> 95.0 to 142.0
        }
        val cooldownPassed = lastRepTimeMs == Long.MIN_VALUE || nowMs - lastRepTimeMs >= COOLDOWN_MS
        when (currentPhase) {
            Phase.STANDING -> {
                if (cooldownPassed && angle < returnThreshold) {
                    currentPhase = Phase.DESCENDING
                    bottomFrames = 0
                    return "Контролируйте опускание"
                }
                return if (!cooldownPassed) "Зафиксируйте исходное положение" else "Готовы к повторению"
            }
            Phase.DESCENDING -> {
                if (angle < bottomThreshold) {
                    bottomFrames++
                    if (bottomFrames >= REQUIRED_BOTTOM_FRAMES) {
                        currentPhase = Phase.BOTTOM_REACHED
                        return "Нижняя точка зафиксирована"
                    }
                    return "Зафиксируйте нижнюю точку"
                }
                bottomFrames = 0
                if (angle > returnThreshold) {
                    currentPhase = Phase.STANDING
                    return "Недостаточная амплитуда движения"
                }
                return "Продолжайте движение"
            }
            Phase.BOTTOM_REACHED -> {
                if (angle > returnThreshold && cooldownPassed) {
                    repCount++
                    lastRepTimeMs = nowMs
                    currentPhase = Phase.STANDING
                    bottomFrames = 0
                    return "Повтор засчитан"
                }
                return "Вернитесь в исходное положение"
            }
        }
    }

    companion object {
        private const val REQUIRED_BOTTOM_FRAMES = 1
        private const val COOLDOWN_MS = 300L
    }
}

/** Coordinates are in the rotation-corrected camera image coordinate system. */
data class PoseLandmarkPoint(
    val type: Int,
    val x: Float,
    val y: Float,
    val confidence: Float
)

data class PoseFrame(
    val imageWidth: Int,
    val imageHeight: Int,
    val isFrontCamera: Boolean,
    val landmarks: List<PoseLandmarkPoint>
)

/** IDs are stable ML Kit pose landmark indices; keeping them here leaves the VM Android-free. */
object PoseLandmarkId {
    const val LEFT_SHOULDER = 11
    const val RIGHT_SHOULDER = 12
    const val LEFT_ELBOW = 13
    const val RIGHT_ELBOW = 14
    const val LEFT_WRIST = 15
    const val RIGHT_WRIST = 16
    const val LEFT_HIP = 23
    const val RIGHT_HIP = 24
    const val LEFT_KNEE = 25
    const val RIGHT_KNEE = 26
    const val LEFT_ANKLE = 27
    const val RIGHT_ANKLE = 28
}
