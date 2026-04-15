package com.cyril.pingpoint.ui.places.visits

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.cyril.pingpoint.R
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@AndroidEntryPoint
class VisitStatisticsFragment : Fragment(R.layout.fragment_visit_statistics) {

    private val viewModel: VisitStatisticsViewModel by viewModels()

    private lateinit var tvPeriodLabel: TextView
    private lateinit var btnPrevious: ImageButton
    private lateinit var btnNext: ImageButton

    private lateinit var containerWeek: LinearLayout
    private lateinit var containerDay: LinearLayout
    private lateinit var containerComingSoon: LinearLayout

    private lateinit var layoutWeekRows: LinearLayout
    private lateinit var layoutDayRows: LinearLayout

    private lateinit var tvComingSoonTitle: TextView
    private lateinit var tvComingSoonSubtitle: TextView

    private lateinit var pillDay: TextView
    private lateinit var pillWeek: TextView
    private lateinit var pillMonth: TextView
    private lateinit var pillYear: TextView
    private lateinit var pillWeekday: TextView
    private lateinit var pillAll: TextView

    private lateinit var tvPlaceName: TextView
    private lateinit var tvPlaceMeta: TextView
    private lateinit var tvTotalVisits: TextView
    private lateinit var tvSinceLabel: TextView

    private lateinit var tvVisitsValue: TextView

    private lateinit var tvTotalTimeValue: TextView

    private lateinit var tvAverageValue : TextView

    private lateinit var tvLongestValue : TextView

    private lateinit var tvLongestDate: TextView

    private lateinit var containerMonth: LinearLayout
    private lateinit var layoutMonthRows: LinearLayout
    private lateinit var pillMonthDuration: TextView
    private lateinit var pillMonthVisits: TextView

    private lateinit var rvRecentVisits: RecyclerView
    private val visitsAdapter = VisitsAdapter()

    @Suppress("UNCHECKED_CAST")
    private val scopePills by lazy {
        mapOf(
            Scope.DAY to pillDay,
            Scope.WEEK to pillWeek,
            Scope.MONTH to pillMonth,
            Scope.YEAR to pillYear,
            Scope.WEEKDAY to pillWeekday,
            Scope.ALL to pillAll
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bindViews(view)
        bindClicks()
        bindObservers()

        tvPlaceMeta.visibility = View.GONE
        viewModel.start()
    }

    private fun bindViews(view: View) {
        tvPeriodLabel = view.findViewById(R.id.tvPeriodLabel)
        btnPrevious = view.findViewById(R.id.btnPrevious)
        btnNext = view.findViewById(R.id.btnNext)

        containerWeek = view.findViewById(R.id.containerWeek)
        containerDay = view.findViewById(R.id.containerDay)
        containerComingSoon = view.findViewById(R.id.containerComingSoon)

        layoutWeekRows = view.findViewById(R.id.layoutWeekRows)
        layoutDayRows = view.findViewById(R.id.layoutDayRows)

        tvComingSoonTitle = view.findViewById(R.id.tvComingSoonTitle)
        tvComingSoonSubtitle = view.findViewById(R.id.tvComingSoonSubtitle)

        pillDay = view.findViewById(R.id.pillDay)
        pillWeek = view.findViewById(R.id.pillWeek)
        pillMonth = view.findViewById(R.id.pillMonth)
        pillYear = view.findViewById(R.id.pillYear)
        pillWeekday = view.findViewById(R.id.pillWeekday)
        pillAll = view.findViewById(R.id.pillAll)

        tvPlaceName = view.findViewById(R.id.tvPlaceName)
        tvPlaceMeta = view.findViewById(R.id.tvPlaceMeta)
        tvTotalVisits = view.findViewById(R.id.tvTotalVisits)
        tvSinceLabel = view.findViewById(R.id.tvSinceLabel)
        tvVisitsValue = view.findViewById(R.id.tvVisitsValue)

        tvTotalTimeValue = view.findViewById(R.id.tvTotalTimeValue)
        tvAverageValue = view.findViewById(R.id.tvAverageValue)
        tvLongestValue = view.findViewById(R.id.tvLongestValue)
        tvLongestDate = view.findViewById(R.id.tvLongestDate)

        containerMonth = view.findViewById(R.id.containerMonth)
        layoutMonthRows = view.findViewById(R.id.layoutMonthRows)
        pillMonthDuration = view.findViewById(R.id.pillMonthDuration)
        pillMonthVisits = view.findViewById(R.id.pillMonthVisits)


        rvRecentVisits = view.findViewById(R.id.rvRecentVisits)
        rvRecentVisits.layoutManager = LinearLayoutManager(requireContext())
        rvRecentVisits.adapter = visitsAdapter
        rvRecentVisits.isNestedScrollingEnabled = false
    }

    private fun bindClicks() {
        pillDay.setOnClickListener {
            viewModel.openDayForToday()
        }

        pillWeek.setOnClickListener {
            viewModel.selectScope(Scope.WEEK)
        }

        pillMonth.setOnClickListener {
            viewModel.selectScope(Scope.MONTH)
        }

        pillYear.setOnClickListener {
            viewModel.selectScope(Scope.YEAR)
        }

        pillWeekday.setOnClickListener {
            viewModel.selectScope(Scope.WEEKDAY)
        }

        pillAll.setOnClickListener {
            viewModel.selectScope(Scope.ALL)
        }

        btnPrevious.setOnClickListener {
            viewModel.goPrevious()
        }

        btnNext.setOnClickListener {
            viewModel.goNext()
        }

        pillMonthDuration.setOnClickListener {
            viewModel.setMonthMeasureMode(MonthMeasureMode.DURATION)
        }

        pillMonthVisits.setOnClickListener {
            viewModel.setMonthMeasureMode(MonthMeasureMode.VISITS)
        }
    }

    private fun bindObservers() {
        viewModel.scope.observe(viewLifecycleOwner) { scope ->
            renderScope(scope)
            updatePillStyles(scope)
        }

        viewModel.periodLabel.observe(viewLifecycleOwner) { label ->
            tvPeriodLabel.text = label
        }

        viewModel.comingSoonTitle.observe(viewLifecycleOwner) { title ->
            tvComingSoonTitle.text = title
        }

        viewModel.comingSoonSubtitle.observe(viewLifecycleOwner) { subtitle ->
            tvComingSoonSubtitle.text = subtitle
        }

        viewModel.placeName.observe(viewLifecycleOwner) { placeName ->
            tvPlaceName.text = placeName
        }

        viewModel.lifetimeTotalVisits.observe(viewLifecycleOwner) { totalVisits ->
            tvTotalVisits.text = totalVisits.toString()
        }

        viewModel.sinceLabel.observe(viewLifecycleOwner) { since ->
            tvSinceLabel.text = since
        }

        viewModel.weekRows.observe(viewLifecycleOwner) { rows ->
            renderWeekRows(rows)
        }

        viewModel.dayBlocks.observe(viewLifecycleOwner) { blocks ->
            renderDayBlocks(blocks)
        }

        viewModel.canGoPrevious.observe(viewLifecycleOwner) { enabled ->
            applyNavButtonState(btnPrevious, enabled)
        }

        viewModel.canGoNext.observe(viewLifecycleOwner) { enabled ->
            applyNavButtonState(btnNext, enabled)
        }

        viewModel.periodVisitCount.observe(viewLifecycleOwner) {
            tvVisitsValue.text = it.toString()
        }

        viewModel.periodTotalDurationMillis.observe(viewLifecycleOwner) {
            tvTotalTimeValue.text = formatDuration(it)
        }

        viewModel.periodAverageMillis.observe(viewLifecycleOwner) {
            tvAverageValue.text = formatDuration(it)
        }

        viewModel.monthChart.observe(viewLifecycleOwner) { chart ->
            renderMonthChart(chart)
            updateMonthMeasureToggle(chart.measureMode)
        }

        viewModel.periodLongestVisit.observe(viewLifecycleOwner) { visit ->
            if (visit == null) {
                tvLongestValue.text = "—"
                tvLongestDate.text = ""
                return@observe
            }

            val duration = (visit.exitAt ?: System.currentTimeMillis()) - visit.enterAt
            tvLongestValue.text = formatDuration(duration)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val date = Instant.ofEpochMilli(visit.enterAt)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()

                val month = date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                val day = date.dayOfMonth
                val weekday = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())

                tvLongestDate.text = "$weekday, $month $day"
            }
        }

        viewModel.periodVisits.observe(viewLifecycleOwner) { rows ->
            visitsAdapter.submitList(rows)
        }
    }

    private fun renderScope(scope: Scope) {
        when (scope) {
            Scope.WEEK -> {
                containerWeek.visibility = View.VISIBLE
                containerDay.visibility = View.GONE
                containerMonth.visibility = View.GONE
                containerComingSoon.visibility = View.GONE
            }

            Scope.DAY -> {
                containerWeek.visibility = View.GONE
                containerDay.visibility = View.VISIBLE
                containerMonth.visibility = View.GONE
                containerComingSoon.visibility = View.GONE
            }

            Scope.MONTH -> {
                containerWeek.visibility = View.GONE
                containerDay.visibility = View.GONE
                containerMonth.visibility = View.VISIBLE
                containerComingSoon.visibility = View.GONE
            }

            else -> {
                containerWeek.visibility = View.GONE
                containerDay.visibility = View.GONE
                containerMonth.visibility = View.GONE
                containerComingSoon.visibility = View.VISIBLE
            }
        }
    }

    private fun applyNavButtonState(button: ImageButton, enabled: Boolean) {
        button.isEnabled = enabled
        button.alpha = if (enabled) 1f else 0.28f
    }

    private fun updatePillStyles(selectedScope: Scope) {
        val activeBg = R.drawable.bg_pill_active
        val inactiveBg = R.drawable.bg_pill_inactive
        val activeText = ContextCompat.getColor(requireContext(), android.R.color.black)
        val inactiveText = ContextCompat.getColor(requireContext(), android.R.color.white)

        scopePills.forEach { (scope, textView) ->
            val isActive = scope == selectedScope
            textView.setBackgroundResource(if (isActive) activeBg else inactiveBg)
            textView.setTextColor(if (isActive) activeText else inactiveText)
            textView.alpha = if (isActive) 1f else 0.72f
        }
    }

    private fun renderWeekRows(rows: List<WeekRowUi>) {
        layoutWeekRows.removeAllViews()

        val inflater = layoutInflater
        rows.forEach { rowData ->
            val row = inflater.inflate(
                R.layout.item_week_timeline_row,
                layoutWeekRows,
                false
            )

            row.findViewById<TextView>(R.id.tvDayLabel).text = rowData.dayLabel

            row.setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    viewModel.openDay(rowData.date)
                }
            }

            val timelineHost = row.findViewById<FrameLayout>(R.id.timelineHost)
            renderFullDaySegments(
                timelineHost = timelineHost,
                segments = rowData.segments,
                showNowIndicator = rowData.showNowIndicator,
                nowMinuteOfDay = rowData.nowMinuteOfDay
            )

            layoutWeekRows.addView(row)
        }
    }

    private fun renderDayBlocks(blocks: List<DayBlockUi>) {
        layoutDayRows.removeAllViews()

        val inflater = layoutInflater
        blocks.forEach { block ->
            val row = inflater.inflate(
                R.layout.item_day_timeline_row,
                layoutDayRows,
                false
            )

            row.findViewById<TextView>(R.id.tvBlockLabel).text = block.label

            val timelineHost = row.findViewById<FrameLayout>(R.id.timelineHost)
            renderRangeSegments(
                timelineHost = timelineHost,
                segments = block.segments,
                rangeStartMillis = block.rangeStartMillis,
                rangeEndMillis = block.rangeEndMillis,
                showNowIndicator = block.showNowIndicator,
                nowMillis = block.nowMillis
            )

            layoutDayRows.addView(row)
        }
    }

    private fun renderFullDaySegments(
        timelineHost: FrameLayout,
        segments: List<TimeMillisSegment>,
        showNowIndicator: Boolean,
        nowMinuteOfDay: Int?
    ) {
        timelineHost.post {
            val hostWidth = timelineHost.width
            if (hostWidth <= 0) return@post

            clearDynamicTimelineChildren(timelineHost)

            segments.forEach { segment ->
                val daySegment = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    TimelineMath.fromMillis(
                        startMillis = segment.startMillis,
                        endMillis = segment.endMillis
                    )
                } else {
                    return@forEach
                }

                val normalized = TimelineMath.toNormalized(daySegment)
                val pixelSegment = TimelineMath.toPixelSegment(
                    normalized = normalized,
                    hostWidthPx = hostWidth,
                    minVisiblePx = 3,
                    hideIfUnderPx = 2
                ) ?: return@forEach

                addSegmentView(
                    timelineHost = timelineHost,
                    leftPx = pixelSegment.leftPx,
                    widthPx = pixelSegment.widthPx
                )
            }

            if (showNowIndicator && nowMinuteOfDay != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                renderNowIndicator(timelineHost, hostWidth, nowMinuteOfDay)
            }
        }
    }

    private fun renderRangeSegments(
        timelineHost: FrameLayout,
        segments: List<TimeMillisSegment>,
        rangeStartMillis: Long,
        rangeEndMillis: Long,
        showNowIndicator: Boolean,
        nowMillis: Long?
    ) {
        timelineHost.post {
            val hostWidth = timelineHost.width
            if (hostWidth <= 0) return@post

            clearDynamicTimelineChildren(timelineHost)

            val rangeDurationMillis = (rangeEndMillis - rangeStartMillis).coerceAtLeast(1L)

            segments.forEach { segment ->
                val clampedStart = segment.startMillis.coerceIn(rangeStartMillis, rangeEndMillis)
                val clampedEnd = segment.endMillis.coerceIn(rangeStartMillis, rangeEndMillis)

                if (clampedEnd <= clampedStart) return@forEach

                val normalized = NormalizedSegment(
                    startFraction = (clampedStart - rangeStartMillis).toFloat() / rangeDurationMillis.toFloat(),
                    endFraction = (clampedEnd - rangeStartMillis).toFloat() / rangeDurationMillis.toFloat()
                )

                val pixelSegment = TimelineMath.toPixelSegment(
                    normalized = normalized,
                    hostWidthPx = hostWidth,
                    minVisiblePx = 3,
                    hideIfUnderPx = 2
                ) ?: return@forEach

                addSegmentView(
                    timelineHost = timelineHost,
                    leftPx = pixelSegment.leftPx,
                    widthPx = pixelSegment.widthPx
                )
            }

            if (showNowIndicator && nowMillis != null) {
                renderRangeNowIndicator(
                    timelineHost = timelineHost,
                    hostWidth = hostWidth,
                    nowMillis = nowMillis,
                    rangeStartMillis = rangeStartMillis,
                    rangeEndMillis = rangeEndMillis
                )
            }
        }
    }

    private fun renderRangeNowIndicator(
        timelineHost: FrameLayout,
        hostWidth: Int,
        nowMillis: Long,
        rangeStartMillis: Long,
        rangeEndMillis: Long
    ) {
        val rangeDurationMillis = (rangeEndMillis - rangeStartMillis).coerceAtLeast(1L)
        val clampedNow = nowMillis.coerceIn(rangeStartMillis, rangeEndMillis)
        val fraction = (clampedNow - rangeStartMillis).toFloat() / rangeDurationMillis.toFloat()
        val x = (hostWidth * fraction).roundToInt()

        val indicator = View(requireContext()).apply {
            setBackgroundColor(Color.parseColor("#FF453A"))
        }

        val lp = FrameLayout.LayoutParams(
            dpToPx(2),
            dpToPx(28)
        ).apply {
            leftMargin = (x - dpToPx(1)).coerceAtLeast(0)
            gravity = Gravity.CENTER_VERTICAL
        }

        timelineHost.addView(indicator, lp)
    }

    private fun renderMonthChart(chart: MonthChartUi) {
        layoutMonthRows.removeAllViews()

        val inflater = layoutInflater
        chart.weeks.forEach { week ->
            val row = inflater.inflate(
                R.layout.item_month_timeline_row,
                layoutMonthRows,
                false
            )

            val tvLabel = row.findViewById<TextView>(R.id.tvMonthWeekLabel)
            val barHost = row.findViewById<FrameLayout>(R.id.monthBarHost)
            val tvValue = row.findViewById<TextView>(R.id.tvMonthBarValue)

            tvLabel.text = week.label
            tvValue.text = when (chart.measureMode) {
                MonthMeasureMode.DURATION -> formatDuration(week.totalDurationMillis)
                MonthMeasureMode.VISITS -> "${week.visitCount}"
            }

            renderMonthBar(
                barHost = barHost,
                normalizedValue = week.normalizedValue
            )

            row.setOnClickListener {
                viewModel.openWeek(week.weekAnchorDate)
            }

            layoutMonthRows.addView(row)
        }
    }

    private fun renderMonthBar(
        barHost: FrameLayout,
        normalizedValue: Float
    ) {
        barHost.post {
            val hostWidth = barHost.width
            if (hostWidth <= 0) return@post

            while (barHost.childCount > 1) {
                barHost.removeViewAt(1)
            }

            if (normalizedValue <= 0f) return@post

            val maxFillFraction = 0.8f
            val widthPx = (hostWidth * maxFillFraction * normalizedValue.coerceIn(0f, 1f)).roundToInt()

            if (widthPx <= 0) return@post

            val fillView = View(requireContext()).apply {
                background = ContextCompat.getDrawable(
                    context,
                    R.drawable.bg_timeline_segment
                )
            }

            val lp = FrameLayout.LayoutParams(
                widthPx,
                FrameLayout.LayoutParams.MATCH_PARENT
            ).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
            }

            barHost.addView(fillView, lp)
        }
    }

    private fun updateMonthMeasureToggle(mode: MonthMeasureMode) {
        val activeBg = R.drawable.bg_pill_active
        val inactiveBg = R.drawable.bg_pill_inactive
        val activeText = ContextCompat.getColor(requireContext(), android.R.color.black)
        val inactiveText = ContextCompat.getColor(requireContext(), android.R.color.white)

        val durationActive = mode == MonthMeasureMode.DURATION
        pillMonthDuration.setBackgroundResource(if (durationActive) activeBg else inactiveBg)
        pillMonthDuration.setTextColor(if (durationActive) activeText else inactiveText)
        pillMonthDuration.alpha = if (durationActive) 1f else 0.72f

        val visitsActive = mode == MonthMeasureMode.VISITS
        pillMonthVisits.setBackgroundResource(if (visitsActive) activeBg else inactiveBg)
        pillMonthVisits.setTextColor(if (visitsActive) activeText else inactiveText)
        pillMonthVisits.alpha = if (visitsActive) 1f else 0.72f
    }

    private fun clearDynamicTimelineChildren(timelineHost: FrameLayout) {
        while (timelineHost.childCount > 1) {
            timelineHost.removeViewAt(1)
        }
    }

    private fun addSegmentView(
        timelineHost: FrameLayout,
        leftPx: Int,
        widthPx: Int
    ) {
        val segmentView = View(requireContext()).apply {
            background = ContextCompat.getDrawable(
                context,
                R.drawable.bg_timeline_segment
            )
        }

        val lp = FrameLayout.LayoutParams(
            widthPx,
            dpToPx(20)
        ).apply {
            leftMargin = leftPx
            gravity = Gravity.CENTER_VERTICAL
        }

        timelineHost.addView(segmentView, lp)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun renderNowIndicator(
        timelineHost: FrameLayout,
        hostWidth: Int,
        nowMinuteOfDay: Int
    ) {
        val x = TimelineMath.toPixelXForMinute(
            minuteOfDay = nowMinuteOfDay,
            hostWidthPx = hostWidth
        )

        val indicator = View(requireContext()).apply {
            setBackgroundColor(Color.parseColor("#FF453A"))
        }

        val lp = FrameLayout.LayoutParams(
            dpToPx(2),
            dpToPx(28)
        ).apply {
            leftMargin = (x - dpToPx(1)).coerceAtLeast(0)
            gravity = Gravity.CENTER_VERTICAL
        }

        timelineHost.addView(indicator, lp)
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).roundToInt()
    }

    private fun formatDuration(ms: Long): String {
        val minutes = ms / 60000
        val hours = minutes / 60
        val remainingMinutes = minutes % 60

        return if (hours > 0) {
            "${hours}h ${remainingMinutes}m"
        } else {
            "${remainingMinutes}m"
        }
    }
}