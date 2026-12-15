package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.vocabulary.Url

object ApenstaartInUrl : Detectiekenmerk {
    override val id = DetectiekenmerkId.C6_APENSTAART_IN_URL

    override fun evaluate(email: Email): ExtractieResult {
        if (email.urls.none { it.domeinnaam != null }) return ExtractieResult.NietBepaalbaar

        val apenstaart = email.urls.firstNotNullOfOrNull { it.apenstaartVoorDeHost() }?: return ExtractieResult.NietAfwijkend

        return ExtractieResult.Afwijkend(bewijsVoor(apenstaart))
    }

    private class ApenstaartVoorDeHost(val voorHetTeken: String, val bestemming: Url.Domeinnaam)

    private fun Url.apenstaartVoorDeHost(): ApenstaartVoorDeHost? {
        val voorHetTeken = gebruikersinfo ?: return null
        val bestemming = domeinnaam ?: return null

        return ApenstaartVoorDeHost(voorHetTeken, bestemming)
    }

    private fun bewijsVoor(apenstaart: ApenstaartVoorDeHost): String =
        "Een link in de email bevat een @-teken in de naam van de website (${apenstaart.voorHetTeken}@${apenstaart.bestemming.value}). Alles vóór het @-teken wordt genegeerd: de link gaat naar ${apenstaart.bestemming.value}."
}
