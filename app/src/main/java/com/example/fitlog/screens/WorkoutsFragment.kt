package com.example.fitlog.screens

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.example.fitlog.MainActivity
import com.example.fitlog.R

class WorkoutsFragment : Fragment(R.layout.screen_workouts) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<View>(R.id.log_workout).setOnClickListener {
            (requireActivity() as MainActivity).openForm(LogWorkoutFragment())
        }
    }
}
