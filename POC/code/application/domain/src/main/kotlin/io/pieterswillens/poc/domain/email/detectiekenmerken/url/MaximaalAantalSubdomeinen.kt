package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.detectiekenmerken.metEenheid
import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.EmailAdres

class MaximaalAantalSubdomeinen(
    private val registreerbaarDomeinService: RegistreerbaarDomeinService
) : Detectiekenmerk {

    override val id = DetectiekenmerkId.C3_MAXIMAAL_AANTAL_SUBDOMEINEN

    override fun evaluate(email: Email): ExtractieResult {
        val maximaalAantal = email.urls
            .mapNotNull { it.domeinnaam }
            .mapNotNull { it.aantalSubdomeinen() }
            .maxOrNull()
            ?: return ExtractieResult.NietBepaalbaar

        return ExtractieResult.Gemeten(
            waarde = maximaalAantal,
            bewijs = bewijsVoor(maximaalAantal)
        )
    }

    private fun EmailAdres.Domeinnaam.aantalSubdomeinen(): Int? =
        when (val response = registreerbaarDomeinService.bepaalRegistreerbaarDomein(this)) {
            is BepaalRegistreerbaarDomeinResponse.Ok -> subdomeinenVoor(response.registreerbaarDomein).size
            BepaalRegistreerbaarDomeinResponse.Ongeldig -> null
        }

    private fun EmailAdres.Domeinnaam.subdomeinenVoor(registreerbaarDomein: String): List<String> {
        val aantalSubdomeinenInRegistreerbaarDomein = registreerbaarDomein.split('.').size
        val subdomeinen = value.split('.').dropLast(aantalSubdomeinenInRegistreerbaarDomein)

        return if (subdomeinen.firstOrNull().equals("www", ignoreCase = true)) {
            subdomeinen.drop(1)
        } else {
            subdomeinen
        }
    }

    private fun bewijsVoor(aantal: Int): String =
        if (aantal == 0) "Geen enkele link in de email heeft extra delen vóór de domeinnaam."
        else "Een link in de email heeft ${aantal.metEenheid("extra deel", "extra delen")} vóór de domeinnaam."
}
