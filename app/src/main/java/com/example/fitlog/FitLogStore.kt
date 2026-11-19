package com.example.fitlog

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

internal class FitLogStore(private val context: Context) {
    // shortcut: rewrites the full log on save; migrate to a database as the log grows.
    private val preferences = context.getSharedPreferences("fitlog_entries", Context.MODE_PRIVATE)

    var weightUnit: WeightUnit
        get() = if (preferences.getBoolean("use_pounds", false)) WeightUnit.LB else WeightUnit.KG
        set(value) {
            preferences.edit().putBoolean("use_pounds", value == WeightUnit.LB).apply()
        }

    fun activeWorkout(): JSONObject? =
        preferences.getString("active_workout", null)?.let(::JSONObject)

    fun startWorkout(routine: String?) {
        if (activeWorkout() != null) return
        saveActiveWorkout(JSONObject().apply {
            put("started", System.currentTimeMillis())
            put("routine", routine.orEmpty())
            put("exercises", JSONArray())
            startClock(this)
        })
    }

    fun elapsedWorkoutTime(workout: JSONObject): Long {
        val elapsed = workout.optLong("elapsed")
        if (!workout.has("running_since")) return elapsed
        val currentBoot = bootCount
        val runningTime = if (currentBoot >= 0 && workout.optInt("boot", -1) == currentBoot) {
            SystemClock.elapsedRealtime() - workout.getLong("running_since")
        } else {
            System.currentTimeMillis() - workout.getLong("running_wall_time")
        }
        return elapsed + runningTime.coerceAtLeast(0)
    }

    fun toggleWorkoutClock() {
        val workout = activeWorkout() ?: return
        if (workout.has("running_since")) {
            workout.put("elapsed", elapsedWorkoutTime(workout))
            workout.remove("running_since")
        } else {
            startClock(workout)
        }
        saveActiveWorkout(workout)
    }

    fun addWorkoutExercise(entry: JSONObject) {
        val workout = activeWorkout() ?: return
        workout.getJSONArray("exercises").put(entry)
        saveActiveWorkout(workout)
    }

    fun finishWorkout(): Boolean {
        val workout = activeWorkout() ?: return false
        val exercises = workout.getJSONArray("exercises")
        if (exercises.length() == 0) return false
        val duration = elapsedWorkoutTime(workout)
        val history = JSONArray(preferences.getString(WORKOUTS, "[]"))
        repeat(exercises.length()) { index ->
            history.put(exercises.getJSONObject(index)
                .put("date", workout.getLong("started"))
                .put("duration_ms", duration))
        }
        // Commit both keys together so a completed session cannot be saved twice after restart.
        preferences.edit().putString(WORKOUTS, history.toString()).remove("active_workout").apply()
        return true
    }

    fun discardWorkout() {
        preferences.edit().remove("active_workout").apply()
    }

    private val bootCount get() =
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)

    private fun startClock(workout: JSONObject) {
        workout.put("running_since", SystemClock.elapsedRealtime())
        workout.put("running_wall_time", System.currentTimeMillis())
        workout.put("boot", bootCount)
    }

    private fun saveActiveWorkout(workout: JSONObject) {
        preferences.edit().putString("active_workout", workout.toString()).apply()
    }

    fun entries(key: String): List<JSONObject> {
        val array = JSONArray(preferences.getString(key, "[]"))
        return List(array.length()) { array.getJSONObject(it) }
    }

    /** Keeps a caller-chosen `date` (a meal logged for another day); new optional fields are read with opt*. */
    fun append(key: String, entry: JSONObject) {
        val array = JSONArray(preferences.getString(key, "[]"))
        if (!entry.has("date")) entry.put("date", System.currentTimeMillis())
        array.put(entry)
        preferences.edit().putString(key, array.toString()).apply()
    }

    fun remove(key: String, date: Long) {
        val kept = entries(key).filterNot { it.getLong("date") == date }
        preferences.edit().putString(key, JSONArray(kept).toString()).apply()
    }

    fun mealsOn(day: Long): List<JSONObject> {
        val start = startOfDay(day)
        return entries(MEALS).filter { startOfDay(it.getLong("date")) == start }
    }

    /** Planned sessions sorted by start time. */
    fun sessions(): List<JSONObject> = entries(SCHEDULE).sortedBy { it.getLong("date") }

    fun goal(nutrient: String): Double? =
        preferences.getString("goal_$nutrient", null)?.toDoubleOrNull()?.takeIf { it > 0 }

    fun setGoals(goals: Map<String, Double?>) {
        val editor = preferences.edit()
        goals.forEach { (nutrient, value) ->
            if (value == null || value <= 0) editor.remove("goal_$nutrient")
            else editor.putString("goal_$nutrient", value.toString())
        }
        editor.apply()
    }

    companion object {
        const val MEALS = "meals"
        const val WORKOUTS = "workouts"
        const val SCHEDULE = "schedule"
        val CATEGORIES = listOf("Breakfast", "Lunch", "Dinner", "Snack")

        fun total(meals: List<JSONObject>, nutrient: String) =
            meals.sumOf { it.optDouble(nutrient, 0.0) }

        fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        fun addDays(millis: Long, days: Int): Long = Calendar.getInstance().apply {
            timeInMillis = millis
            add(Calendar.DAY_OF_YEAR, days)
        }.timeInMillis

        /** Default meal category for a time of day; legacy meals without one show as "Other". */
        fun categoryFor(millis: Long): String =
            when (Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)) {
                in 4..10 -> "Breakfast"
                in 11..15 -> "Lunch"
                in 16..21 -> "Dinner"
                else -> "Snack"
            }
    }
}
