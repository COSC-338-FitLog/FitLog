package com.example.fitlog.screens

import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.format.DateFormat
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.graphics.Typeface
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.fitlog.FitLogStore
import com.example.fitlog.MainActivity
import com.example.fitlog.R
import com.example.fitlog.ROUTINES
import com.example.fitlog.Ui
import com.example.fitlog.routineNamed
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import org.json.JSONObject
import java.util.Calendar

class ScheduleFragment : Fragment(R.layout.screen_schedule) {
    private var day = 0L
    private var pendingRoutine: String? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        day = savedInstanceState?.getLong(DAY) ?: FitLogStore.startOfDay(System.currentTimeMillis())
        pendingRoutine = savedInstanceState?.getString(ROUTINE)
        val brand = SpannableString(getString(R.string.app_name))
        brand.setSpan(ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.fitlog_accent)),
            3, brand.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        view.findViewById<TextView>(R.id.schedule_brand).text = brand
        view.findViewById<View>(R.id.previous_week).setOnClickListener { select(view, FitLogStore.addDays(day, -7)) }
        view.findViewById<View>(R.id.next_week).setOnClickListener { select(view, FitLogStore.addDays(day, 7)) }
        view.findViewById<View>(R.id.add_session).setOnClickListener { chooseRoutine(view) }
        (childFragmentManager.findFragmentByTag(TIME) as? MaterialTimePicker)?.let { attach(view, it) }
        render(view)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(DAY, day)
        outState.putString(ROUTINE, pendingRoutine)
    }

    private fun select(view: View, newDay: Long) {
        day = FitLogStore.startOfDay(newDay)
        render(view)
        view.findViewById<View>(R.id.schedule_day).apply {
            animate().cancel(); alpha = 0.6f
            animate().alpha(1f).setDuration(150L).start()
        }
    }

    private fun render(view: View) {
        val today = FitLogStore.startOfDay(System.currentTimeMillis())
        val weekStart = Calendar.getInstance().apply {
            timeInMillis = day
            while (get(Calendar.DAY_OF_WEEK) != firstDayOfWeek) add(Calendar.DAY_OF_YEAR, -1)
        }.timeInMillis
        val week = List(7) { FitLogStore.addDays(weekStart, it) }
        view.findViewById<TextView>(R.id.schedule_month).text = Ui.date(day, "MMMMyyyy")

        val cells = view.findViewById<LinearLayout>(R.id.weekdays)
        cells.removeAllViews()
        val textColors = ContextCompat.getColorStateList(requireContext(), R.color.weekday_text)
        week.forEach { date ->
            val label = SpannableString(Ui.date(date, "EEE") + "\n" + Ui.date(date, "d"))
            val split = label.indexOf('\n')
            label.setSpan(RelativeSizeSpan(1.45f), split, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            label.setSpan(StyleSpan(Typeface.BOLD), split, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            cells.addView(TextView(requireContext()).apply {
                text = label
                textSize = 14f
                gravity = Gravity.CENTER
                minHeight = (64 * resources.displayMetrics.density).toInt()
                setLineSpacing(0f, 1.05f)
                setTextColor(textColors)
                setBackgroundResource(R.drawable.day_cell)
                isSelected = date == day
                if (date == today && !isSelected) setTypeface(typeface, Typeface.BOLD)
                contentDescription = Ui.date(date, "EEEEMMMMd")
                setOnClickListener { select(view, date) }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginStart = 2; marginEnd = 2 }
            })
        }

        view.findViewById<TextView>(R.id.schedule_day).text =
            if (day == today) getString(R.string.today) else Ui.date(day, "EEEE")
        view.findViewById<TextView>(R.id.schedule_day_date).text = Ui.date(day, "EEEMMMdyyyy")
        val sessions = FitLogStore(requireContext()).sessions()
        val daySessions = sessions.filter { FitLogStore.startOfDay(it.getLong("date")) == day }
        val dayList = view.findViewById<LinearLayout>(R.id.day_sessions)
        dayList.removeAllViews()
        daySessions.forEach { dayList.addView(sessionCard(view, dayList, it)) }
        view.findViewById<View>(R.id.day_empty).visibility = if (daySessions.isEmpty()) View.VISIBLE else View.GONE

        view.findViewById<TextView>(R.id.week_range).text =
            "${Ui.date(week.first(), "MMMd")} – ${Ui.date(week.last(), "MMMd")}"
        val agenda = view.findViewById<LinearLayout>(R.id.week_agenda)
        agenda.removeAllViews()
        val weekSessions = sessions.filter { it.getLong("date") >= weekStart && it.getLong("date") < FitLogStore.addDays(weekStart, 7) }
        weekSessions.forEach { session ->
            val date = session.getLong("date")
            val row = LayoutInflater.from(requireContext()).inflate(R.layout.item_agenda, agenda, false)
            val dayText = SpannableString(Ui.date(date, "EEE") + "\n" + Ui.date(date, "MMMd"))
            dayText.setSpan(StyleSpan(Typeface.BOLD), 0, dayText.indexOf('\n'), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            row.findViewById<TextView>(R.id.agenda_day).text = dayText
            row.findViewById<ImageView>(R.id.agenda_icon).setImageResource(
                routineNamed(session.getString("name"))?.icon ?: R.drawable.ic_workouts
            )
            row.findViewById<TextView>(R.id.agenda_name).text = session.getString("name")
            row.findViewById<TextView>(R.id.agenda_time).text =
                getString(R.string.time_minutes, Ui.time(view, date), session.getInt("minutes"))
            row.isSelected = FitLogStore.startOfDay(date) == day
            row.setOnClickListener { select(view, date) }
            agenda.addView(row)
        }
        view.findViewById<View>(R.id.week_empty).visibility = if (weekSessions.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun sessionCard(view: View, parent: LinearLayout, session: JSONObject): View {
        val card = LayoutInflater.from(requireContext()).inflate(R.layout.item_session, parent, false)
        val name = session.getString("name")
        val date = session.getLong("date")
        card.findViewById<ImageView>(R.id.session_icon).setImageResource(routineNamed(name)?.icon ?: R.drawable.ic_workouts)
        card.findViewById<TextView>(R.id.session_name).text = name
        card.findViewById<TextView>(R.id.session_time).text =
            getString(R.string.time_minutes, Ui.time(view, date), session.getInt("minutes"))
        val more = card.findViewById<View>(R.id.session_more)
        more.contentDescription = getString(R.string.session_options, name)
        more.setOnClickListener {
            PopupMenu(requireContext(), more).apply {
                menu.add(R.string.remove).setOnMenuItemClickListener {
                    FitLogStore(requireContext()).remove(FitLogStore.SCHEDULE, date)
                    render(view)
                    (requireActivity() as MainActivity).showMessage(R.string.session_removed)
                    true
                }
            }.show()
        }
        return card
    }

    private fun chooseRoutine(view: View) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.choose_routine, Ui.date(day, "EEEMMMd")))
            .setItems(ROUTINES.map { "${it.name} · ${it.minutes} min" }.toTypedArray()) { _, index ->
                pendingRoutine = ROUTINES[index].name
                val picker = MaterialTimePicker.Builder()
                    .setTimeFormat(if (DateFormat.is24HourFormat(requireContext())) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H)
                    .setHour(17).setMinute(30)
                    .setTitleText(ROUTINES[index].name)
                    .build()
                picker.show(childFragmentManager, TIME)
                attach(view, picker)
            }
            .show()
    }

    private fun attach(view: View, picker: MaterialTimePicker) {
        picker.clearOnPositiveButtonClickListeners()
        picker.addOnPositiveButtonClickListener {
            val routine = routineNamed(pendingRoutine) ?: return@addOnPositiveButtonClickListener
            val start = Calendar.getInstance().apply {
                timeInMillis = day
                set(Calendar.HOUR_OF_DAY, picker.hour)
                set(Calendar.MINUTE, picker.minute)
            }.timeInMillis
            FitLogStore(requireContext()).append(
                FitLogStore.SCHEDULE,
                JSONObject().put("name", routine.name).put("minutes", routine.minutes).put("date", start)
            )
            pendingRoutine = null
            render(view)
            (requireActivity() as MainActivity).showMessage(R.string.session_added)
        }
    }

    private companion object {
        const val DAY = "day"
        const val ROUTINE = "pending_routine"
        const val TIME = "time"
    }
}
