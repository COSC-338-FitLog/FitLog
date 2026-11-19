package com.example.fitlog.screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.fitlog.FitLogStore
import com.example.fitlog.Goal
import com.example.fitlog.MainActivity
import com.example.fitlog.R
import com.example.fitlog.ROUTINES
import com.example.fitlog.Routine
import com.example.fitlog.WeightUnit
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class WorkoutsFragment : Fragment(R.layout.screen_workouts) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val store = FitLogStore(requireContext())
        val unitButton = view.findViewById<MaterialButton>(R.id.workout_weight_unit)
        fun showUnit() {
            unitButton.text = getString(R.string.current_weight_unit, getString(store.weightUnit.label))
        }
        showUnit()
        unitButton.setOnClickListener {
            val units = WeightUnit.entries
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.weight_unit)
                .setSingleChoiceItems(units.map { getString(it.label) }.toTypedArray(), store.weightUnit.ordinal) { dialog, choice ->
                    store.weightUnit = units[choice]
                    showUnit()
                    dialog.dismiss()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }

        val activity = requireActivity() as MainActivity
        view.findViewById<MaterialButton>(R.id.workouts_timed_workout).apply {
            setText(if (store.activeWorkout() == null) R.string.start_workout else R.string.resume_workout)
            setOnClickListener { activity.openTimedWorkout() }
        }

        val list = view.findViewById<LinearLayout>(R.id.routine_list)
        val chips = view.findViewById<ChipGroup>(R.id.goal_chips)
        fun show(chipId: Int) {
            val goal = when (chipId) {
                R.id.goal_general -> Goal.GENERAL
                R.id.goal_endurance -> Goal.ENDURANCE
                else -> Goal.STRENGTH
            }
            list.removeAllViews()
            ROUTINES.filter { it.goal == goal }.forEach { list.addView(routineCard(list, it)) }
        }
        show(chips.checkedChipId)
        chips.setOnCheckedStateChangeListener { _, ids -> ids.firstOrNull()?.let(::show) }
        view.findViewById<View>(R.id.log_workout).setOnClickListener {
            (requireActivity() as MainActivity).openForm(LogWorkoutFragment())
        }
    }

    private fun routineCard(parent: LinearLayout, routine: Routine): View {
        val card = LayoutInflater.from(parent.context).inflate(R.layout.item_routine, parent, false)
        val photo = card.findViewById<ImageView>(R.id.routine_photo)
        val icon = card.findViewById<ImageView>(R.id.routine_icon)
        if (routine.photo != null) {
            photo.setImageResource(routine.photo)
            icon.visibility = View.GONE
        } else {
            photo.visibility = View.GONE
            icon.setImageResource(routine.icon)
        }
        card.findViewById<TextView>(R.id.routine_name).text = routine.name
        card.findViewById<TextView>(R.id.routine_meta).text =
            getString(R.string.routine_meta, routine.exercises.size, routine.minutes)
        val exercises = card.findViewById<TextView>(R.id.routine_exercises)
        exercises.text = routine.exercises.mapIndexed { i, name -> "${i + 1}.  $name" }.joinToString("\n")
        val arrow = card.findViewById<MaterialButton>(R.id.routine_toggle)
        arrow.contentDescription = getString(R.string.toggle_routine, routine.name)
        val link = card.findViewById<MaterialButton>(R.id.routine_view)
        val start = card.findViewById<MaterialButton>(R.id.start_routine)
        start.setText(if (FitLogStore(requireContext()).activeWorkout() == null)
            R.string.start_workout else R.string.resume_workout)
        start.setOnClickListener { (requireActivity() as MainActivity).openTimedWorkout(routine.name) }
        val toggle = View.OnClickListener {
            val open = exercises.visibility != View.VISIBLE
            exercises.visibility = if (open) View.VISIBLE else View.GONE
            start.visibility = exercises.visibility
            link.setText(if (open) R.string.hide_routine else R.string.view_routine)
            arrow.animate().rotation(if (open) 90f else 0f).setDuration(150L).start()
        }
        arrow.setOnClickListener(toggle)
        link.setOnClickListener(toggle)
        return card
    }
}
