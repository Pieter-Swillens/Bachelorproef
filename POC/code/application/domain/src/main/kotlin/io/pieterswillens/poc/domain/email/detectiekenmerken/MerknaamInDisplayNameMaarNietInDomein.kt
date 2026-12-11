package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.MerknaamService
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import java.text.Normalizer

class MerknaamInDisplayNameMaarNietInDomein(
    private val registreerbaarDomeinService: RegistreerbaarDomeinService,
    merknaamService: MerknaamService
) : Detectiekenmerk {
    override val id = DetectiekenmerkId.A6_MERKNAAM_IN_DISPLAYNAME_NIET_IN_DOMEIN

    private val bekendeMerken: Map<String, String> = merknaamService.bekendeMerken()
        .associateBy { it.zonderScheidingstekens() }
        .filterKeys { it.isNotEmpty() }

    override fun evaluate(email: Email): ExtractieResult {
        val displayName = email.displayName ?: return ExtractieResult.NietBepaalbaar

        val genoemdeMerken = displayName.value.genoemdeMerken()
        if (genoemdeMerken.isEmpty()) return ExtractieResult.NietAfwijkend

        val domeinMerk = email.domeinMerkVanAfzender() ?: return ExtractieResult.NietBepaalbaar

        return if (genoemdeMerken.keys.any { domeinMerk.contains(it) }) {
            ExtractieResult.NietAfwijkend
        } else {
            ExtractieResult.Afwijkend("De naam van de afzender (${displayName.value}) verwijst naar ${genoemdeMerken.values.joinToString(", ")}, maar dit merk komt niet voor in het domein van het gebruikte email adres: ${email.fromEmail.value}")
        }
    }

    private fun String.genoemdeMerken(): Map<String, String> {
        val woorden = normalize().split(NIET_ALFANUMERIEK_REGEX).filter { it.isNotEmpty() }
        val kandidaten = (1..MAX_WOORDEN_PER_MERK)
            .flatMap { aantal -> woorden.windowed(aantal).map { it.joinToString("") } }
            .toSet()

        return kandidaten
            .mapNotNull { kandidaat -> bekendeMerken[kandidaat]?.let { kandidaat to it } }
            .toMap()
    }

    private fun Email.domeinMerkVanAfzender(): String? =
        when (val response = registreerbaarDomeinService.bepaalRegistreerbaarDomein(fromEmail.domeinnaam)) {
            is BepaalRegistreerbaarDomeinResponse.Ok -> response.registreerbaarDomein.substringBefore('.').zonderScheidingstekens()
            BepaalRegistreerbaarDomeinResponse.Ongeldig -> null
        }

    private fun String.zonderScheidingstekens(): String = normalize().replace(NIET_ALFANUMERIEK_REGEX, "")

    private fun String.normalize(): String =
        Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(DIACRITISCHE_TEKENS_REGEX, "")
            .lowercase()

    private companion object {
        const val MAX_WOORDEN_PER_MERK = 3
        val NIET_ALFANUMERIEK_REGEX = Regex("[^a-z0-9]+")
        val DIACRITISCHE_TEKENS_REGEX = Regex("\\p{M}+")
    }
}
