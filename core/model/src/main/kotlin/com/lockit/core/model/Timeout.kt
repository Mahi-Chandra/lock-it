package com.lockit.core.model

private const val TWO_MINUTES_MILLIS = 120_000L
private const val FIVE_MINUTES_MILLIS = 300_000L

enum class Timeout(
    val millis: Long,
) {
    IMMEDIATELY(0L),
    TWO_MIN(TWO_MINUTES_MILLIS),
    FIVE_MIN(FIVE_MINUTES_MILLIS),
}
