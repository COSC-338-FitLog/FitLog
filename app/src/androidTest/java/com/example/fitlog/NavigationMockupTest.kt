package com.example.fitlog

import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.hasErrorText
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.material.bottomnavigation.BottomNavigationView
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationMockupTest {
    @Before
    fun clearLoggedEntries() {
        ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("fitlog_entries", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun timedWorkoutPausesResumesAndSavesDuration() {
        val store = FitLogStore(ApplicationProvider.getApplicationContext<Context>())
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withText("Start workout")).perform(scrollTo(), click())
            onView(withText("Pause")).perform(click())
            onView(withText("Resume")).check(matches(isDisplayed()))
            val pausedElapsed = store.elapsedWorkoutTime(requireNotNull(store.activeWorkout()))
            scenario.recreate()
            assertEquals(pausedElapsed, store.elapsedWorkoutTime(requireNotNull(store.activeWorkout())))
            onView(withText("Resume")).perform(click())
            pressBack()
            onView(withText("Resume workout")).perform(scrollTo(), click())
            onView(withText("Pause")).check(matches(isDisplayed()))
            onView(withId(R.id.input_exercise)).perform(scrollTo(), replaceText("Squat"), closeSoftKeyboard())
            onView(withId(R.id.input_sets)).perform(scrollTo(), replaceText("3"), closeSoftKeyboard())
            onView(withId(R.id.input_reps)).perform(scrollTo(), replaceText("8"), closeSoftKeyboard())
            onView(withId(R.id.input_weight)).perform(scrollTo(), replaceText("20"), closeSoftKeyboard())
            onView(withText("Add exercise")).perform(click())
            onView(withText("Finish workout")).perform(click())
            onView(withText("Save workout")).inRoot(isDialog()).perform(click())
            onView(withId(R.id.nav_progress)).perform(click())
            onView(withId(R.id.history_detail)).check(matches(withText(containsString("Squat"))))
            onView(withId(R.id.history_detail)).check(matches(withText(containsString("Duration:"))))
            assertTrue(store.entries(FitLogStore.WORKOUTS).single().getLong("duration_ms") > 0)
            assertNull(store.activeWorkout())
        }
    }

    @Test
    fun workoutUnitsConvertExistingWeightsAndPersist() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FitLogStore(context).append(FitLogStore.WORKOUTS, org.json.JSONObject()
            .put("name", "Bench press").put("sets", 3).put("reps", 8).put("weight", 20.0))

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.nav_workouts)).perform(click())
            onView(withText("Weight unit: Kilograms (kg)")).perform(click())
            onView(withText("Pounds (lb)")).inRoot(isDialog()).perform(click())
            scenario.recreate()
            onView(withText("Weight unit: Pounds (lb)")).check(matches(isDisplayed()))
            onView(withId(R.id.nav_progress)).perform(click())
            onView(withId(R.id.best_set_value)).check(matches(withText(containsString("44.1 lb"))))
            onView(withId(R.id.history_weight)).check(matches(withText(containsString("44.1 lb"))))
            onView(withId(R.id.chart_weight_unit)).check(matches(withText("lb")))

            onView(withId(R.id.nav_workouts)).perform(click())
            onView(withId(R.id.log_workout)).perform(click())
            onView(withId(R.id.input_exercise)).perform(replaceText("Bench press"), closeSoftKeyboard())
            onView(withId(R.id.input_sets)).perform(replaceText("3"), closeSoftKeyboard())
            onView(withId(R.id.input_reps)).perform(replaceText("8"), closeSoftKeyboard())
            onView(withId(R.id.input_weight)).perform(replaceText("100"), closeSoftKeyboard())
            onView(withId(R.id.save_workout)).perform(click())
            onView(withText("Weight unit: Pounds (lb)")).perform(click())
            onView(withText("Kilograms (kg)")).inRoot(isDialog()).perform(click())
            onView(withId(R.id.nav_progress)).perform(click())
            onView(withId(R.id.best_set_value)).check(matches(withText(containsString("45.4 kg"))))
        }
    }

    @Test
    fun homeShortcutsOpenFormsAndReturnHome() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.home_log_workout)).perform(scrollTo(), click())
            onView(withId(R.id.input_exercise)).check(matches(isDisplayed()))
            onView(withId(R.id.bottom_navigation)).check(matches(not(isDisplayed())))
            onView(withId(R.id.form_back)).perform(click())
            onView(withId(R.id.home_add_meal)).perform(scrollTo(), click())
            onView(withId(R.id.input_meal_name)).check(matches(isDisplayed()))
            pressBack()
            onView(withId(R.id.home_title)).check(matches(isDisplayed()))
            onView(withId(R.id.home_nutrition_empty)).check(matches(isDisplayed()))
            onView(withId(R.id.home_view_nutrition)).perform(scrollTo(), click())
            onView(withId(R.id.add_meal)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun tabsShowTheirScreensAndRestoreSelection() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.home_title)).check(matches(isDisplayed()))
            val destinations = listOf(
                R.id.nav_workouts to R.id.goal_chips,
                R.id.nav_nutrition to R.id.add_meal,
                R.id.nav_progress to R.id.progress_range,
                R.id.nav_schedule to R.id.add_session,
                R.id.nav_home to R.id.home_title
            )
            destinations.forEach { (tab, content) ->
                onView(withId(tab)).perform(click())
                onView(withId(content)).check(matches(isDisplayed()))
                scenario.onActivity {
                    assertEquals(tab, it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId)
                }
            }
            onView(withId(R.id.nav_progress)).perform(click())
            scenario.recreate()
            onView(withId(R.id.chart_empty)).check(matches(isDisplayed()))
            scenario.onActivity {
                assertEquals(R.id.nav_progress, it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId)
            }
        }
    }

    @Test
    fun workoutFormRestoresDraftAndSaves() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.nav_workouts)).perform(click())
            onView(withId(R.id.log_workout)).perform(click())
            onView(withId(R.id.input_exercise)).perform(replaceText("Sample squat"), closeSoftKeyboard())
            onView(withId(R.id.input_sets)).perform(replaceText("3"), closeSoftKeyboard())
            onView(withId(R.id.input_reps)).perform(replaceText("8"), closeSoftKeyboard())
            onView(withId(R.id.input_weight)).perform(replaceText("20.5"), closeSoftKeyboard())
            onView(withId(R.id.input_notes)).perform(scrollTo(), replaceText("Felt strong"), closeSoftKeyboard())
            scenario.recreate()
            onView(withId(R.id.input_exercise)).check(matches(withText("Sample squat")))
            onView(withId(R.id.save_workout)).perform(click())
            onView(withText(R.string.workout_saved)).check(matches(isDisplayed()))
            onView(withText(R.string.workouts_intro)).check(matches(isDisplayed()))
            onView(withId(R.id.log_workout)).perform(click())
            onView(withId(R.id.input_exercise)).check(matches(isDisplayed()))
            pressBack()
            onView(withId(R.id.bottom_navigation)).check(matches(isDisplayed()))
            onView(withId(R.id.nav_progress)).perform(click())
            onView(withId(R.id.workout_history_entries))
                .check(matches(hasDescendant(withText(containsString("Sample squat")))))
            onView(withId(R.id.history_weight)).check(matches(withText(containsString("20.5 kg"))))
            onView(withId(R.id.best_set_value)).check(matches(withText(containsString("20.5 kg"))))
        }
    }

    @Test
    fun mealFormValidatesAndShowsSavedEntriesAfterRecreation() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.nav_nutrition)).perform(click())
            onView(withId(R.id.add_meal)).perform(click())
            onView(withId(R.id.save_meal)).perform(click())
            onView(withId(R.id.input_meal_name)).check(matches(hasErrorText("Enter a name")))
            onView(withId(R.id.input_meal_name)).perform(replaceText("Sample lunch"), closeSoftKeyboard())
            onView(withId(R.id.input_calories)).perform(scrollTo(), replaceText("400"), closeSoftKeyboard())
            onView(withId(R.id.input_protein)).perform(scrollTo(), replaceText("25"), closeSoftKeyboard())
            onView(withId(R.id.input_carbs)).perform(scrollTo(), replaceText("45"), closeSoftKeyboard())
            scenario.recreate()
            onView(withId(R.id.input_carbs)).check(matches(withText("45")))
            onView(withId(R.id.save_meal)).perform(click())
            onView(withId(R.id.input_fat)).check(matches(hasErrorText("Enter a number of zero or more")))
            onView(withId(R.id.input_fat)).perform(scrollTo(), replaceText("12"), closeSoftKeyboard())
            onView(withId(R.id.save_meal)).perform(click())
            onView(withText(R.string.meal_saved)).check(matches(isDisplayed()))
            scenario.recreate()
            onView(withId(R.id.add_meal)).perform(click())
            onView(withId(R.id.cancel_meal)).perform(click())
            onView(withId(R.id.bottom_navigation)).check(matches(isDisplayed()))
            onView(withId(R.id.nutrition_totals)).check(matches(withText(containsString("400 kcal"))))
            onView(withId(R.id.meal_group_header)).perform(scrollTo(), click())
            onView(withId(R.id.meal_group_items)).check(matches(withText(containsString("Sample lunch"))))
            onView(withId(R.id.next_day)).check(matches(not(isEnabled())))
        }
    }

    @Test
    fun goalsDriveTheCalorieRing() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.nav_nutrition)).perform(click())
            onView(withId(R.id.nutrition_goal)).check(matches(withText(R.string.no_goal)))
            onView(withId(R.id.nutrition_ring_group)).perform(click())
            onView(withId(R.id.goal_calories)).inRoot(isDialog()).perform(replaceText("2000"), closeSoftKeyboard())
            onView(withText(R.string.save)).inRoot(isDialog()).perform(click())
            onView(withId(R.id.nutrition_goal)).check(matches(withText(containsString("2,000"))))
            onView(withId(R.id.nutrition_percent)).check(matches(withText("0%")))
        }
    }

    @Test
    fun scheduleSelectionSurvivesRecreationAndPlansSessions() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.nav_schedule)).perform(click())
            onView(withId(R.id.schedule_day)).check(matches(withText(R.string.today)))
            onView(withId(R.id.day_empty)).check(matches(isDisplayed()))
            onView(withId(R.id.add_session)).perform(click())
            onView(withText(containsString("Lower Body Strength"))).inRoot(isDialog()).perform(click())
            onView(withId(com.google.android.material.R.id.material_timepicker_ok_button)).perform(click())
            onView(withId(R.id.session_name)).check(matches(withText("Lower Body Strength")))
            onView(withId(R.id.next_week)).perform(click())
            onView(withId(R.id.day_empty)).check(matches(isDisplayed()))
            scenario.recreate()
            onView(withId(R.id.day_empty)).check(matches(isDisplayed()))
            onView(withId(R.id.previous_week)).perform(click())
            onView(withId(R.id.session_name)).check(matches(withText("Lower Body Strength")))
        }
    }
}
