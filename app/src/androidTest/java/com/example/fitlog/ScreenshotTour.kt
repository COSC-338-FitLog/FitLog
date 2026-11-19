package com.example.fitlog

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onIdle
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Calendar

/**
 * Captures every screen for visual review against docs/ui-redesign/references.
 * Skipped unless run with `-e screenshots <suffix>`; the fixture lives only in the test APK.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotTour {
    private val suffix = InstrumentationRegistry.getArguments().getString("screenshots")
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("fitlog_entries", Context.MODE_PRIVATE)

    @Before
    fun onlyWhenRequested() = assumeTrue(suffix != null)

    @Test
    fun populated() {
        seed()
        ActivityScenario.launch(MainActivity::class.java).use {
            shoot("home")
            listOf(R.id.nav_workouts to "workouts", R.id.nav_nutrition to "nutrition",
                R.id.nav_progress to "progress", R.id.nav_schedule to "schedule").forEach { (tab, name) ->
                onView(withId(tab)).perform(click()); shoot(name)
            }
            onView(withId(R.id.nav_workouts)).perform(click())
            onView(withId(R.id.log_workout)).perform(click())
            onView(withId(R.id.input_exercise)).perform(replaceText("Bench press"))
            onView(withId(R.id.input_sets)).perform(replaceText("3"))
            onView(withId(R.id.input_reps)).perform(replaceText("8"))
            onView(withId(R.id.input_weight)).perform(replaceText("60"), closeSoftKeyboard())
            shoot("log-workout")
            onView(withId(R.id.form_back)).perform(click())
            onView(withId(R.id.nav_nutrition)).perform(click())
            onView(withId(R.id.add_meal)).perform(click())
            onView(withId(R.id.input_meal_name)).perform(replaceText("Greek yogurt bowl"))
            onView(withId(R.id.input_calories)).perform(replaceText("420"))
            onView(withId(R.id.input_protein)).perform(replaceText("28"))
            onView(withId(R.id.input_carbs)).perform(replaceText("48"))
            onView(withId(R.id.input_fat)).perform(replaceText("13"), closeSoftKeyboard())
            shoot("add-meal")
        }
    }

    @Test
    fun empty() {
        prefs.edit().clear().commit()
        ActivityScenario.launch(MainActivity::class.java).use {
            shoot("empty-home")
            listOf(R.id.nav_workouts to "empty-workouts", R.id.nav_nutrition to "empty-nutrition",
                R.id.nav_progress to "empty-progress", R.id.nav_schedule to "empty-schedule").forEach { (tab, name) ->
                onView(withId(tab)).perform(click()); shoot(name)
            }
        }
    }

    private fun shoot(name: String) {
        onIdle()
        Thread.sleep(900)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val dir = File(context.getExternalFilesDir(null), "shots").apply { mkdirs() }
        File(dir, "$name-$suffix.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun seed() {
        val now = Calendar.getInstance()
        fun at(daysAgo: Int, hour: Int, minute: Int = 0) = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
        }.timeInMillis
        fun meal(name: String, category: String, hour: Int, kcal: Int, p: Int, c: Int, f: Int) = JSONObject()
            .put("name", name).put("category", category).put("date", at(0, hour))
            .put("calories", kcal).put("protein", p).put("carbs", c).put("fat", f)
        fun lift(name: String, daysAgo: Int, kg: Double, sets: Int = 3, reps: Int = 8) = JSONObject()
            .put("name", name).put("date", at(daysAgo, 18)).put("sets", sets).put("reps", reps).put("weight", kg)
        val weekStart = (now.clone() as Calendar).apply {
            while (get(Calendar.DAY_OF_WEEK) != firstDayOfWeek) add(Calendar.DAY_OF_YEAR, -1)
        }
        fun planned(name: String, offset: Int, hour: Int, minute: Int, minutes: Int) = JSONObject()
            .put("name", name).put("minutes", minutes).put("date", (weekStart.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset); set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
            }.timeInMillis)
        val today = ((now.get(Calendar.DAY_OF_WEEK) - now.firstDayOfWeek) + 7) % 7
        prefs.edit().clear()
            .putString("meals", JSONArray(listOf(
                meal("Greek yogurt bowl", "Breakfast", 8, 420, 28, 48, 13),
                meal("Chicken grain bowl", "Lunch", 13, 622, 46, 70, 16),
                meal("Protein shake", "Snack", 16, 498, 40, 52, 12)
            )).toString())
            .putString("workouts", JSONArray(listOf(
                lift("Bench press", 24, 55.0), lift("Back squat", 22, 80.0), lift("Bench press", 17, 60.0),
                lift("Bench press", 10, 62.0), lift("Back squat", 8, 85.0), lift("Bench press", 3, 65.0)
            )).toString())
            .putString("schedule", JSONArray(listOf(
                planned("Cardio Intervals", 0, 18, 0, 30),
                planned("Upper Body Strength", today, 17, 30, 45),
                planned("Lower Body Strength", (today + 2).coerceAtMost(6), 17, 30, 50),
                planned("Mobility & Recovery", 6, 10, 0, 30)
            ).distinctBy { it.getLong("date") }).toString())
            .putString("goal_calories", "2000").putString("goal_protein", "130")
            .putString("goal_carbs", "250").putString("goal_fat", "67")
            .commit()
    }
}
