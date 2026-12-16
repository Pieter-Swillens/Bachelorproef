package io.pieterswillens.poc.domain.email.detectiekenmerken.html

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.domain.email.webadres.BestemmingsVergelijker
import io.pieterswillens.poc.domain.email.webadres.WebadresHerkenner
import io.pieterswillens.poc.vocabulary.Hyperlink
import io.pieterswillens.poc.vocabulary.Url

class LinkTekstWijktAfVanBestemming(registreerbaarDomeinService: RegistreerbaarDomeinService) : Detectiekenmerk {
    override val id = DetectiekenmerkId.D1_LINKTEKST_WIJKT_AF_VAN_BESTEMMING

    private val webadresHerkenner = WebadresHerkenner(registreerbaarDomeinService)
    private val bestemmingsVergelijker = BestemmingsVergelijker(registreerbaarDomeinService)

    override fun evaluate(email: Email): ExtractieResult {
        val linksMetBestemming = email.hyperlinks.mapNotNull { link -> link.bestemming.domeinnaam?.let { link to it } }
        if (linksMetBestemming.isEmpty()) return ExtractieResult.NietBepaalbaar

        val afwijking = linksMetBestemming.firstNotNullOfOrNull { (link, bestemming) -> link.afwijkingVan(bestemming) }
            ?: return ExtractieResult.NietAfwijkend

        return ExtractieResult.Afwijkend(afwijking.bewijs)
    }

    private fun Hyperlink.afwijkingVan(bestemming: Url.Domeinnaam): LinkAfwijking? {
        if (!heeftZichtbareTekst) return null

        val getoondeWebadressen = webadresHerkenner.webadressenIn(zichtbareTekst)
        if (getoondeWebadressen.isEmpty()) return LinkAfwijking.ToontGeenWebadres(zichtbareTekst, bestemming)

        return getoondeWebadressen
            .firstOrNull { !bestemmingsVergelijker.wijzenNaarDezelfdeBestemming(it, bestemming) }
            ?.let { LinkAfwijking.ToontAnderWebadres(it, bestemming) }
    }
}

private sealed interface LinkAfwijking {
    val bewijs: String

    class ToontGeenWebadres(
        private val zichtbareTekst: String,
        private val bestemming: Url.Domeinnaam
    ) : LinkAfwijking {
        override val bewijs: String
            get() = "Een link in de email met de tekst \"${zichtbareTekst.ingekort()}\" laat niet zien waar de link naartoe gaat. " +
                "De link gaat naar ${bestemming.value}."
    }

    class ToontAnderWebadres(
        private val getoondWebadres: Url.Domeinnaam,
        private val bestemming: Url.Domeinnaam
    ) : LinkAfwijking {
        override val bewijs: String
            get() = "Een link in de email toont het webadres ${getoondWebadres.value}, maar gaat naar ${bestemming.value}."
    }
}

private const val MAX_TEKSTLENGTE_IN_BEWIJS = 60

private fun String.ingekort(): String {
    if (length <= MAX_TEKSTLENGTE_IN_BEWIJS) return this

    val afgekapt = take(MAX_TEKSTLENGTE_IN_BEWIJS - 1)

    return afgekapt.substringBeforeLast(' ', missingDelimiterValue = afgekapt).trimEnd() + "…"
}
