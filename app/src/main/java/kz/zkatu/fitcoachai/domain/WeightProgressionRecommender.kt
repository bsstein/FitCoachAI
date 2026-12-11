package kz.zkatu.fitcoachai.domain

object WeightProgressionRecommender {
    data class CompletedSet(val weightKg: Double, val reps: Int, val rpe: Int)
    data class ExerciseSession(val targetRepsUpperBound: Int, val sets: List<CompletedSet>)
    data class Recommendation(val shouldIncrease: Boolean, val incrementKg: Double = 0.0, val message: String)

    /**
     * Recommends a change only when every set in each of the last two sessions reached
     * the programmed upper rep bound at RPE 8 or lower.
     */
    fun recommend(lastTwoSessions: List<ExerciseSession>, isBarbellCompound: Boolean): Recommendation {
        val qualifyingSessions = lastTwoSessions.take(2)
        val ready = qualifyingSessions.size == 2 && qualifyingSessions.all { session ->
            session.sets.isNotEmpty() && session.sets.all { it.reps >= session.targetRepsUpperBound && it.rpe <= 8 && it.weightKg > 0.0 }
        }
        if (!ready) return Recommendation(false, message = "Сохраните текущий рабочий вес")
        val increment = if (isBarbellCompound) 2.5 else 1.0
        return Recommendation(true, increment, "Добавьте +${increment.toString().replace('.', ',')} кг к рабочему весу")
    }
}
