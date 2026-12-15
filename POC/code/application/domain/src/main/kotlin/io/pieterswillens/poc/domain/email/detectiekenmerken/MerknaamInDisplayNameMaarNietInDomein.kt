package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.MerknaamService
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService

class MerknaamInDisplayNameMaarNietInDomein(
    private val registreerbaarDomeinService: RegistreerbaarDomeinService,
    merknaamService: MerknaamService
) : Detectiekenmerk {
    override val id = DetectiekenmerkId.A6_MERKNAAM_IN_DISPLAYNAME_NIET_IN_DOMEIN

    private val merkherkenner = Merkherkenner(merknaamService)

    override fun evaluate(email: Email): ExtractieResult {
        val displayName = email.displayName ?: return ExtractieResult.NietBepaalbaar

        val genoemdeMerken = merkherkenner.genoemdeMerken(displayName.value)
        if (genoemdeMerken.isEmpty()) return ExtractieResult.NietAfwijkend

        val domeinMerk = email.domeinMerkVanAfzender() ?: return ExtractieResult.NietBepaalbaar

        return if (genoemdeMerken.keys.any { domeinMerk.contains(it) }) {
            ExtractieResult.NietAfwijkend
        } else {
            ExtractieResult.Afwijkend("De naam van de afzender (${displayName.value}) verwijst naar ${genoemdeMerken.values.joinToString(", ")}, maar dit merk komt niet voor in het domein van het gebruikte email adres: ${email.fromEmail.value}")
        }
    }

    private fun Email.domeinMerkVanAfzender(): String? =
        when (val response = registreerbaarDomeinService.bepaalRegistreerbaarDomein(fromEmail.domeinnaam)) {
            is BepaalRegistreerbaarDomeinResponse.Ok -> merkherkenner.zonderScheidingstekens(response.registreerbaarDomein.substringBefore('.'))
            BepaalRegistreerbaarDomeinResponse.Ongeldig -> null
        }
}
