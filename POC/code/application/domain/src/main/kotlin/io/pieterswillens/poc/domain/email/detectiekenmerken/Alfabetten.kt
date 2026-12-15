package io.pieterswillens.poc.domain.email.detectiekenmerken

import java.lang.Character.UnicodeScript
import java.net.IDN

private val NIET_ALFABETGEBONDEN_SCHRIFT_TEKENS = setOf(
    UnicodeScript.COMMON,
    UnicodeScript.INHERITED,
    UnicodeScript.UNKNOWN
)

internal fun String.alfabetten(): Set<UnicodeScript> =
    IDN.toUnicode(this)
        .codePoints()
        .toArray()
        .map { UnicodeScript.of(it) }
        .filterNot { it in NIET_ALFABETGEBONDEN_SCHRIFT_TEKENS }
        .toSet()

internal fun UnicodeScript.leesbareNaam() = name.lowercase().replaceFirstChar { it.uppercase() }
