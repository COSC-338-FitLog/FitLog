package com.example.fitlog.screens

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import com.example.fitlog.FitLogStore
import com.example.fitlog.MainActivity
import com.example.fitlog.R
import com.example.fitlog.Ui
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import org.json.JSONObject

class AddMealFragment : Fragment(R.layout.screen_add_meal) {
    private var day = 0L

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val now = System.currentTimeMillis()
        day = savedInstanceState?.getLong(DAY)
            ?: arguments?.getLong(DAY)?.takeIf { it > 0 }
            ?: FitLogStore.startOfDay(now)
        view.findViewById<TextView>(R.id.form_title).setText(R.string.add_meal)
        view.findViewById<View>(R.id.form_back).setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
        val dateField = view.findViewById<EditText>(R.id.input_meal_date)
        val onPicked = { picked: Long -> day = picked; dateField.setText(Ui.date(day, "MMMdyyyy")) }
        dateField.setText(Ui.date(day, "MMMdyyyy"))
        dateField.setOnClickListener { Ui.pickDate(this, day, onPicked) }
        Ui.pickDate(this, null, onPicked)
        val category = view.findViewById<MaterialAutoCompleteTextView>(R.id.input_meal_category)
        category.setSimpleItems(FitLogStore.CATEGORIES.toTypedArray())
        if (savedInstanceState == null) category.setText(FitLogStore.categoryFor(now), false)

        view.findViewById<View>(R.id.cancel_meal).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.save_meal).setOnClickListener { button ->
            val entry = JSONObject()
            val nameField = view.findViewById<EditText>(R.id.input_meal_name)
            val nameValue = nameField.text.toString().trim()
            if (nameValue.isEmpty()) {
                nameField.error = getString(R.string.invalid_name)
                return@setOnClickListener
            }
            entry.put("name", nameValue)
            for ((nutrient, id) in NUTRIENT_FIELDS) {
                val field = view.findViewById<EditText>(id)
                val value = field.text.toString().trim().replace(',', '.').toDoubleOrNull()
                if (value == null || !value.isFinite() || value < 0) {
                    field.error = getString(R.string.invalid_decimal)
                    field.requestFocus()
                    return@setOnClickListener
                }
                entry.put(nutrient, value)
            }
            entry.put("category", category.text.toString())
            // Keep the time of day so meals logged for another day still sort naturally.
            entry.put("date", day + (now - FitLogStore.startOfDay(now)))
            button.isEnabled = false
            FitLogStore(requireContext()).append(FitLogStore.MEALS, entry)
            (requireActivity() as MainActivity).finishForm(R.string.meal_saved)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(DAY, day)
    }

    companion object {
        private const val DAY = "day"
        private val NUTRIENT_FIELDS = listOf(
            "calories" to R.id.input_calories,
            "protein" to R.id.input_protein,
            "carbs" to R.id.input_carbs,
            "fat" to R.id.input_fat
        )

        fun forDay(day: Long) = AddMealFragment().apply { arguments = bundleOf(DAY to day) }
    }
}
