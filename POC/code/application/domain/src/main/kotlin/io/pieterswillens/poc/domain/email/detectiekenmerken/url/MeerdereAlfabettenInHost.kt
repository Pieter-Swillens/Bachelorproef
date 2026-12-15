package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.detectiekenmerken.alfabetten
import io.pieterswillens.poc.domain.email.detectiekenmerken.leesbareNaam
import io.pieterswillens.poc.domain.email.detectiekenmerken.metEenheid
import io.pieterswillens.poc.vocabulary.Url
import java.lang.Character.UnicodeScript
import java.net.IDN

object MeerdereAlfabettenInHost : Detectiekenmerk {
    override val id = DetectiekenmerkId.C11_MEERDERE_ALFABETTEN_IN_HOST

    private class HostMetAlfabetten(val host: Url.Domeinnaam, val alfabetten: Set<UnicodeScript>)

    override fun evaluate(email: Email): ExtractieResult {
        val hostsMetLetters = email.urls
            .mapNotNull { it.domeinnaam }
            .map { HostMetAlfabetten(it, it.value.alfabetten()) }
            .filter { it.alfabetten.isNotEmpty() }
        if (hostsMetLetters.isEmpty()) return ExtractieResult.NietBepaalbaar

        val gemengdeHost = hostsMetLetters.firstOrNull { it.alfabetten.size > 1 }
            ?: return ExtractieResult.NietAfwijkend

        return ExtractieResult.Afwijkend(bewijsVoor(gemengdeHost))
    }

    private fun bewijsVoor(gemengdeHost: HostMetAlfabetten): String =
        "De naam van de website in een link (${IDN.toUnicode(gemengdeHost.host.value)}) gebruikt tekens uit " +
            "${gemengdeHost.alfabetten.size.metEenheid("alfabet", "verschillende alfabetten")}: " +
            "${gemengdeHost.alfabetten.joinToString { it.leesbareNaam() }}."
}
