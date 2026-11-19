package com.example.fitlog

internal enum class Goal { STRENGTH, GENERAL, ENDURANCE }

internal data class Routine(
    val name: String,
    val goal: Goal,
    val focus: String,
    val minutes: Int,
    val exercises: List<String>,
    val photo: Int?,
    val icon: Int
)

// Built-in routine catalog shown on Workouts and offered when planning a session.
internal val ROUTINES = listOf(
    Routine(
        "Upper Body Strength", Goal.STRENGTH, "Chest · Back · Shoulders · Arms", 45,
        listOf("Bench press", "Bent-over row", "Overhead press", "Lat pulldown",
            "Incline dumbbell press", "Seated cable row", "Biceps curl", "Triceps pushdown"),
        R.drawable.photo_upper_wide, R.drawable.ic_workouts
    ),
    Routine(
        "Lower Body Strength", Goal.STRENGTH, "Quads · Hamstrings · Glutes · Calves", 50,
        listOf("Back squat", "Romanian deadlift", "Bulgarian split squat", "Leg press",
            "Hip thrust", "Leg curl", "Leg extension", "Walking lunge", "Calf raise"),
        R.drawable.photo_lower_wide, R.drawable.ic_workouts
    ),
    Routine(
        "Full Body Circuit", Goal.GENERAL, "Full body · Conditioning", 40,
        listOf("Goblet squat", "Push-up", "Dumbbell row", "Reverse lunge", "Plank", "Kettlebell swing"),
        R.drawable.workout_banner, R.drawable.ic_heart
    ),
    Routine(
        "Mobility & Recovery", Goal.GENERAL, "Hips · Spine · Shoulders", 30,
        listOf("Cat-cow", "Hip flexor stretch", "Thoracic rotation", "World's greatest stretch", "Foam rolling"),
        null, R.drawable.ic_heart
    ),
    Routine(
        "Cardio Intervals", Goal.ENDURANCE, "Heart rate · Speed", 30,
        listOf("Warm-up jog", "8 × 1 min hard effort", "8 × 1 min easy recovery", "Cool-down walk"),
        null, R.drawable.ic_activity
    ),
    Routine(
        "Steady Endurance Ride", Goal.ENDURANCE, "Aerobic base", 60,
        listOf("10 min easy spin", "40 min steady zone 2", "10 min cool-down"),
        null, R.drawable.ic_activity
    )
)

internal fun routineNamed(name: String?) = ROUTINES.firstOrNull { it.name.equals(name, ignoreCase = true) }
