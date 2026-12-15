package io.pieterswillens.poc.guava.adapter

import com.google.common.net.InternetDomainName
import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.Url
import org.slf4j.LoggerFactory

class GuavaRegistreerbaarDomeinService: RegistreerbaarDomeinService {
    override fun bepaalRegistreerbaarDomein(domeinnaam: EmailAdres.Domeinnaam): BepaalRegistreerbaarDomeinResponse =
        bepaalVoor(domeinnaam.value)

    override fun bepaalRegistreerbaarDomein(domeinnaam: Url.Domeinnaam): BepaalRegistreerbaarDomeinResponse =
        bepaalVoor(domeinnaam.value)

    override fun valtOnderPrivateSectie(domeinnaam: Url.Domeinnaam): Boolean {
        if (!InternetDomainName.isValid(domeinnaam.value)) return false

        val internetDomainName = InternetDomainName.from(domeinnaam.value)

        return internetDomainName.isUnderPublicSuffix &&
            internetDomainName.publicSuffix() != internetDomainName.registrySuffix()
    }

    private fun bepaalVoor(domeinnaam: String): BepaalRegistreerbaarDomeinResponse {
        if (!InternetDomainName.isValid(domeinnaam)) {
            LOGGER.warn("$domeinnaam is not a valid Domeinnaam")
            return BepaalRegistreerbaarDomeinResponse.Ongeldig
        }

        val registererbaarDomein = InternetDomainName.from(domeinnaam)
        if (!registererbaarDomein.isUnderPublicSuffix) {
            LOGGER.warn("$registererbaarDomein does not end in a public suffix")
            return BepaalRegistreerbaarDomeinResponse.Ongeldig
        }

        return BepaalRegistreerbaarDomeinResponse.Ok(registererbaarDomein.topPrivateDomain().toString())
    }

    companion object {
        private val LOGGER = LoggerFactory.getLogger(GuavaRegistreerbaarDomeinService::class.java)
    }
}