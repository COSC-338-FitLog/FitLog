package com.example.fitlog

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.fitlog.screens.HomeFragment
import com.example.fitlog.screens.LogWorkoutFragment
import com.example.fitlog.screens.NutritionFragment
import com.example.fitlog.screens.ProgressFragment
import com.example.fitlog.screens.ScheduleFragment
import com.example.fitlog.screens.WorkoutsFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {
    private lateinit var bottomNavigation: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            // This container handles the insets so child widgets don't apply them twice.
            WindowInsetsCompat.CONSUMED
        }
        bottomNavigation = findViewById(R.id.bottom_navigation)
        bottomNavigation.setOnItemSelectedListener { item ->
            showScreen(item.itemId)
            true
        }
        // Reselecting the current tab keeps its screen instead of rebuilding it.
        bottomNavigation.setOnItemReselectedListener { }
        supportFragmentManager.addOnBackStackChangedListener { updateNavigation() }
        if (savedInstanceState == null) {
            showScreen(R.id.nav_home)
        } else {
            updateNavigation()
        }
    }

    private fun showScreen(itemId: Int) {
        val screen = when (itemId) {
            R.id.nav_workouts -> WorkoutsFragment()
            R.id.nav_nutrition -> NutritionFragment()
            R.id.nav_progress -> ProgressFragment()
            R.id.nav_schedule -> ScheduleFragment()
            else -> HomeFragment()
        }
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(
                if (supportFragmentManager.findFragmentById(R.id.screen_container) == null) 0
                else R.animator.tab_enter,
                0
            )
            .replace(R.id.screen_container, screen)
            .commit()
    }

    internal fun openTimedWorkout(routine: String? = null) {
        FitLogStore(this).startWorkout(routine)
        openForm(LogWorkoutFragment.timed())
    }

    fun openForm(form: Fragment) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(R.animator.form_enter, 0, R.animator.tab_enter, R.animator.form_exit)
            .replace(R.id.screen_container, form)
            .addToBackStack(null)
            .commit()
    }

    fun finishForm(message: Int) {
        if (!supportFragmentManager.popBackStackImmediate()) return
        showMessage(message)
    }

    fun showTab(tabId: Int) {
        bottomNavigation.selectedItemId = tabId
    }

    fun showMessage(message: Int) {
        Snackbar.make(findViewById(R.id.main), message, Snackbar.LENGTH_SHORT)
            // Sit above a screen's pinned action so the confirmation never hides it.
            .setAnchorView(findViewById(R.id.screen_footer) ?: bottomNavigation)
            .show()
    }

    private fun updateNavigation() {
        val tabId = when (supportFragmentManager.findFragmentById(R.id.screen_container)) {
            is HomeFragment -> R.id.nav_home
            is WorkoutsFragment -> R.id.nav_workouts
            is NutritionFragment -> R.id.nav_nutrition
            is ProgressFragment -> R.id.nav_progress
            is ScheduleFragment -> R.id.nav_schedule
            else -> null
        }
        bottomNavigation.visibility = if (tabId == null) View.GONE else View.VISIBLE
        findViewById<View>(R.id.navigation_divider).visibility = bottomNavigation.visibility
        // Checking the item directly preserves the parent restored from the back stack.
        if (tabId != null) bottomNavigation.menu.findItem(tabId).isChecked = true
    }
}
