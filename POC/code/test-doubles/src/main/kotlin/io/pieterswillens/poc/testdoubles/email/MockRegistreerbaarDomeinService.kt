package io.pieterswillens.poc.testdoubles.email

import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.Url

class MockRegistreerbaarDomeinService(
    private val privateSuffixen: Set<String> = setOf("github.io", "blogspot.com", "herokuapp.com")
) : RegistreerbaarDomeinService {

    override fun bepaalRegistreerbaarDomein(domeinnaam: EmailAdres.Domeinnaam): BepaalRegistreerbaarDomeinResponse =
        bepaalVoor(domeinnaam.value)

    override fun bepaalRegistreerbaarDomein(domeinnaam: Url.Domeinnaam): BepaalRegistreerbaarDomeinResponse =
        bepaalVoor(domeinnaam.value)

    override fun valtOnderPrivateSectie(domeinnaam: Url.Domeinnaam): Boolean {
        val labels = domeinnaam.value.lowercase().split(".")

        return privateSuffixen.any { suffix ->
            val suffixLabels = suffix.split(".")
            labels.size > suffixLabels.size && labels.takeLast(suffixLabels.size) == suffixLabels
        }
    }

    private fun bepaalVoor(domeinnaam: String): BepaalRegistreerbaarDomeinResponse {
        val registreerbaarDomeinParts = domeinnaam
            .lowercase()
            .split(".")

        privateSuffixen.firstOrNull { registreerbaarDomeinParts.endsWithLabels(it) }?.let { suffix ->
            val aantalLabels = suffix.split(".").size
            return if (registreerbaarDomeinParts.size == aantalLabels) {
                BepaalRegistreerbaarDomeinResponse.Ongeldig
            } else {
                BepaalRegistreerbaarDomeinResponse.Ok(registreerbaarDomeinParts.takeLast(aantalLabels + 1).joinToString("."))
            }
        }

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

    private fun List<String>.endsWithLabels(suffix: String): Boolean {
        val suffixLabels = suffix.split(".")
        return size >= suffixLabels.size && takeLast(suffixLabels.size) == suffixLabels
    }
}
