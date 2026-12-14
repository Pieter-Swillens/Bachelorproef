package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.detectiekenmerken.metEenheid
import io.pieterswillens.poc.vocabulary.Url

object AantalUniekeUrls : Detectiekenmerk {
    private val SCHEMA_EN_HOST_REGEX = Regex("""^([a-z]+://)([^/?#]*@)?([^/?#]*)(.*)$""", RegexOption.IGNORE_CASE)

    override val id = DetectiekenmerkId.C1_AANTAL_UNIEKE_URLS

    override fun evaluate(email: Email): ExtractieResult {
        val aantal = email.urls
            .distinctBy { it.bestemming() }
            .size

        return ExtractieResult.Gemeten(
            waarde = aantal,
            bewijs = bewijsVoor(aantal)
        )
    }

    private fun Url.bestemming(): String {
        val url = value.substringBefore('#')
        val match = SCHEMA_EN_HOST_REGEX.matchEntire(url) ?: return url

        val (schema, gebruikersinfo, host, rest) = match.destructured

        return "${schema.lowercase()}$gebruikersinfo${host.lowercase()}$rest"
    }

    private fun bewijsVoor(aantal: Int): String =
        if (aantal == 0) "De email bevat geen links."
        else "De email bevat ${aantal.metEenheid("verschillende link", "verschillende links")}."
}
