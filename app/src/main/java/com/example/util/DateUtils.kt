package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class WeekDayChip(
    val dateKey: String,
    val weekdayShort: String,
    val dayNumber: String,
    val isFuture: Boolean
)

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

    fun buildWeekStripEndingTodayOrAround(selectedDateKey: String): List<WeekDayChip> {
        val today = todayDateKey()
        val endCal = parseDateKey(selectedDateKey) ?: Calendar.getInstance()
        // Show 7 days centered/ending near selectedDateKey, shifted so today isn't followed by many empty future days
        val todayCal = parseDateKey(today) ?: Calendar.getInstance()
        if (endCal.after(todayCal)) {
            endCal.time = todayCal.time
        } else {
            // Try putting selected date at position 5 (index 5 of 0..6) unless that exceeds today
            val candidateEnd = (endCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            endCal.time = if (candidateEnd.after(todayCal)) todayCal.time else candidateEnd.time
        }

        val startCal = (endCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -6) }
        return (0..6).map { offset ->
            val c = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
            val key = formatDateKey(c)
            val wd = when (c.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "LU"
                Calendar.TUESDAY -> "MA"
                Calendar.WEDNESDAY -> "MI"
                Calendar.THURSDAY -> "JU"
                Calendar.FRIDAY -> "VI"
                Calendar.SATURDAY -> "SA"
                else -> "DO"
            }
            WeekDayChip(
                dateKey = key,
                weekdayShort = wd,
                dayNumber = c.get(Calendar.DAY_OF_MONTH).toString(),
                isFuture = key > today
            )
        }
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
        val dow = cal.get(Calendar.DAY_OF_WEEK)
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
