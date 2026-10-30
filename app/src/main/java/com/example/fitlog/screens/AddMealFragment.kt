package com.example.fitlog.screens

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.example.fitlog.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class AddMealFragment : Fragment(R.layout.screen_add_meal) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<View>(R.id.cancel_meal).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.save_meal).setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.not_implemented)
                .setMessage(R.string.meal_save_notice)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }
    }
}
