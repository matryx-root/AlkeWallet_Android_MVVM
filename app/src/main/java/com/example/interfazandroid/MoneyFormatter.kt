package com.example.interfazandroid

import java.text.NumberFormat
import java.util.Locale

object MoneyFormatter {
    private val formatter = NumberFormat.getCurrencyInstance(Locale("es", "CL"))

    fun clp(value: Long): String = formatter.format(value)
}
