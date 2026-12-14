package io.pieterswillens.poc.testdoubles.email

import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.Url

class MockRegistreerbaarDomeinService : RegistreerbaarDomeinService {

    override fun bepaalRegistreerbaarDomein(domeinnaam: EmailAdres.Domeinnaam): BepaalRegistreerbaarDomeinResponse =
        bepaalVoor(domeinnaam.value)

    override fun bepaalRegistreerbaarDomein(domeinnaam: Url.Domeinnaam): BepaalRegistreerbaarDomeinResponse =
        bepaalVoor(domeinnaam.value)

    private fun bepaalVoor(domeinnaam: String): BepaalRegistreerbaarDomeinResponse {
        val registreerbaarDomeinParts = domeinnaam
            .lowercase()
            .split(".")

        return if (registreerbaarDomeinParts.size < 2 || registreerbaarDomeinParts.last().all { it.isDigit() }) {
            BepaalRegistreerbaarDomeinResponse.Ongeldig
        } else {
            BepaalRegistreerbaarDomeinResponse.Ok(
                registreerbaarDomeinParts
                    .takeLast(2)
                    .joinToString(".")
            )
        }
    }

}