package com.example.fitlog.screens

import android.os.Bundle
import android.os.SystemClock
import android.text.format.DateUtils
import android.widget.Chronometer
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.fitlog.FitLogStore
import com.example.fitlog.MainActivity
import com.example.fitlog.R
import com.example.fitlog.ROUTINES
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputLayout
import org.json.JSONObject

class LogWorkoutFragment : Fragment(R.layout.screen_log_workout) {
    private val timedSession get() = arguments?.getBoolean("timed") == true

    override fun onStart() {
        super.onStart()
        if (timedSession) renderSession(requireView(), FitLogStore(requireContext()))
    }

    override fun onStop() {
        view?.findViewById<Chronometer>(R.id.workout_clock)?.stop()
        super.onStop()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val store = FitLogStore(requireContext())
        val unit = store.weightUnit
        view.findViewById<TextInputLayout>(R.id.workout_weight_field).suffixText = getString(unit.symbol)
        view.findViewById<TextView>(R.id.form_title)
            .setText(if (timedSession) R.string.active_workout else R.string.log_workout)
        if (timedSession) bindSession(view, store)
        view.findViewById<View>(R.id.form_back).setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
        // Suggestions: the user's own exercises first, then the routine catalog.
        val routine = store.activeWorkout()?.optString("routine")
        val planned = if (timedSession) ROUTINES.firstOrNull { it.name == routine }?.exercises.orEmpty() else emptyList()
        val suggestions = (planned + store.entries(FitLogStore.WORKOUTS).asReversed().map { it.getString("name").trim() } +
            ROUTINES.flatMap { it.exercises }).distinctBy { it.lowercase() }
        val exercise = view.findViewById<MaterialAutoCompleteTextView>(R.id.input_exercise)
        exercise.setSimpleItems(suggestions.toTypedArray())
        if (savedInstanceState == null && timedSession) {
            val logged = exerciseNames(store.activeWorkout())
            planned.firstOrNull { it !in logged }?.let { exercise.setText(it, false) }
        }
        view.findViewById<View>(R.id.cancel_workout).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.save_workout).setOnClickListener { button ->
            val entry = JSONObject()
            val nameField = view.findViewById<EditText>(R.id.input_exercise)
            val nameValue = nameField.text.toString().trim()
            if (nameValue.isEmpty()) {
                nameField.error = getString(R.string.invalid_name)
                return@setOnClickListener
            }
            entry.put("name", nameValue)
            val setsField = view.findViewById<EditText>(R.id.input_sets)
            val setsValue = setsField.text.toString().trim().toIntOrNull()
            if (setsValue == null || setsValue <= 0) {
                setsField.error = getString(R.string.invalid_positive)
                return@setOnClickListener
            }
            entry.put("sets", setsValue)
            val repsField = view.findViewById<EditText>(R.id.input_reps)
            val repsValue = repsField.text.toString().trim().toIntOrNull()
            if (repsValue == null || repsValue <= 0) {
                repsField.error = getString(R.string.invalid_positive)
                return@setOnClickListener
            }
            entry.put("reps", repsValue)
            val weightField = view.findViewById<EditText>(R.id.input_weight)
            val weightValue = weightField.text.toString().trim().replace(',', '.').toDoubleOrNull()
            if (weightValue == null || !weightValue.isFinite() || weightValue < 0) {
                weightField.error = getString(R.string.invalid_decimal)
                return@setOnClickListener
            }
            entry.put("weight", unit.toKilograms(weightValue))
            val notes = view.findViewById<EditText>(R.id.input_notes).text.toString().trim()
            if (notes.isNotEmpty()) entry.put("notes", notes)
            val activity = requireActivity() as MainActivity
            if (timedSession) {
                store.addWorkoutExercise(entry)
                listOf(nameField, setsField, repsField, weightField,
                    view.findViewById<EditText>(R.id.input_notes)).forEach { it.text.clear() }
                planned.firstOrNull { it !in exerciseNames(store.activeWorkout()) }
                    ?.let { exercise.setText(it, false) }
                renderSession(view, store)
            } else {
                button.isEnabled = false
                store.append(FitLogStore.WORKOUTS, entry)
                activity.finishForm(R.string.workout_saved)
            }
        }
    }

    private fun bindSession(view: View, store: FitLogStore) {
        view.findViewById<View>(R.id.workout_timer_panel).visibility = View.VISIBLE
        view.findViewById<View>(R.id.workout_finish_panel).visibility = View.VISIBLE
        listOf(R.id.cancel_workout, R.id.workout_overline, R.id.workout_heading, R.id.workout_intro)
            .forEach { view.findViewById<View>(it).visibility = View.GONE }
        view.findViewById<TextView>(R.id.save_workout).setText(R.string.add_workout_exercise)
        view.findViewById<View>(R.id.workout_pause).setOnClickListener {
            store.toggleWorkoutClock()
            renderSession(view, store)
        }
        view.findViewById<View>(R.id.finish_session).setOnClickListener {
            val workout = store.activeWorkout() ?: return@setOnClickListener
            val exercises = exerciseNames(workout)
            val activity = requireActivity() as MainActivity
            if (exercises.isEmpty()) {
                activity.showMessage(R.string.workout_needs_exercise)
                return@setOnClickListener
            }
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.finish_workout)
                .setMessage(getString(
                    R.string.finish_workout_review,
                    DateUtils.formatElapsedTime(store.elapsedWorkoutTime(workout) / 1000),
                    exercises.joinToString("\n")
                ))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.save_workout) { _, _ ->
                    if (store.finishWorkout()) activity.finishForm(R.string.workout_saved)
                }
                .show()
        }
        view.findViewById<View>(R.id.discard_session).setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.discard_workout)
                .setMessage(R.string.discard_workout_review)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.discard_workout) { _, _ ->
                    store.discardWorkout()
                    parentFragmentManager.popBackStack()
                }
                .show()
        }
    }

    private fun renderSession(view: View, store: FitLogStore) {
        val workout = store.activeWorkout() ?: return
        val elapsed = store.elapsedWorkoutTime(workout)
        val running = workout.has("running_since")
        view.findViewById<Chronometer>(R.id.workout_clock).apply {
            stop()
            base = SystemClock.elapsedRealtime() - elapsed
            if (running) start()
        }
        view.findViewById<TextView>(R.id.workout_pause)
            .setText(if (running) R.string.pause_workout else R.string.resume_workout_timer)
        val names = exerciseNames(workout)
        view.findViewById<TextView>(R.id.active_exercise_summary).apply {
            visibility = if (names.isEmpty()) View.GONE else View.VISIBLE
            text = names.joinToString("\n")
        }
    }

    private fun exerciseNames(workout: JSONObject?): List<String> {
        val entries = workout?.getJSONArray("exercises") ?: return emptyList()
        return List(entries.length()) { entries.getJSONObject(it).getString("name") }
    }

    companion object {
        internal fun timed() = LogWorkoutFragment().apply {
            arguments = Bundle().apply { putBoolean("timed", true) }
        }
    }
}
