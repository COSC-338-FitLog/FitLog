package com.example.fitlog.screens

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.example.fitlog.MainActivity
import com.example.fitlog.R

class NutritionFragment : Fragment(R.layout.screen_nutrition) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<View>(R.id.add_meal).setOnClickListener {
            (requireActivity() as MainActivity).openForm(AddMealFragment())
        }
    }
}
