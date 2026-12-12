package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService

class FromDomeinGeenGeldigRegistreerbaarDomein(private val registreerbaarDomeinService: RegistreerbaarDomeinService) : Detectiekenmerk {
    override val id = DetectiekenmerkId.A8_FROM_DOMEIN_GEEN_GELDIG_REGISTREERBAAR_DOMEIN

    override fun evaluate(email: Email): ExtractieResult =
        when (registreerbaarDomeinService.bepaalRegistreerbaarDomein(email.fromEmail.domeinnaam)) {
            is BepaalRegistreerbaarDomeinResponse.Ok -> ExtractieResult.NietAfwijkend
            BepaalRegistreerbaarDomeinResponse.Ongeldig -> ExtractieResult.Afwijkend("De afzender van de email (${email.fromEmail}) gebruikt geen geldig registreerbaar domein: ${email.fromEmail.domeinnaam.value}")
        }
}
