
package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailMessageId

class MessageIdDomeinIsOngeldig(
    private val registreerbaarDomeinService: RegistreerbaarDomeinService
) : Detectiekenmerk {

    override val id = DetectiekenmerkId.B3_MESSAGE_ID_DOMEIN_IS_ONGELDIG

    override fun evaluate(email: Email): ExtractieResult {
        val messageIdDomeinnaam = email.emailMessageId.toDomeinnaam() ?: return ExtractieResult.NietBepaalbaar
        val messageIdAdres = EmailAdres.from("test@$messageIdDomeinnaam")

        val response = registreerbaarDomeinService.bepaalRegistreerbaarDomein(messageIdAdres.domeinnaam)
        return when (response) {
            is BepaalRegistreerbaarDomeinResponse.Ok -> ExtractieResult.NietAfwijkend
            BepaalRegistreerbaarDomeinResponse.Ongeldig -> ExtractieResult.Afwijkend("Het domein van de Message-ID (${email.emailMessageId.value}) is geen geldig registreerbaar domein.")
        }
    }

    private fun EmailMessageId.toDomeinnaam(): EmailAdres.Domeinnaam? {
        val match = MESSAGE_ID_DOMAIN_REGEX.matchEntire(value) ?: return null

        return try {
            EmailAdres.from("test@${match.groupValues[1]}").domeinnaam
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    companion object {
        private val MESSAGE_ID_DOMAIN_REGEX = Regex("""<[^<>@]+@([^<>@]+)>""")
    }
}
