package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateUtils {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayIso(): String = isoFormat.format(Calendar.getInstance().time)

    fun offsetIso(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return isoFormat.format(cal.time)
    }

    fun isValidIsoDate(value: String): Boolean {
        return value.length == 10 && Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(value)
    }

    fun isValidTime(value: String): Boolean {
        return value.length == 5 && Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$").matches(value)
    }

    fun todayDayOfWeek(): Int {
        val raw = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return if (raw == Calendar.SUNDAY) 7 else raw - 1
    }

    fun formattedHeaderDate(languageCode: String): String {
        val cal = Calendar.getInstance()
        val dayIdx = todayDayOfWeek() - 1
        val monthIdx = cal.get(Calendar.MONTH)
        val dayNum = cal.get(Calendar.DAY_OF_MONTH)
        val year = cal.get(Calendar.YEAR)
        return if (languageCode == "sw") {
            val days = listOf("Jumatatu", "Jumanne", "Jumatano", "Alhamisi", "Ijumaa", "Jumamosi", "Jumapili")
            val months = listOf(
                "Januari", "Februari", "Machi", "Aprili", "Mei", "Juni",
                "Julai", "Agosti", "Septemba", "Oktoba", "Novemba", "Desemba"
            )
            "${days[dayIdx]}, $dayNum ${months[monthIdx]} $year"
        } else {
            val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
            val months = listOf(
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
            )
            "${days[dayIdx]}, $dayNum ${months[monthIdx]} $year"
        }
    }

    fun formatTsh(amount: Long): String {
        val formatted = String.format(Locale.US, "%,d", amount)
        return "TSh $formatted"
    }
}
