package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.vocabulary.EmailAdres
import java.lang.Character.UnicodeScript
import java.net.IDN

object TekensUitMeerdereAlfabettenInFromDomein : Detectiekenmerk {
    override val id = DetectiekenmerkId.A7_TEKENS_UIT_MEERDERE_ALFABETTEN_IN_FROM_DOMEIN

    override fun evaluate(email: Email): ExtractieResult {
        val alfabetten = email.fromEmail.domeinnaam.alfabetten()

        return if (alfabetten.isEmpty()) {
            ExtractieResult.NietBepaalbaar
        } else {
            ExtractieResult.Gemeten(
                waarde = alfabetten.size,
                bewijs = bewijsVoor(email.fromEmail.domeinnaam, alfabetten)
            )
        }
    }

    private fun bewijsVoor(domeinnaam: EmailAdres.Domeinnaam, alfabetten: Set<UnicodeScript>) =
        "Het domein van de afzender (${IDN.toUnicode(domeinnaam.value)}) gebruikt tekens uit ${alfabetten.size.metEenheid("alfabet", "alfabetten")}: ${alfabetten.joinToString { it.leesbareNaam() }}."

    private fun UnicodeScript.leesbareNaam() = name.lowercase().replaceFirstChar { it.uppercase() }

    private fun EmailAdres.Domeinnaam.alfabetten(): Set<UnicodeScript> =
        IDN.toUnicode(value)
            .codePoints()
            .toArray()
            .map { UnicodeScript.of(it) }
            .filterNot { it in NIET_ALFABETGEBONDEN_SCHRIFT_TEKENS }
            .toSet()

    private val NIET_ALFABETGEBONDEN_SCHRIFT_TEKENS = setOf(
        UnicodeScript.COMMON,
        UnicodeScript.INHERITED,
        UnicodeScript.UNKNOWN
    )
}
