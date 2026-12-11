package kz.zkatu.fitcoachai.domain

object FitnessCalculators {
    data class Macros(val proteinG: Int, val fatG: Int, val carbsG: Int)
    fun calculateTonnage(sets: List<Pair<Double, Int>>): Double = sets.sumOf { (weight, reps) -> weight * reps }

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

    fun calculateDailyCalories(gender: String, age: Int, heightCm: Double, weightKg: Double, activityFactor: Double, goalType: String): Int {
        val sexOffset = if (gender == "MALE") 5.0 else -161.0
        val bmr = 10.0 * weightKg + 6.25 * heightCm - 5.0 * age + sexOffset
        val goalMultiplier = when (goalType) { "BULK" -> 1.15; "CUT" -> 0.85; else -> 1.0 }
        return (bmr * activityFactor * goalMultiplier).toInt()
    }

    fun calculateMacros(weightKg: Double, dailyKcal: Int, goalType: String): Macros {
        val (proteinMultiplier, fatMultiplier, minimumCarbs) = when (goalType) {
            "BULK" -> Triple(1.8, 0.9, 100)
            "CUT" -> Triple(2.0, 0.8, 80)
            else -> Triple(1.6, 0.9, 100)
        }
        val protein = (weightKg * proteinMultiplier).toInt()
        val fat = (weightKg * fatMultiplier).toInt()
        val carbs = ((dailyKcal - (protein * 4 + fat * 9)) / 4).coerceAtLeast(minimumCarbs)
        return Macros(protein, fat, carbs)
    }
}
