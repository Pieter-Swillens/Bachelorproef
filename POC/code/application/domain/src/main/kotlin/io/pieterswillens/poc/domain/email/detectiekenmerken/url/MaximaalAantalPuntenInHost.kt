package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.detectiekenmerken.metEenheid

object MaximaalAantalPuntenInHost : Detectiekenmerk {
    override val id = DetectiekenmerkId.C4_MAXIMAAL_AANTAL_PUNTEN_IN_HOST

    override fun evaluate(email: Email): ExtractieResult {
        val maximaalAantal = email.urls
            .mapNotNull { it.domeinnaam }
            .maxOfOrNull { host -> host.value.count { it == '.' } }
            ?: return ExtractieResult.NietBepaalbaar

        return ExtractieResult.Gemeten(
            waarde = maximaalAantal,
            bewijs = bewijsVoor(maximaalAantal)
        )
    }

    private fun bewijsVoor(aantal: Int): String =
        if (aantal == 0) "Geen enkele link in de email heeft een punt in de naam van de website."
        else "Een link in de email heeft ${aantal.metEenheid("punt", "punten")} in de naam van de website."
}
