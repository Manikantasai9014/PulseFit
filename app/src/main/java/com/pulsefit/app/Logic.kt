package com.pulsefit.app

import java.time.LocalDate

val gymPlan = mapOf(
    "Chest" to listOf("Bench press", "Incline dumbbell press", "Cable fly"),
    "Back" to listOf("Lat pulldown", "Barbell row", "Seated cable row"),
    "Shoulders" to listOf("Overhead press", "Lateral raise", "Face pull"),
    "Biceps" to listOf("Barbell curl", "Hammer curl", "Preacher curl"),
    "Triceps" to listOf("Pushdown", "Dips", "Overhead extension"),
    "Legs" to listOf("Squat", "Leg press", "Romanian deadlift"),
    "Abs" to listOf("Plank", "Hanging knee raise", "Cable crunch"),
)

val homePlan = mapOf(
    "Full Body" to listOf("Squats", "Push-ups", "Mountain climbers"),
    "HIIT" to listOf("High knees", "Burpees", "Jump squats"),
    "Core" to listOf("Plank", "Bicycle crunch", "Dead bug"),
    "Yoga" to listOf("Sun salutation", "Warrior pose", "Tree pose"),
)

/** Days in a row the habit was done, counting back from today (or yesterday if today is still open). */
fun streak(dates: Set<String>, today: LocalDate): Int {
    var day = if (today.toString() in dates) today else today.minusDays(1)
    var count = 0
    while (day.toString() in dates) { count++; day = day.minusDays(1) }
    return count
}

fun bmi(kg: Double, cm: Double): Double? =
    if (kg > 0 && cm > 0) kg / ((cm / 100) * (cm / 100)) else null

fun waterGoal(kg: Double): Int = if (kg > 0) (kg * 35).toInt() else 2500

/** Simple rule-based coach. Works offline; no AI service yet. */
fun coachTips(state: UiState): List<String> {
    val tips = mutableListOf<String>()
    val left = state.waterGoal - state.waterToday
    tips += if (left > 0) "Drink $left ml more water today." else "Water goal reached. Well done."
    val last = state.workouts.firstOrNull()?.category
    val order = gymPlan.keys.toList()
    val next = order[(order.indexOf(last) + 1) % order.size]
    tips += if (state.workouts.any { it.date == state.today.toString() }) "You trained today. Rest and sleep well."
        else "Next gym session: $next."
    val open = state.habits.count { !it.doneToday }
    if (open > 0) tips += "$open habit(s) still open today."
    return tips
}

/** Muscle groups that a logged workout category works. */
fun musclesFor(category: String): Set<String> = when (category) {
    "Full Body" -> setOf("Chest", "Legs", "Abs", "Shoulders")
    "HIIT" -> setOf("Legs", "Abs")
    "Core" -> setOf("Abs")
    "Yoga" -> setOf("Legs", "Back", "Shoulders")
    else -> setOf(category)
}

/** Rough estimate at moderate effort (5 MET). */
fun calories(seconds: Int, kg: Double): Int = (5 * 3.5 * kg / 200 * seconds / 60).toInt()
