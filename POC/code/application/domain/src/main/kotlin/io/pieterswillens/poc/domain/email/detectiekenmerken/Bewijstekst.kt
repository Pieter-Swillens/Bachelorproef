package io.pieterswillens.poc.domain.email.detectiekenmerken

internal fun Int.metEenheid(enkelvoud: String, meervoud: String) = "$this ${if (this == 1) enkelvoud else meervoud}"
