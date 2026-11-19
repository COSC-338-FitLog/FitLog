package com.example.fitlog.screens

import android.os.Bundle
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.example.fitlog.FitLogStore
import com.example.fitlog.LineChartView
import com.example.fitlog.R
import com.example.fitlog.Ui
import com.example.fitlog.WeightUnit
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import org.json.JSONObject
import java.util.Calendar

class ProgressFragment : Fragment(R.layout.screen_progress) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val store = FitLogStore(requireContext())
        val unit = store.weightUnit
        view.findViewById<TextView>(R.id.chart_weight_unit).setText(unit.symbol)
        val workouts = store.entries(FitLogStore.WORKOUTS)
        val names = workouts.asReversed().map { it.getString("name").trim() }.distinctBy { it.lowercase() }
        val choice = view.findViewById<MaterialAutoCompleteTextView>(R.id.exercise_choice)
        val range = view.findViewById<MaterialButtonToggleGroup>(R.id.progress_range)
        if (names.isEmpty()) {
            view.findViewById<View>(R.id.exercise_selector).isEnabled = false
            render(view, emptyList(), "", false, unit)
            return
        }
        choice.setSimpleItems(names.toTypedArray())
        choice.setText(names.first(), false)
        fun update() {
            val exercise = choice.text.toString()
            val entries = workouts.filter { it.getString("name").trim().equals(exercise, ignoreCase = true) }
            render(view, entries, exercise, range.checkedButtonId == R.id.range_month, unit)
        }
        update()
        choice.doAfterTextChanged { update() }
        range.addOnButtonCheckedListener { _, _, isChecked -> if (isChecked) update() }
    }

    private fun render(
        view: View,
        entries: List<JSONObject>,
        exercise: String,
        byMonth: Boolean,
        unit: WeightUnit
    ) {
        val chart = view.findViewById<LineChartView>(R.id.weight_trend)
        chart.visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
        view.findViewById<View>(R.id.chart_empty).visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
        val buckets = entries.groupBy { periodStart(it.getLong("date"), byMonth) }
            .toSortedMap().entries.toList().takeLast(6)
        val labels = buckets.map { Ui.date(it.key, if (byMonth) "MMM" else "MMMd") }
        val best = buckets.map { (_, sessions) -> sessions.maxOf { it.getDouble("weight") } }
        chart.setData(labels, best.map { unit.fromKilograms(it).toFloat() }, "$exercise/$byMonth/${entries.size}/$unit")
        chart.contentDescription = getString(
            R.string.chart_description, exercise, getString(if (byMonth) R.string.month else R.string.week),
            labels.zip(best).joinToString { (label, kg) -> "$label ${unit.format(requireContext(), kg)}" }
        )

        val top = entries.maxWithOrNull(compareBy<JSONObject> { it.getDouble("weight") }.thenBy { it.getLong("date") })
        view.findViewById<TextView>(R.id.best_set_value).text =
            top?.let { unit.format(requireContext(), it.getDouble("weight")) } ?: "—"
        view.findViewById<TextView>(R.id.best_set_detail).text = top?.let {
            getString(R.string.session_detail, Ui.date(it.getLong("date"), "EEEMMMd"), it.getInt("sets"), it.getInt("reps"))
        } ?: getString(R.string.chart_placeholder)

        val history = view.findViewById<LinearLayout>(R.id.workout_history_entries)
        history.removeAllViews()
        if (entries.isEmpty()) {
            history.addView(TextView(requireContext(), null, 0, R.style.FitLog_Body).apply {
                setText(R.string.history_empty)
                setPadding(0, 24, 0, 24)
            })
            return
        }
        val inflater = LayoutInflater.from(requireContext())
        entries.asReversed().take(5).forEachIndexed { i, entry ->
            if (i > 0) history.addView(View(requireContext()).apply {
                setBackgroundResource(R.color.fitlog_border)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
            })
            val row = inflater.inflate(R.layout.item_history, history, false)
            row.findViewById<TextView>(R.id.history_date).text = Ui.date(entry.getLong("date"), "EEEMMMd")
            row.findViewById<TextView>(R.id.history_detail).text = getString(
                R.string.session_detail, entry.getString("name"), entry.getInt("sets"), entry.getInt("reps")
            ) + entry.optString("notes").takeIf { it.isNotBlank() }?.let { "\n$it" }.orEmpty()
            if (entry.has("duration_ms")) {
                val detail = row.findViewById<TextView>(R.id.history_detail)
                val duration = DateUtils.formatElapsedTime(entry.getLong("duration_ms") / 1000)
                detail.append("\n" + getString(R.string.workout_duration, duration))
            }
            row.findViewById<TextView>(R.id.history_weight).text =
                unit.format(requireContext(), entry.getDouble("weight"))
            history.addView(row)
        }
    }

    private fun periodStart(millis: Long, byMonth: Boolean): Long = Calendar.getInstance().apply {
        timeInMillis = FitLogStore.startOfDay(millis)
        if (byMonth) set(Calendar.DAY_OF_MONTH, 1)
        else while (get(Calendar.DAY_OF_WEEK) != firstDayOfWeek) add(Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis
}
