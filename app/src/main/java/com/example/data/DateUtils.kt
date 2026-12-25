package com.example.data

import android.content.Context
import android.content.Intent
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val dateFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
    private val monthFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    }
    private val displayTimeFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.US)
    }

    fun dateKeyOf(date: Date): String = dateFmt.get()?.format(date) ?: ""

    fun monthKeyOf(date: Date): String = monthFmt.get()?.format(date) ?: ""

    fun todayDateKey(): String = dateKeyOf(Date())

    fun currentMonthKey(): String = monthKeyOf(Date())

    fun monthKeyOf(dateKey: String): String =
        if (dateKey.length >= 7) dateKey.substring(0, 7) else currentMonthKey()

    fun weekKeyOf(dateKey: String): String {
        return try {
            val parsed = dateFmt.get()?.parse(dateKey) ?: Date()
            val cal = Calendar.getInstance(Locale.US)
            cal.firstDayOfWeek = Calendar.SATURDAY
            cal.minimalDaysInFirstWeek = 1
            cal.time = parsed
            val year = cal.get(Calendar.YEAR)
            val week = cal.get(Calendar.WEEK_OF_YEAR)
            String.format(Locale.US, "%d-W%02d", year, week)
        } catch (_: Exception) {
            "2026-W01"
        }
    }

    fun formatTimestamp(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return "الآن"
        return displayTimeFmt.get()?.format(date) ?: "الآن"
    }

    fun formatScorePercent(value: Double): String =
        String.format(Locale.US, "%.0f%%", value)

    fun formatScoreOutOfTen(value: Double): String =
        String.format(Locale.US, "%.1f / 10", value)

    fun buildSafeId(prefix: String, seed: String): String {
        val clean = seed.replace(Regex("[^a-zA-Z0-9_-]"), "")
            .take(60)
            .ifBlank { System.currentTimeMillis().toString() }
        return "${prefix}_${clean}"
    }

    fun shareCsvReport(context: Context, title: String, csvContent: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, csvContent)
        }
        context.startActivity(Intent.createChooser(sendIntent, title))
    }
}
