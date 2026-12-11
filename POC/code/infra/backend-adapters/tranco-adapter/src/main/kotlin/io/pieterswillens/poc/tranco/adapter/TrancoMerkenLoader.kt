package io.pieterswillens.poc.tranco.adapter

import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.EmailAdres
import java.io.InputStream

internal class TrancoMerkenLoader(
    private val registreerbaarDomeinService: RegistreerbaarDomeinService,
    private val minimumLengte: Int = 4,
    uitgeslotenMerken: Set<String> = emptySet()
) {
    private val uitgeslotenMerken: Set<String> = uitgeslotenMerken.map { it.lowercase() }.toSet()

    fun load(csv: InputStream): Set<String> =
        csv.bufferedReader().useLines { lijnen ->
            lijnen
                .mapNotNull { it.toDomein() }
                .mapNotNull { it.toMerknaam() }
                .toCollection(LinkedHashSet())
        }

    private fun String.toDomein(): String? =
        substringAfterLast(',')
            .trim()
            .trim('"')
            .lowercase()
            .takeIf { it.contains('.') && !it.contains('@') && !it.contains(' ') }

    private fun String.toMerknaam(): String? =
        when (val response = registreerbaarDomeinService.bepaalRegistreerbaarDomein(EmailAdres.from("x@$this").domeinnaam)) {
            is BepaalRegistreerbaarDomeinResponse.Ok -> response.registreerbaarDomein.substringBefore('.').takeIf { it.isBruikbaarMerk() }
            BepaalRegistreerbaarDomeinResponse.Ongeldig -> null
        }

    private fun String.isBruikbaarMerk(): Boolean {
        val letters = replace("-", "")
        return letters.length >= minimumLengte && letters.all { it in 'a'..'z' } && letters !in uitgeslotenMerken
    }
}
