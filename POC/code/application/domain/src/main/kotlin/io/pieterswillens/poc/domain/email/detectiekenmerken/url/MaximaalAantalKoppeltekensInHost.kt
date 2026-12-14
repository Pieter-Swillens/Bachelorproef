package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.detectiekenmerken.metEenheid
import java.net.IDN

object MaximaalAantalKoppeltekensInHost : Detectiekenmerk {
    override val id = DetectiekenmerkId.C5_MAXIMAAL_AANTAL_KOPPELTEKENS_IN_HOST

    override fun evaluate(email: Email): ExtractieResult {
        val maximaalAantal = email.urls
            .mapNotNull { it.domeinnaam }
            .maxOfOrNull { host -> IDN.toUnicode(host.value).count { it == '-' } }
            ?: return ExtractieResult.NietBepaalbaar

        return ExtractieResult.Gemeten(
            waarde = maximaalAantal,
            bewijs = bewijsVoor(maximaalAantal)
        )
    }

    private fun bewijsVoor(aantal: Int): String =
        if (aantal == 0) "Geen enkele link in de email heeft een koppelteken in de naam van de website."
        else "Een link in de email heeft ${aantal.metEenheid("koppelteken", "koppeltekens")} in de naam van de website."
}
