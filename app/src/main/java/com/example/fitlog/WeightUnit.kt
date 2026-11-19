package com.example.fitlog

import android.content.Context

internal enum class WeightUnit(val symbol: Int, val label: Int, private val kilogramsPerUnit: Double) {
    KG(R.string.kg_unit, R.string.kilograms, 1.0),
    LB(R.string.lb_unit, R.string.pounds, 0.45359237);

    fun toKilograms(value: Double): Double = value * kilogramsPerUnit

    fun fromKilograms(value: Double): Double = value / kilogramsPerUnit

    fun format(context: Context, kilograms: Double): String =
        context.getString(
            R.string.weight_value,
            Ui.number(fromKilograms(kilograms)),
            context.getString(symbol)
        )
}
