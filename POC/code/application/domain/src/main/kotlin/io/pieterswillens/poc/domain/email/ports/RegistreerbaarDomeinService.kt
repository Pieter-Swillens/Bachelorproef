package io.pieterswillens.poc.domain.email.ports

import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.Url

interface RegistreerbaarDomeinService {
    fun bepaalRegistreerbaarDomein(domeinnaam: EmailAdres.Domeinnaam): BepaalRegistreerbaarDomeinResponse
    fun bepaalRegistreerbaarDomein(domeinnaam: Url.Domeinnaam): BepaalRegistreerbaarDomeinResponse
    fun valtOnderPrivateSectie(domeinnaam: Url.Domeinnaam): Boolean
}

sealed interface BepaalRegistreerbaarDomeinResponse {
    data class Ok(val registreerbaarDomein: String): BepaalRegistreerbaarDomeinResponse
    data object Ongeldig: BepaalRegistreerbaarDomeinResponse
}
