package com.cyril.pingpoint.ui.places.visits

import android.os.Build
import androidx.annotation.RequiresApi
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

data class DaySegment(
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int
)

data class NormalizedSegment(
    val startFraction: Float,
    val endFraction: Float
)

data class PixelSegment(
    val leftPx: Int,
    val widthPx: Int
)

object TimelineMath {

    private const val MINUTES_PER_DAY = 1440f

    @RequiresApi(Build.VERSION_CODES.O)
    fun fromMillis(startMillis: Long, endMillis: Long): DaySegment {
        val zone = ZoneId.systemDefault()

        val start = Instant.ofEpochMilli(startMillis).atZone(zone)
        val end = Instant.ofEpochMilli(endMillis).atZone(zone)

        val startMinute = start.hour * 60 + start.minute
        val endMinute = end.hour * 60 + end.minute

        val safeEnd = if (endMinute == 0 && endMillis > startMillis) 1440 else endMinute

        return DaySegment(
            startMinuteOfDay = startMinute.coerceIn(0, 1440),
            endMinuteOfDay = safeEnd.coerceIn(0, 1440)
        )
    }

    fun toNormalized(segment: DaySegment): NormalizedSegment {
        val start = segment.startMinuteOfDay.coerceIn(0, 1440)
        val end = segment.endMinuteOfDay.coerceIn(0, 1440)

        return NormalizedSegment(
            startFraction = start / MINUTES_PER_DAY,
            endFraction = end / MINUTES_PER_DAY
        )
    }

    fun toPixelSegment(
        normalized: NormalizedSegment,
        hostWidthPx: Int,
        minVisiblePx: Int = 3,
        hideIfUnderPx: Int = 2
    ): PixelSegment? {
        val start = normalized.startFraction.coerceIn(0f, 1f)
        val end = normalized.endFraction.coerceIn(0f, 1f)

        if (end <= start || hostWidthPx <= 0) return null

        val leftPx = (hostWidthPx * start).roundToInt()
        val rawWidthPx = (hostWidthPx * (end - start)).roundToInt()

        if (rawWidthPx < hideIfUnderPx) return null

        val widthPx = maxOf(rawWidthPx, minVisiblePx)

        return PixelSegment(
            leftPx = leftPx,
            widthPx = widthPx
        )
    }

    fun toPixelXForMinute(
        minuteOfDay: Int,
        hostWidthPx: Int
    ): Int {
        val clampedMinute = minuteOfDay.coerceIn(0, 1440)
        val fraction = clampedMinute / MINUTES_PER_DAY
        return (hostWidthPx * fraction).roundToInt()
    }
}