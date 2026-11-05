package com.example.fitlog.screens

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.fitlog.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup

class ScheduleFragment : Fragment(R.layout.screen_schedule) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val days = view.findViewById<MaterialButtonToggleGroup>(R.id.weekdays)
        val heading = view.findViewById<TextView>(R.id.schedule_day)
        days.addOnButtonCheckedListener { group, checkedId, isChecked ->
            if (isChecked) {
                val day = group.findViewById<MaterialButton>(checkedId).text
                heading.text = getString(R.string.schedule_for_day, day)
            }
        }
    }
}
