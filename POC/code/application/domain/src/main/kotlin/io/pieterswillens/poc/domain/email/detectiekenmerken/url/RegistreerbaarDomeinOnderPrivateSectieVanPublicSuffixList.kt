package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.Url

class RegistreerbaarDomeinOnderPrivateSectieVanPublicSuffixList(
    private val registreerbaarDomeinService: RegistreerbaarDomeinService
) : Detectiekenmerk {
    override val id = DetectiekenmerkId.C9_REGISTREERBAAR_DOMEIN_ONDER_PRIVATE_SECTIE_VAN_PUBLIC_SUFFIX_LIST

    override fun evaluate(email: Email): ExtractieResult {
        val registreerbareDomeinen = email.urls
            .mapNotNull { it.domeinnaam }
            .mapNotNull { it.metRegistreerbaarDomein() }
        if (registreerbareDomeinen.isEmpty()) return ExtractieResult.NietBepaalbaar

        val platform = registreerbareDomeinen
            .firstOrNull { (domeinnaam, _) -> registreerbaarDomeinService.valtOnderPrivateSectie(domeinnaam) }
            ?: return ExtractieResult.NietAfwijkend

        return ExtractieResult.Afwijkend(bewijsVoor(platform.second))
    }

    private fun Url.Domeinnaam.metRegistreerbaarDomein(): Pair<Url.Domeinnaam, String>? =
        when (val response = registreerbaarDomeinService.bepaalRegistreerbaarDomein(this)) {
            is BepaalRegistreerbaarDomeinResponse.Ok -> this to response.registreerbaarDomein
            BepaalRegistreerbaarDomeinResponse.Ongeldig -> null
        }

    private fun bewijsVoor(registreerbaarDomein: String): String =
        "Een link in de email gaat naar een website op een platform waar iedereen een eigen website of subdomein kan aanmaken ($registreerbaarDomein)."
}
