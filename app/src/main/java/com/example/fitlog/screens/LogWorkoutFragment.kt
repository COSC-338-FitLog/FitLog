package com.example.fitlog.screens

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.example.fitlog.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class LogWorkoutFragment : Fragment(R.layout.screen_log_workout) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<View>(R.id.cancel_workout).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.save_workout).setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.not_implemented)
                .setMessage(R.string.workout_save_notice)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }
    }
}
