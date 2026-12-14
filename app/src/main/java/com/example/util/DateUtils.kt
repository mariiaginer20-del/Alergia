package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val spanishLocale = Locale("es", "ES")

    fun todayDateKey(): String = formatDateKey(Calendar.getInstance())

    fun currentMonthKey(): String = formatMonthKey(Calendar.getInstance())

    fun formatDateKey(cal: Calendar): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    fun formatMonthKey(cal: Calendar): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(cal.time)
    }

    fun parseDateKey(dateKey: String): Calendar? = try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val date = sdf.parse(dateKey) ?: return null
        Calendar.getInstance().apply { time = date }
    } catch (_: Exception) {
        null
    }

    fun parseMonthKey(monthKey: String): Calendar? = try {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US).apply { isLenient = false }
        val date = sdf.parse(monthKey) ?: return null
        Calendar.getInstance().apply { time = date }
    } catch (_: Exception) {
        null
    }

    fun formatDisplayDate(dateKey: String): String {
        val cal = parseDateKey(dateKey) ?: return dateKey
        val sdf = SimpleDateFormat("EEEE, d 'de' MMMM", spanishLocale)
        return sdf.format(cal.time).replaceFirstChar { it.titlecase(spanishLocale) }
    }

    fun formatShortDate(dateKey: String): String {
        val cal = parseDateKey(dateKey) ?: return dateKey
        val sdf = SimpleDateFormat("dd/MM/yyyy", spanishLocale)
        return sdf.format(cal.time)
    }

    fun formatDayNumber(dateKey: String): String {
        return dateKey.takeLast(2).trimStart('0').ifEmpty { "0" }
    }

    fun formatMonthTitle(monthKey: String): String {
        val cal = parseMonthKey(monthKey) ?: return monthKey
        val sdf = SimpleDateFormat("MMMM yyyy", spanishLocale)
        return sdf.format(cal.time).replaceFirstChar { it.titlecase(spanishLocale) }
    }

    fun shiftMonth(monthKey: String, deltaMonths: Int): String {
        val cal = parseMonthKey(monthKey) ?: Calendar.getInstance()
        cal.add(Calendar.MONTH, deltaMonths)
        return formatMonthKey(cal)
    }

    fun shiftDate(dateKey: String, deltaDays: Int): String {
        val cal = parseDateKey(dateKey) ?: Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return formatDateKey(cal)
    }

    fun daysInMonth(monthKey: String): Int {
        val cal = parseMonthKey(monthKey) ?: Calendar.getInstance()
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * Returns 0 = Monday .. 6 = Sunday for the 1st day of the given monthKey.
     */
    fun firstWeekdayOffsetMondayFirst(monthKey: String): Int {
        val cal = parseMonthKey(monthKey) ?: Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val dow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2 .. Sat=7
        return (dow + 5) % 7
    }

    fun buildDateKeyForDay(monthKey: String, dayOfMonth: Int): String {
        return "$monthKey-${dayOfMonth.toString().padStart(2, '0')}"
    }

    fun formatNowTimestamp(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", spanishLocale)
        return sdf.format(Date())
    }

    fun formatTime(hour: Int, minute: Int): String {
        return String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }
}
