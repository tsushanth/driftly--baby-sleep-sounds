package com.factory.driftlybabysleepsounds.ui

/**
 * Formats remaining sleep timer time as "H:MM:SS" when an hour or more is left,
 * otherwise "MM:SS".
 */
fun formatTimerRemaining(millis: Long): String {
    val totalSeconds = millis.coerceAtLeast(0) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
