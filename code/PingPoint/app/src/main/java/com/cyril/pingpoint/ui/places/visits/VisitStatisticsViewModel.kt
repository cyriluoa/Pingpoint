package com.cyril.pingpoint.ui.places.visits

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.dao.VisitDao
import com.cyril.pingpoint.data.local.entity.VisitEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class VisitStatisticsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val placeDao: PlaceDao,
    private val visitDao: VisitDao
) : ViewModel() {



    private val placeId: String = savedStateHandle["placeId"] ?: ""

    private val _scope = MutableLiveData(Scope.WEEK)
    val scope: LiveData<Scope> = _scope

    private val _placeName = MutableLiveData("Place")
    val placeName: LiveData<String> = _placeName

    private val _periodLabel = MutableLiveData("")
    val periodLabel: LiveData<String> = _periodLabel

    private val _comingSoonTitle = MutableLiveData("Coming soon")
    val comingSoonTitle: LiveData<String> = _comingSoonTitle

    private val _comingSoonSubtitle = MutableLiveData("This view is not built yet.")
    val comingSoonSubtitle: LiveData<String> = _comingSoonSubtitle

    private val _weekRows = MutableLiveData<List<WeekRowUi>>(emptyList())
    val weekRows: LiveData<List<WeekRowUi>> = _weekRows

    private val _dayBlocks = MutableLiveData<List<DayBlockUi>>(emptyList())
    val dayBlocks: LiveData<List<DayBlockUi>> = _dayBlocks

    private val _canGoPrevious = MutableLiveData(false)
    val canGoPrevious: LiveData<Boolean> = _canGoPrevious

    private val _canGoNext = MutableLiveData(false)
    val canGoNext: LiveData<Boolean> = _canGoNext

    private val _lifetimeTotalVisits = MutableLiveData(0)
    val lifetimeTotalVisits: LiveData<Int> = _lifetimeTotalVisits

    private val _sinceLabel = MutableLiveData("Since —")
    val sinceLabel: LiveData<String> = _sinceLabel

    private val _periodVisitCount = MutableLiveData(0)
    val periodVisitCount: LiveData<Int> = _periodVisitCount

    private val _periodTotalDurationMillis = MutableLiveData(0L)
    val periodTotalDurationMillis: LiveData<Long> = _periodTotalDurationMillis

    private val _periodAverageMillis = MutableLiveData(0L)
    val periodAverageMillis: LiveData<Long> = _periodAverageMillis

    private val _periodLongestVisit = MutableLiveData<VisitEntity?>(null)
    val periodLongestVisit: LiveData<VisitEntity?> = _periodLongestVisit

    private val _periodVisits = MutableLiveData<List<VisitRowUi>>(emptyList())
    val periodVisits: LiveData<List<VisitRowUi>> = _periodVisits



    @RequiresApi(Build.VERSION_CODES.O)
    private val _selectedPeriod = MutableLiveData(
        SelectedPeriod(
            scope = Scope.WEEK,
            anchorDate = LocalDate.now(ZoneId.systemDefault())
        )
    )
    @RequiresApi(Build.VERSION_CODES.O)
    val selectedPeriod: LiveData<SelectedPeriod> = _selectedPeriod

    private var cachedVisits: List<VisitEntity> = emptyList()


    @RequiresApi(Build.VERSION_CODES.O)
    private var earliestWeekStart: LocalDate? = null

    @RequiresApi(Build.VERSION_CODES.O)
    private var earliestDay: LocalDate? = null


    private val _monthMeasureMode = MutableLiveData(MonthMeasureMode.DURATION)
    val monthMeasureMode: LiveData<MonthMeasureMode> = _monthMeasureMode

    private val _monthChart = MutableLiveData(
        MonthChartUi(
            weeks = emptyList(),
            measureMode = MonthMeasureMode.DURATION
        )
    )
    val monthChart: LiveData<MonthChartUi> = _monthChart


    @RequiresApi(Build.VERSION_CODES.O)
    private fun currentSelectedPeriod(): SelectedPeriod {
        return _selectedPeriod.value
            ?: SelectedPeriod(
                scope = Scope.WEEK,
                anchorDate = LocalDate.now(ZoneId.systemDefault())
            )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun normalizedWeekStart(anchorDate: LocalDate): LocalDate {
        return anchorDate.with(DayOfWeek.MONDAY)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun normalizedMonthStart(anchorDate: LocalDate): LocalDate {
        return anchorDate.withDayOfMonth(1)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun normalizedYearStart(anchorDate: LocalDate): LocalDate {
        return anchorDate.withDayOfYear(1)
    }



    fun start() {
        if (placeId.isBlank()) return

        loadPlaceName()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            _selectedPeriod.value = SelectedPeriod(
                scope = Scope.WEEK,
                anchorDate = LocalDate.now(ZoneId.systemDefault())
            )
            observeVisits()
        }
    }

    fun selectScope(scope: Scope) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            _scope.value = scope
            return
        }

        val current = currentSelectedPeriod()
        val today = LocalDate.now(ZoneId.systemDefault())

        val next = when (scope) {
            Scope.DAY -> SelectedPeriod(
                scope = Scope.DAY,
                anchorDate = today
            )

            Scope.WEEK -> SelectedPeriod(
                scope = Scope.WEEK,
                anchorDate = current.anchorDate
            )

            Scope.MONTH -> SelectedPeriod(
                scope = Scope.MONTH,
                anchorDate = current.anchorDate
            )

            Scope.YEAR -> SelectedPeriod(
                scope = Scope.YEAR,
                anchorDate = current.anchorDate
            )

            Scope.WEEKDAY -> SelectedPeriod(
                scope = Scope.WEEKDAY,
                anchorDate = current.anchorDate
            )

            Scope.ALL -> SelectedPeriod(
                scope = Scope.ALL,
                anchorDate = current.anchorDate
            )
        }

        _selectedPeriod.value = next
        onSelectedPeriodChanged()
    }

    fun goPrevious() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val current = currentSelectedPeriod()

        val next = when (current.scope) {
            Scope.WEEK -> {
                val currentWeekStart = normalizedWeekStart(current.anchorDate)
                val earliest = earliestWeekStart ?: return
                if (currentWeekStart <= earliest) return

                SelectedPeriod(
                    scope = Scope.WEEK,
                    anchorDate = current.anchorDate.minusWeeks(1)
                )
            }

            Scope.DAY -> {
                val earliest = earliestDay ?: return
                if (current.anchorDate <= earliest) return

                SelectedPeriod(
                    scope = Scope.DAY,
                    anchorDate = current.anchorDate.minusDays(1)
                )
            }

            Scope.MONTH -> SelectedPeriod(
                scope = Scope.MONTH,
                anchorDate = current.anchorDate.minusMonths(1)
            )

            Scope.YEAR -> SelectedPeriod(
                scope = Scope.YEAR,
                anchorDate = current.anchorDate.minusYears(1)
            )

            else -> return
        }

        _selectedPeriod.value = next
        onSelectedPeriodChanged()
    }

    fun goNext() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val current = currentSelectedPeriod()
        val today = LocalDate.now(ZoneId.systemDefault())

        val next = when (current.scope) {
            Scope.WEEK -> {
                val currentWeekStart = normalizedWeekStart(current.anchorDate)
                val latestWeekStart = normalizedWeekStart(today)
                if (currentWeekStart >= latestWeekStart) return

                SelectedPeriod(
                    scope = Scope.WEEK,
                    anchorDate = current.anchorDate.plusWeeks(1)
                )
            }

            Scope.DAY -> {
                if (current.anchorDate >= today) return

                SelectedPeriod(
                    scope = Scope.DAY,
                    anchorDate = current.anchorDate.plusDays(1)
                )
            }

            Scope.MONTH -> {
                val currentMonthStart = normalizedMonthStart(current.anchorDate)
                val latestMonthStart = normalizedMonthStart(today)
                if (currentMonthStart >= latestMonthStart) return

                SelectedPeriod(
                    scope = Scope.MONTH,
                    anchorDate = current.anchorDate.plusMonths(1)
                )
            }

            Scope.YEAR -> {
                val currentYearStart = normalizedYearStart(current.anchorDate)
                val latestYearStart = normalizedYearStart(today)
                if (currentYearStart >= latestYearStart) return

                SelectedPeriod(
                    scope = Scope.YEAR,
                    anchorDate = current.anchorDate.plusYears(1)
                )
            }

            else -> return
        }

        _selectedPeriod.value = next
        onSelectedPeriodChanged()
    }

    fun openDayForToday() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        _selectedPeriod.value = SelectedPeriod(
            scope = Scope.DAY,
            anchorDate = LocalDate.now(ZoneId.systemDefault())
        )
        onSelectedPeriodChanged()
    }

    fun openDay(date: LocalDate) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        _selectedPeriod.value = SelectedPeriod(
            scope = Scope.DAY,
            anchorDate = date
        )
        onSelectedPeriodChanged()
    }

    fun openWeek(date: LocalDate) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        _selectedPeriod.value = SelectedPeriod(
            scope = Scope.WEEK,
            anchorDate = date
        )
        onSelectedPeriodChanged()
    }

    private fun loadPlaceName() {
        viewModelScope.launch {
            val place = placeDao.getById(placeId)
            if (place != null) {
                _placeName.postValue(place.name)
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun observeVisits() {
        viewModelScope.launch {
            visitDao.observeForPlace(placeId).collectLatest { visits ->
                cachedVisits = visits

                _lifetimeTotalVisits.value = visits.size
                _sinceLabel.value = buildSinceLabel(visits)

                earliestDay = visits
                    .minByOrNull { it.enterAt }
                    ?.let { visit ->
                        Instant.ofEpochMilli(visit.enterAt)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                    }

                earliestWeekStart = earliestDay?.with(DayOfWeek.MONDAY)

                val current = currentSelectedPeriod()

                val adjusted = when (current.scope) {
                    Scope.DAY -> {
                        val firstDay = earliestDay
                        if (firstDay != null && current.anchorDate < firstDay) {
                            current.copy(anchorDate = firstDay)
                        } else {
                            current
                        }
                    }

                    Scope.WEEK -> {
                        val firstWeek = earliestWeekStart
                        val currentWeekStart = normalizedWeekStart(current.anchorDate)
                        if (firstWeek != null && currentWeekStart < firstWeek) {
                            current.copy(anchorDate = firstWeek)
                        } else {
                            current
                        }
                    }

                    else -> current
                }

                _selectedPeriod.value = adjusted
                onSelectedPeriodChanged()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildSinceLabel(visits: List<VisitEntity>): String {
        val earliestVisit = visits.minByOrNull { it.enterAt } ?: return "Since —"
        val date = Instant.ofEpochMilli(earliestVisit.enterAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()

        val month = date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        return "Since $month ${date.year}"
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun rebuildWeek(selected: SelectedPeriod) {
        val weekStart = normalizedWeekStart(selected.anchorDate)

        _periodLabel.value = formatWeekLabel(weekStart)
        _weekRows.value = buildWeekRows(cachedVisits, weekStart)

        val earliest = earliestWeekStart
        val current = currentWeekStart()

        _canGoPrevious.value = earliest != null && weekStart > earliest
        _canGoNext.value = weekStart < current
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun rebuildDay(selected: SelectedPeriod) {
        val day = selected.anchorDate

        _periodLabel.value = formatDayLabel(day)
        _dayBlocks.value = buildDayBlocks(cachedVisits, day)

        val today = LocalDate.now(ZoneId.systemDefault())
        _canGoPrevious.value = earliestDay != null && day > earliestDay
        _canGoNext.value = day < today
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildWeekRows(
        visits: List<VisitEntity>,
        weekStartDate: LocalDate
    ): List<WeekRowUi> {
        val zone = ZoneId.systemDefault()
        val weekStart = weekStartDate.atStartOfDay(zone)
        val weekEnd = weekStart.plusDays(7)

        val now = ZonedDateTime.now(zone)
        val isCurrentWeek = weekStartDate == currentWeekStart()
        val today = now.toLocalDate()

        val rowMap = linkedMapOf(
            DayOfWeek.MONDAY to mutableListOf<TimeMillisSegment>(),
            DayOfWeek.TUESDAY to mutableListOf(),
            DayOfWeek.WEDNESDAY to mutableListOf(),
            DayOfWeek.THURSDAY to mutableListOf(),
            DayOfWeek.FRIDAY to mutableListOf(),
            DayOfWeek.SATURDAY to mutableListOf(),
            DayOfWeek.SUNDAY to mutableListOf()
        )

        visits.forEach { visit ->
            val visitStart = Instant.ofEpochMilli(visit.enterAt).atZone(zone)
            val visitEnd = Instant.ofEpochMilli(visit.exitAt ?: System.currentTimeMillis()).atZone(zone)

            if (visitEnd <= weekStart || visitStart >= weekEnd) return@forEach

            var cursorStart = if (visitStart.isBefore(weekStart)) weekStart else visitStart
            val clampedEnd = if (visitEnd.isAfter(weekEnd)) weekEnd else visitEnd

            while (cursorStart < clampedEnd) {
                val currentDate = cursorStart.toLocalDate()
                val dayStart = currentDate.atStartOfDay(zone)
                val dayEnd = dayStart.plusDays(1)
                val segmentEnd = if (clampedEnd.isBefore(dayEnd)) clampedEnd else dayEnd

                rowMap[currentDate.dayOfWeek]?.add(
                    TimeMillisSegment(
                        startMillis = cursorStart.toInstant().toEpochMilli(),
                        endMillis = segmentEnd.toInstant().toEpochMilli()
                    )
                )

                cursorStart = segmentEnd
            }
        }

        fun row(
            label: String,
            dayOfWeek: DayOfWeek,
            indexInWeek: Int
        ): WeekRowUi {
            val rowDate = weekStartDate.plusDays(indexInWeek.toLong())
            val showNow = isCurrentWeek && rowDate == today
            val nowMinute = if (showNow) now.hour * 60 + now.minute else null

            return WeekRowUi(
                dayLabel = label,
                date = rowDate,
                segments = rowMap[dayOfWeek].orEmpty(),
                showNowIndicator = showNow,
                nowMinuteOfDay = nowMinute
            )
        }

        return listOf(
            row("Mon", DayOfWeek.MONDAY, 0),
            row("Tue", DayOfWeek.TUESDAY, 1),
            row("Wed", DayOfWeek.WEDNESDAY, 2),
            row("Thu", DayOfWeek.THURSDAY, 3),
            row("Fri", DayOfWeek.FRIDAY, 4),
            row("Sat", DayOfWeek.SATURDAY, 5),
            row("Sun", DayOfWeek.SUNDAY, 6)
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildDayBlocks(
        visits: List<VisitEntity>,
        day: LocalDate
    ): List<DayBlockUi> {
        val zone = ZoneId.systemDefault()
        val dayStart = day.atStartOfDay(zone)
        val dayEnd = dayStart.plusDays(1)

        val now = ZonedDateTime.now(zone)
        val isToday = day == now.toLocalDate()
        val nowMillis = now.toInstant().toEpochMilli()

        val ranges = listOf(
            "12a–4a" to (dayStart to dayStart.plusHours(4)),
            "4a–8a" to (dayStart.plusHours(4) to dayStart.plusHours(8)),
            "8a–12p" to (dayStart.plusHours(8) to dayStart.plusHours(12)),
            "12p–4p" to (dayStart.plusHours(12) to dayStart.plusHours(16)),
            "4p–8p" to (dayStart.plusHours(16) to dayStart.plusHours(20)),
            "8p–12a" to (dayStart.plusHours(20) to dayEnd)
        )

        return ranges.map { (label, range) ->
            val blockStart = range.first
            val blockEnd = range.second

            val segments = mutableListOf<TimeMillisSegment>()

            visits.forEach { visit ->
                val visitStart = Instant.ofEpochMilli(visit.enterAt).atZone(zone)
                val visitEnd = Instant.ofEpochMilli(visit.exitAt ?: System.currentTimeMillis()).atZone(zone)

                if (visitEnd <= blockStart || visitStart >= blockEnd) return@forEach

                val clampedStart = if (visitStart.isBefore(blockStart)) blockStart else visitStart
                val clampedEnd = if (visitEnd.isAfter(blockEnd)) blockEnd else visitEnd

                if (clampedEnd > clampedStart) {
                    segments.add(
                        TimeMillisSegment(
                            startMillis = clampedStart.toInstant().toEpochMilli(),
                            endMillis = clampedEnd.toInstant().toEpochMilli()
                        )
                    )
                }
            }

            val blockStartMillis = blockStart.toInstant().toEpochMilli()
            val blockEndMillis = blockEnd.toInstant().toEpochMilli()
            val showNow = isToday && nowMillis in blockStartMillis until blockEndMillis

            DayBlockUi(
                label = label,
                rangeStartMillis = blockStartMillis,
                rangeEndMillis = blockEndMillis,
                segments = segments,
                showNowIndicator = showNow,
                nowMillis = if (showNow) nowMillis else null
            )
        }
    }

    fun setMonthMeasureMode(mode: MonthMeasureMode) {
        if (_monthMeasureMode.value == mode) return
        _monthMeasureMode.value = mode

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val selected = currentSelectedPeriod()
            if (selected.scope == Scope.MONTH) {
                rebuildMonth(selected)
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun computeStatsForPeriod(selected: SelectedPeriod) {
        val zone = ZoneId.systemDefault()

        val (startMillis, endMillis) = when (selected.scope) {
            Scope.DAY -> {
                val start = selected.anchorDate.atStartOfDay(zone)
                val end = start.plusDays(1)
                start.toInstant().toEpochMilli() to end.toInstant().toEpochMilli()
            }

            Scope.WEEK -> {
                val weekStart = normalizedWeekStart(selected.anchorDate).atStartOfDay(zone)
                val weekEnd = weekStart.plusDays(7)
                weekStart.toInstant().toEpochMilli() to weekEnd.toInstant().toEpochMilli()
            }

            Scope.MONTH -> {
                val monthStart = normalizedMonthStart(selected.anchorDate).atStartOfDay(zone)
                val monthEnd = monthStart.plusMonths(1)
                monthStart.toInstant().toEpochMilli() to monthEnd.toInstant().toEpochMilli()
            }

            else -> return
        }

        var totalDuration = 0L
        var count = 0
        var longest: VisitEntity? = null
        var longestDuration = 0L

        cachedVisits.forEach { visit ->
            val visitStart = visit.enterAt
            val visitEnd = visit.exitAt ?: System.currentTimeMillis()

            if (visitEnd <= startMillis || visitStart >= endMillis) return@forEach

            val clampedStart = maxOf(visitStart, startMillis)
            val clampedEnd = minOf(visitEnd, endMillis)

            val duration = (clampedEnd - clampedStart).coerceAtLeast(0L)

            if (duration > 0) {
                totalDuration += duration
                count++

                if (duration > longestDuration) {
                    longestDuration = duration
                    longest = visit
                }
            }
        }

        _periodVisitCount.value = count
        _periodTotalDurationMillis.value = totalDuration
        _periodAverageMillis.value = if (count > 0) totalDuration / count else 0
        _periodLongestVisit.value = longest
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun rebuildMonth(selected: SelectedPeriod) {
        val monthStart = normalizedMonthStart(selected.anchorDate)
        val mode = _monthMeasureMode.value ?: MonthMeasureMode.DURATION

        _periodLabel.value = formatMonthLabel(monthStart)
        _monthChart.value = buildMonthChart(
            monthStart = monthStart,
            mode = mode
        )

        val today = LocalDate.now(ZoneId.systemDefault())
        val currentMonthStart = normalizedMonthStart(today)

        _canGoPrevious.value = earliestDay != null &&
                monthStart > normalizedMonthStart(earliestDay!!)

        _canGoNext.value = monthStart < currentMonthStart
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildMonthChart(
        monthStart: LocalDate,
        mode: MonthMeasureMode
    ): MonthChartUi {
        val zone = ZoneId.systemDefault()
        val monthEndExclusive = monthStart.plusMonths(1)

        val rawWeeks = mutableListOf<MonthWeekBarUi>()

        var bucketStart = monthStart
        var isFirstBucket = true

        while (bucketStart < monthEndExclusive) {
            val bucketEndExclusive = if (isFirstBucket) {
                firstBucketEndExclusive(bucketStart, monthEndExclusive)
            } else {
                minOf(bucketStart.plusDays(7), monthEndExclusive)
            }

            var visitCount = 0
            var totalDurationMillis = 0L

            val bucketStartMillis = bucketStart.atStartOfDay(zone).toInstant().toEpochMilli()
            val bucketEndMillis = bucketEndExclusive.atStartOfDay(zone).toInstant().toEpochMilli()

            cachedVisits.forEach { visit ->
                val visitStart = visit.enterAt
                val visitEnd = visit.exitAt ?: System.currentTimeMillis()

                if (visitEnd <= bucketStartMillis || visitStart >= bucketEndMillis) return@forEach

                visitCount++

                val clampedStart = maxOf(visitStart, bucketStartMillis)
                val clampedEnd = minOf(visitEnd, bucketEndMillis)
                val duration = (clampedEnd - clampedStart).coerceAtLeast(0L)

                totalDurationMillis += duration
            }

            rawWeeks.add(
                MonthWeekBarUi(
                    label = formatMonthBucketLabel(bucketStart, bucketEndExclusive.minusDays(1)),
                    startDate = bucketStart,
                    endDate = bucketEndExclusive.minusDays(1),
                    weekAnchorDate = bucketStart,
                    visitCount = visitCount,
                    totalDurationMillis = totalDurationMillis,
                    normalizedValue = 0f
                )
            )

            bucketStart = bucketEndExclusive
            isFirstBucket = false
        }

        val maxValue = when (mode) {
            MonthMeasureMode.DURATION ->
                rawWeeks.maxOfOrNull { it.totalDurationMillis } ?: 0L

            MonthMeasureMode.VISITS ->
                rawWeeks.maxOfOrNull { it.visitCount.toLong() } ?: 0L
        }

        val normalizedWeeks = rawWeeks.map { week ->
            val rawValue = when (mode) {
                MonthMeasureMode.DURATION -> week.totalDurationMillis.toFloat()
                MonthMeasureMode.VISITS -> week.visitCount.toFloat()
            }

            val normalized = if (maxValue <= 0L) 0f else rawValue / maxValue.toFloat()

            week.copy(normalizedValue = normalized.coerceIn(0f, 1f))
        }

        return MonthChartUi(
            weeks = normalizedWeeks,
            measureMode = mode
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun computeVisitsForPeriod(selected: SelectedPeriod) {
        val zone = ZoneId.systemDefault()

        val (startMillis, endMillis) = when (selected.scope) {
            Scope.DAY -> {
                val start = selected.anchorDate.atStartOfDay(zone)
                val end = start.plusDays(1)
                start.toInstant().toEpochMilli() to end.toInstant().toEpochMilli()
            }

            Scope.WEEK -> {
                val weekStart = normalizedWeekStart(selected.anchorDate).atStartOfDay(zone)
                val weekEnd = weekStart.plusDays(7)
                weekStart.toInstant().toEpochMilli() to weekEnd.toInstant().toEpochMilli()
            }

            Scope.MONTH -> {
                val monthStart = normalizedMonthStart(selected.anchorDate).atStartOfDay(zone)
                val monthEnd = monthStart.plusMonths(1)
                monthStart.toInstant().toEpochMilli() to monthEnd.toInstant().toEpochMilli()
            }

            else -> {
                _periodVisits.value = emptyList()
                return
            }
        }

        val rows = cachedVisits
            .asSequence()
            .filter { visit ->
                val visitEnd = visit.exitAt ?: System.currentTimeMillis()
                visitEnd > startMillis && visit.enterAt < endMillis
            }
            .sortedByDescending { it.enterAt }
            .map { visit ->
                val visitEnd = visit.exitAt ?: System.currentTimeMillis()
                val clampedStart = maxOf(visit.enterAt, startMillis)
                val clampedEnd = minOf(visitEnd, endMillis)

                VisitRowUi(
                    id = visit.id,
                    enterAt = visit.enterAt,
                    exitAt = visit.exitAt,
                    durationMillis = if (clampedEnd > clampedStart) clampedEnd - clampedStart else 0L
                )
            }
            .toList()

        _periodVisits.value = rows
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun currentWeekStart(): LocalDate {
        return ZonedDateTime.now(ZoneId.systemDefault())
            .toLocalDate()
            .with(DayOfWeek.MONDAY)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun formatWeekLabel(weekStart: LocalDate): String {
        val weekEnd = weekStart.plusDays(6)

        val startMonth = weekStart.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        val endMonth = weekEnd.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())

        return if (weekStart.month == weekEnd.month) {
            "$startMonth ${weekStart.dayOfMonth} – ${weekEnd.dayOfMonth}, ${weekEnd.year}"
        } else {
            "$startMonth ${weekStart.dayOfMonth} – $endMonth ${weekEnd.dayOfMonth}, ${weekEnd.year}"
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun formatDayLabel(day: LocalDate): String {
        val month = day.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        val weekday = day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
        return "$weekday, $month ${day.dayOfMonth}, ${day.year}"
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun formatMonthLabel(monthStart: LocalDate): String {
        val month = monthStart.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
        return "$month ${monthStart.year}"
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun formatMonthBucketLabel(start: LocalDate, end: LocalDate): String {
        val startMonth = start.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        val endMonth = end.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())

        return if (start.month == end.month) {
            "$startMonth ${start.dayOfMonth}–${end.dayOfMonth}"
        } else {
            "$startMonth ${start.dayOfMonth}–$endMonth ${end.dayOfMonth}"
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun firstBucketEndExclusive(monthStart: LocalDate, monthEndExclusive: LocalDate): LocalDate {
        val daysUntilSunday = DayOfWeek.SUNDAY.value - monthStart.dayOfWeek.value
        return minOf(monthStart.plusDays(daysUntilSunday.toLong() + 1L), monthEndExclusive)
    }




    @RequiresApi(Build.VERSION_CODES.O)
    private fun onSelectedPeriodChanged() {
        val selected = currentSelectedPeriod()

        _scope.value = selected.scope

        when (selected.scope) {
            Scope.DAY -> {
                rebuildDay(selected)
                computeStatsForPeriod(selected)
                computeVisitsForPeriod(selected)
            }

            Scope.WEEK -> {
                rebuildWeek(selected)
                computeStatsForPeriod(selected)
                computeVisitsForPeriod(selected)
            }

            Scope.MONTH -> {
                rebuildMonth(selected)
                computeStatsForPeriod(selected)
                computeVisitsForPeriod(selected)
            }

            Scope.YEAR -> {
                _periodLabel.value = "Year"
                _comingSoonTitle.value = "Year view"
                _comingSoonSubtitle.value = "Year statistics view is coming soon."
                _canGoPrevious.value = false
                _canGoNext.value = false
                _periodVisits.value = emptyList()
            }

            Scope.WEEKDAY -> {
                _periodLabel.value = "Weekday"
                _comingSoonTitle.value = "Weekday view"
                _comingSoonSubtitle.value = "Weekday statistics view is coming soon."
                _canGoPrevious.value = false
                _canGoNext.value = false
                _periodVisits.value = emptyList()
            }

            Scope.ALL -> {
                _periodLabel.value = "All time"
                _comingSoonTitle.value = "All-time view"
                _comingSoonSubtitle.value = "All-time statistics view is coming soon."
                _canGoPrevious.value = false
                _canGoNext.value = false
                _periodVisits.value = emptyList()
            }
        }
    }
}

