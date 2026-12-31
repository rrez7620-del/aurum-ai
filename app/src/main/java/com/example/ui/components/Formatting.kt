package com.example.ui.components

import java.util.Locale
import kotlin.math.abs

object PriceFormat {
    fun spot(value: Double): String = String.format(Locale.US, "%,.2f", value)

    fun usd(value: Double): String = String.format(Locale.US, "$%,.2f", value)

    fun signedUsd(value: Double): String {
        val sign = if (value >= 0.0) "+" else "-"
        return "$sign$${String.format(Locale.US, "%,.2f", abs(value))}"
    }

    fun signedPrice(value: Double): String {
        val sign = if (value >= 0.0) "+" else "-"
        return "$sign$${String.format(Locale.US, "%.2f", abs(value))}"
    }

    fun signedPct(value: Double): String {
        val sign = if (value >= 0.0) "+" else "-"
        return "$sign${String.format(Locale.US, "%.2f%%", abs(value))}"
    }

    fun lot(value: Double): String = String.format(Locale.US, "%.2f", value)
}
