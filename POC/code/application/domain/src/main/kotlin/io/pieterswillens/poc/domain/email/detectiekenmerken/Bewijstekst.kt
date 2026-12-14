package io.pieterswillens.poc.domain.email.detectiekenmerken

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

internal fun Int.metEenheid(enkelvoud: String, meervoud: String) = "$this ${if (this == 1) enkelvoud else meervoud}"

internal fun Duration.alsLeesbareDuur(): String = when {
    this < 1.hours -> inWholeMinutes.toInt().metEenheid("minuut", "minuten")
    this < 2.days -> "$inWholeHours uur"
    else -> "$inWholeDays dagen"
}
