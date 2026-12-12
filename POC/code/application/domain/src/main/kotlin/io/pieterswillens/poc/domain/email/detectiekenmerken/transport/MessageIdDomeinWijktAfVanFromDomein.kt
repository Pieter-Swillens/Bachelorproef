package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailMessageId

class MessageIdDomeinWijktAfVanFromDomein(
    private val registreerbaarDomeinService: RegistreerbaarDomeinService
) : Detectiekenmerk {
    override val id = DetectiekenmerkId.B1_MESSAGE_ID_DOMEIN_WIJKT_AF_VAN_FROM_DOMEIN

    override fun evaluate(email: Email): ExtractieResult {
        val fromDomein = email.fromEmail.toRegistreerbaarDomein() ?: return ExtractieResult.NietBepaalbaar
        val messageIdDomeinnaam = email.emailMessageId.toDomeinnaam() ?: return ExtractieResult.NietBepaalbaar

        val messageIdAdres = EmailAdres.from("test@$messageIdDomeinnaam")
        val messageIdDomein = messageIdAdres.toRegistreerbaarDomein() ?: return ExtractieResult.NietBepaalbaar

        return if (fromDomein == messageIdDomein) {
            ExtractieResult.NietAfwijkend
        } else {
            ExtractieResult.Afwijkend("Het domein van de Message-ID (${email.emailMessageId.value}) wijkt af van het From-domein (${email.fromEmail}).")
        }
    }

    private fun EmailMessageId.toDomeinnaam(): String? {
        val match = MESSAGE_ID_DOMAIN_REGEX.matchEntire(value) ?: return null
        return match.groupValues[1]
    }

    private fun EmailAdres.toRegistreerbaarDomein(): String? {
        val response = registreerbaarDomeinService.bepaalRegistreerbaarDomein(domeinnaam)
        return when (response) {
            is BepaalRegistreerbaarDomeinResponse.Ok -> response.registreerbaarDomein
            BepaalRegistreerbaarDomeinResponse.Ongeldig -> null
        }
    }

    companion object {
        private val MESSAGE_ID_DOMAIN_REGEX = Regex("""<[^<>@]+@([^<>@]+)>""")
    }
}
