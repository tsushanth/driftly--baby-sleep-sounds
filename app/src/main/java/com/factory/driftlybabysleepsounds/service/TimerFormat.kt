package com.factory.driftlybabysleepsounds.service

/** Rounds remaining milliseconds up to whole minutes, so the last minute shows as "1 min". */
fun remainingMinutes(millis: Long): Long = (millis.coerceAtLeast(0) + 59_999L) / 60_000L

/** Formats a whole number of minutes as e.g. "59 min", "1 h" or "7 h 59 min". */
fun formatTimerMinutes(minutes: Long): String {
    val safe = minutes.coerceAtLeast(0)
    val hours = safe / 60
    val mins = safe % 60
    return when {
        hours == 0L -> "$mins min"
        mins == 0L -> "$hours h"
        else -> "$hours h $mins min"
    }
}
