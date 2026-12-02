package com.eeseka.nimbat.find_it.presentation.util

private const val SECONDS_PER_MINUTE = 60

fun formatHuntTime(seconds: Int): String {
    val minutes = seconds / SECONDS_PER_MINUTE
    val rest = (seconds % SECONDS_PER_MINUTE).toString().padStart(2, '0')
    return "$minutes:$rest"
}
