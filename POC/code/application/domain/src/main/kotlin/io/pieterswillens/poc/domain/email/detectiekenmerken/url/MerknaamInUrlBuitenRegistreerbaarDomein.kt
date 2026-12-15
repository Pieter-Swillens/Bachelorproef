package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.detectiekenmerken.Merkherkenner
import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.MerknaamService
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.Url
import java.net.IDN

class MerknaamInUrlBuitenRegistreerbaarDomein(
    private val registreerbaarDomeinService: RegistreerbaarDomeinService,
    merknaamService: MerknaamService
) : Detectiekenmerk {
    override val id = DetectiekenmerkId.C8_MERKNAAM_IN_URL_BUITEN_REGISTREERBAAR_DOMEIN

    private val merkherkenner = Merkherkenner(merknaamService)

    override fun evaluate(email: Email): ExtractieResult {
        val urlsMetDomeinnaam = email.urls.filter { it.domeinnaam != null }
        if (urlsMetDomeinnaam.isEmpty()) return ExtractieResult.NietBepaalbaar

        val verdachteLink = urlsMetDomeinnaam.firstNotNullOfOrNull { it.verdachteLink() }
            ?: return ExtractieResult.NietAfwijkend

        return ExtractieResult.Afwijkend(bewijsVoor(verdachteLink))
    }

    private class VerdachteLink(val merknamen: Collection<String>, val bestemming: Url.Domeinnaam)

    private fun Url.verdachteLink(): VerdachteLink? {
        val bestemming = domeinnaam ?: return null
        val registreerbaarDomein = bestemming.registreerbaarDomein()
        val merkVanRegistreerbaarDomein = registreerbaarDomein?.let {
            merkherkenner.zonderScheidingstekens(it.substringBefore('.'))
        }

        val merknamen = tekstenBuitenRegistreerbaarDomein(bestemming, registreerbaarDomein)
            .flatMap { merkherkenner.genoemdeMerken(it).entries }
            .filterNot { (merk, _) -> merkVanRegistreerbaarDomein?.contains(merk) == true }
            .associate { it.key to it.value }
            .values

        return merknamen.takeIf { it.isNotEmpty() }?.let { VerdachteLink(it, bestemming) }
    }

    private fun Url.tekstenBuitenRegistreerbaarDomein(
        bestemming: Url.Domeinnaam,
        registreerbaarDomein: String?
    ): List<String> = listOfNotNull(
        gebruikersinfo,
        registreerbaarDomein?.let { subdomeinen(bestemming, it) },
        pad
    )

    private fun subdomeinen(bestemming: Url.Domeinnaam, registreerbaarDomein: String): String =
        IDN.toUnicode(bestemming.value)
            .split('.')
            .dropLast(registreerbaarDomein.split('.').size)
            .joinToString(".")

    private fun Url.Domeinnaam.registreerbaarDomein(): String? =
        when (val response = registreerbaarDomeinService.bepaalRegistreerbaarDomein(this)) {
            is BepaalRegistreerbaarDomeinResponse.Ok -> response.registreerbaarDomein
            BepaalRegistreerbaarDomeinResponse.Ongeldig -> null
        }

    private fun bewijsVoor(link: VerdachteLink): String {
        val merken = if (link.merknamen.size == 1) "het merk" else "de merken"

        return "Een link in de email noemt $merken ${link.merknamen.joinToString(", ")} in de naam van de website, het pad of de gebruikersgegevens, maar gaat naar ${link.bestemming.value}."
    }
}
