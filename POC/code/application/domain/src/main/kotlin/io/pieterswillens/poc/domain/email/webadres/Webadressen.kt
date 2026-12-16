package io.pieterswillens.poc.domain.email.webadres

import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.Url
import java.net.IDN

internal class WebadresHerkenner(private val registreerbaarDomeinService: RegistreerbaarDomeinService) {

    fun webadressenIn(tekst: String): List<Url.Domeinnaam> =
        tekst.split(SCHEIDING_TUSSEN_WOORDEN)
            .map { woord -> woord.trim { it in LEESTEKENS_RONDOM_WOORD } }
            .filter { it.isNotEmpty() }
            .mapNotNull { it.alsWebadres() }

    private fun String.alsWebadres(): Url.Domeinnaam? = when {
        beginMetHttpSchema() -> Url.from(this).domeinnaam
        bevatApenstaart() -> null
        else -> Url.from("http://$this").domeinnaam?.takeIf { beginMetWww() || it.isRegistreerbaarDomein() }
    }

    private fun String.beginMetHttpSchema() = HTTP_SCHEMA.containsMatchIn(this)

    private fun String.bevatApenstaart() = APENSTAART in this

    private fun String.beginMetWww() = startsWith(WWW_PREFIX, ignoreCase = true)

    private fun Url.Domeinnaam.isRegistreerbaarDomein() = registreerbaarDomeinService.registreerbaarDomeinVan(this) != null

    private companion object {
        private val SCHEIDING_TUSSEN_WOORDEN = Regex("""[\s\p{Z}()\[\]<>"'“”‘’,;|]+""")
        private val HTTP_SCHEMA = Regex("""^https?://""", RegexOption.IGNORE_CASE)
        private const val LEESTEKENS_RONDOM_WOORD = ".:!?"
        private const val WWW_PREFIX = "www."
        private const val APENSTAART = '@'
    }
}

internal class BestemmingsVergelijker(private val registreerbaarDomeinService: RegistreerbaarDomeinService) {

    fun wijzenNaarDezelfdeBestemming(domeinnaam: Url.Domeinnaam, andereDomeinnaam: Url.Domeinnaam): Boolean =
        bestemmingVan(domeinnaam) == bestemmingVan(andereDomeinnaam)

    private fun bestemmingVan(domeinnaam: Url.Domeinnaam): String {
        val asciiHost = domeinnaam.value.lowercase().alsAscii()
        val genormaliseerdeDomeinnaam = Url.from("http://$asciiHost").domeinnaam ?: domeinnaam

        return registreerbaarDomeinService.registreerbaarDomeinVan(genormaliseerdeDomeinnaam)?.lowercase() ?: asciiHost
    }

    private fun String.alsAscii(): String =
        try {
            IDN.toASCII(this)
        } catch (_: IllegalArgumentException) {
            this
        }
}

private fun RegistreerbaarDomeinService.registreerbaarDomeinVan(domeinnaam: Url.Domeinnaam): String? =
    when (val response = bepaalRegistreerbaarDomein(domeinnaam)) {
        is BepaalRegistreerbaarDomeinResponse.Ok -> response.registreerbaarDomein
        BepaalRegistreerbaarDomeinResponse.Ongeldig -> null
    }
