package io.pieterswillens.poc.domain.email.detectiekenmerken.html

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.webadres.GeencodeerdeHostHerkenner
import io.pieterswillens.poc.vocabulary.Url

object GeencodeerdeHostInHref : Detectiekenmerk {
    override val id = DetectiekenmerkId.D2_GEENCODEERDE_HOST_IN_HREF

    override fun evaluate(email: Email): ExtractieResult {
        val hosts = (email.hyperlinks.map { it.bestemming } + email.afbeeldingskaartLinks).mapNotNull { it.domeinnaam }
        if (hosts.isEmpty()) return ExtractieResult.NietBepaalbaar

        val (geencodeerdeHost, leesbareVorm) = hosts
            .firstNotNullOfOrNull { host -> GeencodeerdeHostHerkenner.leesbareVormVan(host)?.let { host to it } }
            ?: return ExtractieResult.NietAfwijkend

        return ExtractieResult.Afwijkend(bewijsVoor(geencodeerdeHost, leesbareVorm))
    }

    private fun bewijsVoor(host: Url.Domeinnaam, leesbareVorm: String): String =
        "Een link in de email verbergt tekens in de naam van de website achter codes: ${host.value} staat voor $leesbareVorm."
}
