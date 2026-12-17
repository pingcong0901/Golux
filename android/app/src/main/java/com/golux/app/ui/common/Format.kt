package com.golux.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

fun money(amount: Double, signed: Boolean = false): String {
    val f = NumberFormat.getNumberInstance(Locale.US).apply { minimumFractionDigits = 2; maximumFractionDigits = 2 }
    val sign = when { !signed -> ""; amount >= 0 -> "+"; else -> "−" }
    return "${sign}RM ${f.format(kotlin.math.abs(amount))}"
}

@Composable
fun locale(): Locale = LocalConfiguration.current.locales[0]

@Composable
fun dateTime(millis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale()).format(Date(millis))

@Composable
fun shortTime(millis: Long): String {
    val oneDay = 86_400_000L
    val l = locale()
    return if (kotlin.math.abs(System.currentTimeMillis() - millis) < oneDay)
        DateFormat.getTimeInstance(DateFormat.SHORT, l).format(Date(millis))
    else DateFormat.getDateInstance(DateFormat.SHORT, l).format(Date(millis))
}
