package io.pieterswillens.poc.domain.email.detectiekenmerken.html

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.vocabulary.Url

object GeencodeerdeHostInHref : Detectiekenmerk {
    override val id = DetectiekenmerkId.D2_GEENCODEERDE_HOST_IN_HREF

    private val GEENCODEERDE_TEKENS_REGEX = Regex("""(%[0-9a-f]{2})+""", RegexOption.IGNORE_CASE)

    override fun evaluate(email: Email): ExtractieResult {
        val hosts = email.hyperlinks.mapNotNull { it.bestemming.domeinnaam }
        if (hosts.isEmpty()) return ExtractieResult.NietBepaalbaar

        val geencodeerdeHost = hosts.firstOrNull { GEENCODEERDE_TEKENS_REGEX.containsMatchIn(it.value) }
            ?: return ExtractieResult.NietAfwijkend

        return ExtractieResult.Afwijkend(bewijsVoor(geencodeerdeHost))
    }

    private fun bewijsVoor(host: Url.Domeinnaam): String =
        "Een link in de email verbergt tekens in de naam van de website achter codes: ${host.value} staat voor ${host.value.gedecodeerd()}."

    private fun String.gedecodeerd(): String =
        GEENCODEERDE_TEKENS_REGEX.replace(this) { reeks ->
            reeks.value.split('%')
                .drop(1)
                .map { it.toInt(16).toByte() }
                .toByteArray()
                .decodeToString()
        }
}
