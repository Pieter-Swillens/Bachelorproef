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

class TitleVerwijstNaarAnderDomeinDanHref(registreerbaarDomeinService: RegistreerbaarDomeinService) : Detectiekenmerk {
    override val id = DetectiekenmerkId.D3_TITLE_VERWIJST_NAAR_ANDER_DOMEIN_DAN_HREF

    private val webadresHerkenner = WebadresHerkenner(registreerbaarDomeinService)
    private val bestemmingsVergelijker = BestemmingsVergelijker(registreerbaarDomeinService)

    override fun evaluate(email: Email): ExtractieResult {
        val linksMetBestemming = email.hyperlinks.mapNotNull { link -> link.bestemming.domeinnaam?.let { link to it } }
        if (linksMetBestemming.isEmpty()) return ExtractieResult.NietBepaalbaar

        val (valsWebadres, bestemming) = linksMetBestemming
            .firstNotNullOfOrNull { (link, bestemming) -> link.valsWebadresInTitel(bestemming)?.let { it to bestemming } }
            ?: return ExtractieResult.NietAfwijkend

        return ExtractieResult.Afwijkend(bewijsVoor(valsWebadres, bestemming))
    }

    private fun Hyperlink.valsWebadresInTitel(bestemming: Url.Domeinnaam): Url.Domeinnaam? =
        titel
            ?.let { webadresHerkenner.webadressenIn(it) }
            ?.firstOrNull { !bestemmingsVergelijker.wijzenNaarDezelfdeBestemming(it, bestemming) }

    private fun bewijsVoor(valsWebadres: Url.Domeinnaam, bestemming: Url.Domeinnaam): String =
        "Een link in de email toont bij het aanwijzen met de muis het webadres ${valsWebadres.value}, " +
            "maar gaat naar ${bestemming.value}."
}
