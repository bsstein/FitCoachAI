package kz.zkatu.fitcoachai.domain

import kz.zkatu.fitcoachai.data.local.entity.ExerciseEntity
import kotlin.random.Random

/** Local generator with randomized tie-breaks; it never uses network data. */
class AiWorkoutGenerator {
    data class Request(
        val goalType: String,
        val availableEquipment: Set<String> = emptySet(),
        val musclesTrainedInLast48Hours: Set<String> = emptySet(),
        val focus: String = "Всё тело",
        val exerciseCount: Int = 5
    )

    data class PlannedExercise(val exercise: ExerciseEntity, val targetSets: Int, val targetReps: Int)
    data class GeneratedWorkout(val title: String, val exercises: List<PlannedExercise>, val rationale: String)

    fun generate(request: Request, catalog: List<ExerciseEntity>): GeneratedWorkout {
        val explicitFocus = request.focus.takeUnless { it == "Всё тело" }
        val allowed = catalog.filter { exercise ->
            (request.availableEquipment.isEmpty() || exercise.equipment in request.availableEquipment) &&
                (exercise.muscleGroup !in request.musclesTrainedInLast48Hours || exercise.muscleGroup == explicitFocus)
        }
        val scored = allowed.shuffled().sortedByDescending { exercise ->
            Random.nextInt(0, 3) +
                (if (exercise.muscleGroup == explicitFocus) 30 else 0)
        }
        val balanced = scored.groupBy { it.muscleGroup }.values.shuffled().mapNotNull { it.firstOrNull() }
        val selected = (balanced + scored.filterNot { candidate -> balanced.any { it.id == candidate.id } }).take(request.exerciseCount)
        val (sets, reps) = when (request.goalType) { "BULK" -> 4 to 9; "CUT" -> 3 to 14; else -> 3 to 11 }
        val rationale = buildList {
            add("Учтены цель и доступный инвентарь")
            explicitFocus?.let { add("акцент: $it") }
            if (request.musclesTrainedInLast48Hours.isNotEmpty() && explicitFocus == null) add("исключены недавно нагруженные мышцы")
        }.joinToString("; ")
        return GeneratedWorkout("ИИ-тренировка: ${explicitFocus ?: "всё тело"}", selected.map { PlannedExercise(it, sets, reps) }, rationale)
    }
}
