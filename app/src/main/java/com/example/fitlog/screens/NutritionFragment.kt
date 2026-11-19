package com.example.fitlog.screens

import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.fitlog.FitLogStore
import com.example.fitlog.MainActivity
import com.example.fitlog.R
import com.example.fitlog.Ui
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.CircularProgressIndicator
import org.json.JSONObject

class NutritionFragment : Fragment(R.layout.screen_nutrition) {
    private var day = 0L

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        day = savedInstanceState?.getLong(DAY) ?: FitLogStore.startOfDay(System.currentTimeMillis())
        view.findViewById<View>(R.id.previous_day).setOnClickListener { showDay(view, FitLogStore.addDays(day, -1)) }
        view.findViewById<View>(R.id.next_day).setOnClickListener { showDay(view, FitLogStore.addDays(day, 1)) }
        val onPicked = { picked: Long -> showDay(view, picked) }
        view.findViewById<View>(R.id.choose_day).setOnClickListener { Ui.pickDate(this, day, onPicked) }
        Ui.pickDate(this, null, onPicked)
        view.findViewById<View>(R.id.nutrition_ring_group).setOnClickListener { editGoals(view) }
        view.findViewById<View>(R.id.add_meal).setOnClickListener {
            (requireActivity() as MainActivity).openForm(AddMealFragment.forDay(day))
        }
        render(view)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(DAY, day)
    }

    private fun showDay(view: View, newDay: Long) {
        day = FitLogStore.startOfDay(newDay)
        render(view)
    }

    private fun render(view: View) {
        val store = FitLogStore(requireContext())
        val meals = store.mealsOn(day)
        val isToday = day == FitLogStore.startOfDay(System.currentTimeMillis())
        view.findViewById<MaterialButton>(R.id.choose_day).apply {
            text = if (isToday) getString(R.string.today_date, Ui.date(day, "MMMd")) else Ui.date(day, "EEEMMMd")
            contentDescription = getString(R.string.choose_date) + ", " + text
        }
        view.findViewById<View>(R.id.next_day).isEnabled = !isToday

        val kcal = FitLogStore.total(meals, "calories")
        val goal = store.goal("calories")
        val total = SpannableString(getString(R.string.kcal_total, Ui.number(kcal)))
        val unitStart = total.indexOf(' ').takeIf { it > 0 } ?: total.length
        total.setSpan(RelativeSizeSpan(0.55f), unitStart, total.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        view.findViewById<TextView>(R.id.nutrition_totals).text = total
        view.findViewById<TextView>(R.id.nutrition_goal).text =
            goal?.let { getString(R.string.of_kcal, Ui.number(it)) } ?: getString(R.string.no_goal)
        val percent = Ui.percent(kcal, goal)
        view.findViewById<TextView>(R.id.nutrition_percent).apply {
            text = if (goal == null) getString(R.string.set_goals) else getString(R.string.percent, percent)
            textSize = if (goal == null) 14f else 22f
            setTextColor(requireContext().getColor(if (goal == null) R.color.fitlog_accent else R.color.fitlog_text))
        }
        Ui.showProgress(view.findViewById<CircularProgressIndicator>(R.id.nutrition_ring), "kcal_$day", percent)
        listOf(
            Triple(R.id.column_protein, R.drawable.ic_protein, R.string.protein_label) to "protein",
            Triple(R.id.column_carbs, R.drawable.ic_carbs, R.string.carbs_label) to "carbs",
            Triple(R.id.column_fat, R.drawable.ic_fat, R.string.fat_label) to "fat"
        ).forEach { (ids, nutrient) ->
            Ui.bindMacro(view.findViewById(ids.first), ids.second, ids.third,
                FitLogStore.total(meals, nutrient), store.goal(nutrient), "${nutrient}_$day", column = true)
        }

        view.findViewById<TextView>(R.id.meals_heading).text =
            if (isToday) getString(R.string.todays_meals) else getString(R.string.meals_on, Ui.date(day, "MMMd"))
        view.findViewById<View>(R.id.meal_entries).visibility = if (meals.isEmpty()) View.VISIBLE else View.GONE
        val groups = view.findViewById<LinearLayout>(R.id.meal_groups)
        groups.removeAllViews()
        val other = getString(R.string.category_other)
        val byCategory = meals.groupBy { it.optString("category").ifEmpty { other } }
        (FitLogStore.CATEGORIES + other).forEach { category ->
            byCategory[category]?.let { groups.addView(mealGroup(groups, category, it)) }
        }
    }

    private fun mealGroup(parent: LinearLayout, category: String, meals: List<JSONObject>): View {
        val card = LayoutInflater.from(parent.context).inflate(R.layout.item_meal_group, parent, false)
        card.findViewById<ImageView>(R.id.meal_group_icon).setImageResource(
            when (category) {
                "Breakfast" -> R.drawable.ic_breakfast
                "Lunch" -> R.drawable.ic_lunch
                "Dinner" -> R.drawable.ic_dinner
                "Snack" -> R.drawable.ic_snack
                else -> R.drawable.ic_nutrition
            }
        )
        card.findViewById<TextView>(R.id.meal_group_name).text = category
        card.findViewById<TextView>(R.id.meal_group_kcal).text =
            getString(R.string.kcal_total, Ui.number(FitLogStore.total(meals, "calories")))
        val items = card.findViewById<TextView>(R.id.meal_group_items)
        items.text = meals.joinToString("\n") {
            getString(
                R.string.meal_detail, it.getString("name"), Ui.number(it.optDouble("calories", 0.0)),
                Ui.number(it.optDouble("protein", 0.0)), Ui.number(it.optDouble("carbs", 0.0)),
                Ui.number(it.optDouble("fat", 0.0))
            )
        }
        val chevron = card.findViewById<View>(R.id.meal_group_chevron)
        card.findViewById<View>(R.id.meal_group_header).setOnClickListener {
            val open = items.visibility != View.VISIBLE
            items.visibility = if (open) View.VISIBLE else View.GONE
            chevron.animate().rotation(if (open) 180f else 0f).setDuration(150L).start()
        }
        return card
    }

    private fun editGoals(view: View) {
        val store = FitLogStore(requireContext())
        val form = layoutInflater.inflate(R.layout.dialog_goals, null)
        val fields = mapOf(
            "calories" to form.findViewById<EditText>(R.id.goal_calories),
            "protein" to form.findViewById(R.id.goal_protein),
            "carbs" to form.findViewById(R.id.goal_carbs),
            "fat" to form.findViewById(R.id.goal_fat)
        )
        fields.forEach { (nutrient, field) ->
            store.goal(nutrient)?.let { field.setText(it.toBigDecimal().stripTrailingZeros().toPlainString()) }
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.daily_goals)
            .setView(form)
            .setNegativeButton(R.string.cancel_meal, null)
            .setPositiveButton(R.string.save) { _, _ ->
                store.setGoals(fields.mapValues { (_, field) ->
                    field.text.toString().trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
                })
                render(view)
                (requireActivity() as MainActivity).showMessage(R.string.goals_saved)
            }
            .show()
    }

    private companion object {
        const val DAY = "day"
    }
}
