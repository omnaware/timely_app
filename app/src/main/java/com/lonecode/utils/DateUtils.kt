package com.lonecode.utils
import com.lonecode.home.WeekdayTab
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    fun getTodayFormatted(): String {
        val today = LocalDate.now()
        val formatter = DateTimeFormatter.ofPattern("d MMMM, yyyy", Locale.getDefault())
        return today.format(formatter)
    }

    fun getCurrentWeekdayTab(): WeekdayTab {
        val today = LocalDate.now().dayOfWeek.name.take(3).lowercase()
        return WeekdayTab.values().firstOrNull {
            it.label.lowercase().startsWith(today)
        } ?: WeekdayTab.MON // Fallback to Monday
    }
}
