package com.example.fitlog.screens

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.fitlog.FitLogStore
import com.example.fitlog.MainActivity
import com.example.fitlog.R
import com.example.fitlog.Ui
import com.example.fitlog.routineNamed
import com.google.android.material.progressindicator.CircularProgressIndicator

class HomeFragment : Fragment(R.layout.screen_home) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val store = FitLogStore(requireContext())
        val activity = requireActivity() as MainActivity
        val now = System.currentTimeMillis()
        view.findViewById<TextView>(R.id.home_date).text = Ui.date(now, "EEEEMMMd")

        val sessions = store.sessions()
        val today = FitLogStore.startOfDay(now)
        sessions.firstOrNull { FitLogStore.startOfDay(it.getLong("date")) == today }?.let { session ->
            val routine = routineNamed(session.getString("name"))
            view.findViewById<TextView>(R.id.home_workout_title).text = session.getString("name")
            view.findViewById<TextView>(R.id.home_workout_focus).text = routine?.focus
                ?: getString(R.string.time_minutes, Ui.time(view, session.getLong("date")), session.getInt("minutes"))
            if (routine?.photo != null && routine.photo != R.drawable.photo_upper_wide) {
                view.findViewById<ImageView>(R.id.home_workout_photo).setImageResource(routine.photo)
            }
        }

        val meals = store.mealsOn(now)
        view.findViewById<View>(R.id.home_nutrition_empty).visibility =
            if (meals.isEmpty()) View.VISIBLE else View.GONE
        val kcal = FitLogStore.total(meals, "calories")
        val kcalGoal = store.goal("calories")
        view.findViewById<TextView>(R.id.home_kcal).text = Ui.number(kcal)
        val goalText = kcalGoal?.let { getString(R.string.of_goal_kcal, Ui.number(it)) } ?: getString(R.string.kcal_unit)
        view.findViewById<TextView>(R.id.home_kcal_goal).text = goalText
        view.findViewById<View>(R.id.home_ring_group).contentDescription = "${Ui.number(kcal)} $goalText"
        Ui.showProgress(view.findViewById<CircularProgressIndicator>(R.id.home_ring), "home_kcal",
            Ui.percent(kcal, kcalGoal))
        listOf(
            Triple(R.id.home_protein, R.drawable.ic_protein, R.string.protein_label) to "protein",
            Triple(R.id.home_carbs, R.drawable.ic_carbs, R.string.carbs_label) to "carbs",
            Triple(R.id.home_fat, R.drawable.ic_fat, R.string.fat_label) to "fat"
        ).forEach { (ids, nutrient) ->
            Ui.bindMacro(view.findViewById(ids.first), ids.second, ids.third,
                FitLogStore.total(meals, nutrient), store.goal(nutrient), "home_$nutrient", column = false)
        }

        sessions.firstOrNull { it.getLong("date") + it.getInt("minutes") * 60_000L >= now }?.let { next ->
            val date = next.getLong("date")
            view.findViewById<TextView>(R.id.home_next_title).text = next.getString("name")
            view.findViewById<TextView>(R.id.home_next_detail).text =
                getString(R.string.time_minutes, Ui.date(date, "EEEMMMd"), next.getInt("minutes"))
        }

        view.findViewById<TextView>(R.id.home_timed_workout).apply {
            setText(if (store.activeWorkout() == null) R.string.start_workout else R.string.resume_workout)
            setOnClickListener {
                val planned = sessions.firstOrNull { FitLogStore.startOfDay(it.getLong("date")) == today }
                activity.openTimedWorkout(planned?.getString("name"))
            }
        }
        view.findViewById<View>(R.id.home_log_workout).setOnClickListener {
            activity.openForm(LogWorkoutFragment())
        }
        view.findViewById<View>(R.id.home_add_meal).setOnClickListener {
            activity.openForm(AddMealFragment())
        }
        view.findViewById<View>(R.id.home_view_nutrition).setOnClickListener { activity.showTab(R.id.nav_nutrition) }
        view.findViewById<View>(R.id.home_open_schedule).setOnClickListener { activity.showTab(R.id.nav_schedule) }
    }
}
