package com.example.fitlog

import android.animation.ObjectAnimator
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.progressindicator.BaseProgressIndicator
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/** Shared formatting and motion helpers for the screens. */
internal object Ui {
    const val METER_MS = 250L
    private val shown = mutableMapOf<String, Int>()

    /** Fills a meter over 250 ms only when its value changed, so revisiting a tab doesn't replay motion. */
    fun showProgress(indicator: BaseProgressIndicator<*>, key: String, percent: Int) {
        if (shown.put(key, percent) == percent) {
            indicator.progress = percent
        } else {
            ObjectAnimator.ofInt(indicator, "progress", 0, percent).setDuration(METER_MS).start()
        }
    }

    fun percent(value: Double, goal: Double?): Int =
        if (goal == null) 0 else (value / goal * 100).roundToInt().coerceIn(0, 100)

    fun number(value: Double): String =
        NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }.format(value)

    /** Formats with a locale-aware pattern for the skeleton, e.g. "EEEMMMd" → "Fri, Nov 20". */
    fun date(millis: Long, skeleton: String): String {
        val locale = Locale.getDefault()
        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton)
        return SimpleDateFormat(pattern, locale).format(Date(millis))
    }

    fun time(view: View, millis: Long): String =
        android.text.format.DateFormat.getTimeFormat(view.context).format(Date(millis))

    fun bindMacro(
        row: View, icon: Int, label: Int, value: Double, goal: Double?, key: String, column: Boolean
    ) {
        val context = row.context
        row.findViewById<ImageView>(R.id.macro_icon).setImageResource(icon)
        row.findViewById<TextView>(R.id.macro_name).setText(label)
        val valueText = if (goal != null && column) {
            context.getString(R.string.macro_of_goal, number(value), number(goal))
        } else {
            context.getString(R.string.grams, number(value))
        }
        row.findViewById<TextView>(R.id.macro_value).text = valueText
        val percent = percent(value, goal)
        row.findViewById<TextView?>(R.id.macro_percent)?.apply {
            visibility = if (goal == null) View.INVISIBLE else View.VISIBLE
            text = context.getString(R.string.percent, percent)
        }
        showProgress(row.findViewById(R.id.macro_bar), key, percent)
        row.contentDescription = context.getString(label) + ", " + valueText
    }

    /**
     * Shows a date picker limited to today and earlier, or reattaches [onPicked] to one restored
     * after recreation when [selection] is null. Values are local start-of-day millis.
     */
    fun pickDate(fragment: Fragment, selection: Long?, onPicked: (Long) -> Unit) {
        val manager = fragment.childFragmentManager
        @Suppress("UNCHECKED_CAST")
        val picker = (manager.findFragmentByTag("date") as? MaterialDatePicker<Long>)
            ?: selection?.let {
                MaterialDatePicker.Builder.datePicker()
                    .setSelection(toUtcDay(it))
                    .setCalendarConstraints(
                        CalendarConstraints.Builder()
                            .setValidator(DateValidatorPointBackward.now()).build()
                    )
                    .build().also { picker -> picker.show(manager, "date") }
            } ?: return
        picker.clearOnPositiveButtonClickListeners()
        picker.addOnPositiveButtonClickListener { onPicked(fromUtcDay(it)) }
    }

    private fun toUtcDay(local: Long): Long {
        val source = Calendar.getInstance().apply { timeInMillis = local }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(source.get(Calendar.YEAR), source.get(Calendar.MONTH), source.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    private fun fromUtcDay(utc: Long): Long {
        val source = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utc }
        return Calendar.getInstance().apply {
            clear()
            set(source.get(Calendar.YEAR), source.get(Calendar.MONTH), source.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }
}
