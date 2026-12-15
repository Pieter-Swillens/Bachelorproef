package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.detectiekenmerken.metEenheid
import io.pieterswillens.poc.domain.email.ports.VerdachteWoordenService
import io.pieterswillens.poc.vocabulary.Url
import java.net.IDN

class MaximaalAantalVerdachteWoordenInUrl(
    verdachteWoordenService: VerdachteWoordenService
) : Detectiekenmerk {
    override val id = DetectiekenmerkId.C7_MAXIMAAL_AANTAL_VERDACHTE_WOORDEN_IN_URL

    private val verdachteWoorden: Set<String> = verdachteWoordenService.verdachteWoorden()
        .map { it.lowercase() }
        .toSet()

    override fun evaluate(email: Email): ExtractieResult {
        val urlsMetHost = email.urls.filter { it.domeinnaam != null }
        if (urlsMetHost.isEmpty()) return ExtractieResult.NietBepaalbaar

        val gevondenWoorden = urlsMetHost
            .map { it.gevondenVerdachteWoorden() }
            .maxBy { it.size }

        return ExtractieResult.Gemeten(
            waarde = gevondenWoorden.size,
            bewijs = bewijsVoor(gevondenWoorden)
        )
    }

    private fun Url.gevondenVerdachteWoorden(): Set<String> =
        sequenceOf(gebruikersinfo, domeinnaam?.let { IDN.toUnicode(it.value) }, pad)
            .filterNotNull()
            .flatMap { it.lowercase().split(NIET_LETTERS_REGEX).asSequence() }
            .filter { it in verdachteWoorden }
            .toCollection(LinkedHashSet())

    private fun bewijsVoor(woorden: Set<String>): String =
        if (woorden.isEmpty()) {
            "Geen enkele link in de email bevat een verdacht woord in $PLAATS_VAN_DE_WOORDEN."
        } else {
            "Een link in de email bevat ${woorden.size.metEenheid("verdacht woord", "verdachte woorden")} (${woorden.joinToString(", ")}) in $PLAATS_VAN_DE_WOORDEN."
        }

    private companion object {
        val NIET_LETTERS_REGEX = Regex("[^\\p{L}]+")
        const val PLAATS_VAN_DE_WOORDEN = "de naam van de website, het pad of de gebruikersgegevens"
    }
}
