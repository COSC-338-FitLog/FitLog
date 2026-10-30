package com.example.fitlog

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.material.bottomnavigation.BottomNavigationView
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationMockupTest {
    @Test
    fun tabsShowTheirScreensAndRestoreSelection() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withText(R.string.home_intro)).check(matches(isDisplayed()))
            val destinations = listOf(
                R.id.nav_workouts to R.string.workouts_intro,
                R.id.nav_nutrition to R.string.nutrition_intro,
                R.id.nav_progress to R.string.progress_intro,
                R.id.nav_schedule to R.string.schedule_intro,
                R.id.nav_home to R.string.home_intro
            )
            destinations.forEach { (tab, intro) ->
                onView(withId(tab)).perform(click())
                onView(withText(intro)).check(matches(isDisplayed()))
                scenario.onActivity {
                    assertEquals(tab, it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId)
                }
            }
            onView(withId(R.id.nav_progress)).perform(click())
            scenario.recreate()
            onView(withText(R.string.chart_placeholder)).check(matches(isDisplayed()))
            scenario.onActivity {
                assertEquals(R.id.nav_progress, it.findViewById<BottomNavigationView>(R.id.bottom_navigation).selectedItemId)
            }
        }
    }

    @Test
    fun workoutFormRestoresDraftAndReturnsWithoutSaving() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.nav_workouts)).perform(click())
            onView(withId(R.id.log_workout)).perform(scrollTo(), click())
            onView(withId(R.id.input_exercise)).perform(replaceText("Sample squat"), closeSoftKeyboard())
            onView(withId(R.id.input_sets)).perform(replaceText("3"), closeSoftKeyboard())
            onView(withId(R.id.input_reps)).perform(replaceText("8"), closeSoftKeyboard())
            onView(withId(R.id.input_weight)).perform(replaceText("20.5"), closeSoftKeyboard())
            scenario.recreate()
            onView(withId(R.id.input_exercise)).check(matches(withText("Sample squat")))
            onView(withId(R.id.save_workout)).perform(scrollTo(), click())
            onView(withText(R.string.not_implemented)).check(matches(isDisplayed()))
            onView(withText(android.R.string.ok)).perform(click())
            onView(withId(R.id.cancel_workout)).perform(scrollTo(), click())
            onView(withText(R.string.workouts_intro)).check(matches(isDisplayed()))
            onView(withId(R.id.log_workout)).perform(scrollTo(), click())
            pressBack()
            onView(withId(R.id.bottom_navigation)).check(matches(isDisplayed()))
            onView(withId(R.id.nav_progress)).perform(click())
            onView(withText(R.string.history_empty)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun mealFormHasAllFieldsAndBothReturnPaths() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.nav_nutrition)).perform(click())
            onView(withId(R.id.add_meal)).perform(scrollTo(), click())
            onView(withId(R.id.input_meal_name)).perform(replaceText("Sample lunch"), closeSoftKeyboard())
            onView(withId(R.id.input_calories)).perform(replaceText("400"), closeSoftKeyboard())
            onView(withId(R.id.input_protein)).perform(replaceText("25"), closeSoftKeyboard())
            onView(withId(R.id.input_carbs)).perform(scrollTo(), replaceText("45"), closeSoftKeyboard())
            onView(withId(R.id.input_fat)).perform(scrollTo(), replaceText("12"), closeSoftKeyboard())
            onView(withId(R.id.save_meal)).perform(scrollTo(), click())
            onView(withText(R.string.not_implemented)).check(matches(isDisplayed()))
            onView(withText(android.R.string.ok)).perform(click())
            pressBack()
            onView(withText(R.string.nutrition_intro)).check(matches(isDisplayed()))
            onView(withId(R.id.add_meal)).perform(scrollTo(), click())
            onView(withId(R.id.cancel_meal)).perform(scrollTo(), click())
            onView(withId(R.id.bottom_navigation)).check(matches(isDisplayed()))
            onView(withText(R.string.macros_placeholder)).check(matches(withText(R.string.macros_placeholder)))
        }
    }

    @Test
    fun weekdaySelectionUpdatesItsPlaceholderAndSurvivesRecreation() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.nav_schedule)).perform(click())
            onView(withId(R.id.day_wed)).perform(click())
            onView(withId(R.id.schedule_day)).check(matches(withText("Scheduled workouts · Wed")))
            scenario.recreate()
            onView(withId(R.id.schedule_day)).check(matches(withText("Scheduled workouts · Wed")))
            onView(withText(R.string.schedule_empty)).check(matches(isDisplayed()))
        }
    }
}
