package com.example.fitlog

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.fitlog.screens.HomeFragment
import com.example.fitlog.screens.NutritionFragment
import com.example.fitlog.screens.ProgressFragment
import com.example.fitlog.screens.ScheduleFragment
import com.example.fitlog.screens.WorkoutsFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {
    private lateinit var bottomNavigation: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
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
            val screen = when (item.itemId) {
                R.id.nav_workouts -> WorkoutsFragment()
                R.id.nav_nutrition -> NutritionFragment()
                R.id.nav_progress -> ProgressFragment()
                R.id.nav_schedule -> ScheduleFragment()
                else -> HomeFragment()
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.screen_container, screen)
                .commit()
            true
        }
        supportFragmentManager.addOnBackStackChangedListener { updateNavigation() }
        if (savedInstanceState == null) {
            bottomNavigation.selectedItemId = R.id.nav_home
        } else {
            updateNavigation()
        }
    }

    fun openForm(form: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.screen_container, form)
            .addToBackStack(null)
            .commit()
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
        // Checking the item directly preserves the parent restored from the back stack.
        if (tabId != null) bottomNavigation.menu.findItem(tabId).isChecked = true
    }
}
