package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.EmailAdres

class FromWijktAfVanReplyTo(private val registreerbaarDomeinService: RegistreerbaarDomeinService): Detectiekenmerk {
    override val id = DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO

    override fun evaluate(email: Email): ExtractieResult {
        val fromDomein = email.fromEmail.toRegistreerbaarDomein() ?: return ExtractieResult.NietBepaalbaar
        val replyToDomein = email.replyToEmail?.toRegistreerbaarDomein() ?: return ExtractieResult.NietBepaalbaar

        return if (fromDomein == replyToDomein) {
            ExtractieResult.NietAfwijkend
        } else {
            ExtractieResult.Afwijkend("De afzender van de email (${email.fromEmail}) is niet de ontvanger van je antwoord. Je antwoord wordt verstuurd naar: ${email.replyToEmail}")
        }
    }

    private fun EmailAdres.toRegistreerbaarDomein() = when (val response = registreerbaarDomeinService.bepaalRegistreerbaarDomein(this.domeinnaam)) {
        is BepaalRegistreerbaarDomeinResponse.Ok -> response.registreerbaarDomein
        BepaalRegistreerbaarDomeinResponse.Ongeldig -> null
    }

}