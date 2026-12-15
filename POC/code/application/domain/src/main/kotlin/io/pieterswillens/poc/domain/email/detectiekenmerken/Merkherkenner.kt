package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.ports.MerknaamService
import java.text.Normalizer

internal class Merkherkenner(merknaamService: MerknaamService) {
    private val bekendeMerken: Map<String, String> = merknaamService.bekendeMerken()
        .associateBy { zonderScheidingstekens(it) }
        .filterKeys { it.isNotEmpty() }

    fun genoemdeMerken(tekst: String): Map<String, String> {
        val woorden = normalize(tekst).split(NIET_ALFANUMERIEK_REGEX).filter { it.isNotEmpty() }
        val kandidaten = (1..MAX_WOORDEN_PER_MERK)
            .flatMap { aantal -> woorden.windowed(aantal).map { it.joinToString("") } }
            .toSet()

        return kandidaten
            .mapNotNull { kandidaat -> bekendeMerken[kandidaat]?.let { kandidaat to it } }
            .toMap()
    }

    fun zonderScheidingstekens(tekst: String): String = normalize(tekst).replace(NIET_ALFANUMERIEK_REGEX, "")

    private fun normalize(tekst: String): String =
        Normalizer.normalize(tekst, Normalizer.Form.NFD)
            .replace(DIACRITISCHE_TEKENS_REGEX, "")
            .lowercase()

    private companion object {
        const val MAX_WOORDEN_PER_MERK = 3
        val NIET_ALFANUMERIEK_REGEX = Regex("[^a-z0-9]+")
        val DIACRITISCHE_TEKENS_REGEX = Regex("\\p{M}+")
    }
}
