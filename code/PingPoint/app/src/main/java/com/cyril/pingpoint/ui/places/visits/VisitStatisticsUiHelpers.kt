package com.cyril.pingpoint.ui.places.visits

import java.time.LocalDate

data class WeekRowUi(
    val dayLabel: String,
    val date: LocalDate,
    val segments: List<TimeMillisSegment>,
    val showNowIndicator: Boolean,
    val nowMinuteOfDay: Int?
)

data class DayBlockUi(
    val label: String,
    val rangeStartMillis: Long,
    val rangeEndMillis: Long,
    val segments: List<TimeMillisSegment>,
    val showNowIndicator: Boolean,
    val nowMillis: Long?
)

data class TimeMillisSegment(
    val startMillis: Long,
    val endMillis: Long
)


data class SelectedPeriod(
    val scope: Scope,
    val anchorDate: LocalDate
)

enum class Scope {
    DAY, WEEK, MONTH, YEAR, WEEKDAY, ALL
}


enum class MonthMeasureMode {
    DURATION,
    VISITS
}

data class MonthWeekBarUi(
    val label: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val weekAnchorDate: LocalDate,
    val visitCount: Int,
    val totalDurationMillis: Long,
    val normalizedValue: Float
)

data class MonthChartUi(
    val weeks: List<MonthWeekBarUi>,
    val measureMode: MonthMeasureMode
)

