package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult

object AantalReceivedHeadersNaOpschoning : Detectiekenmerk {
    override val id = DetectiekenmerkId.B4_AANTAL_RECEIVED_HEADERS_NA_OPSCHONING

    override fun evaluate(email: Email): ExtractieResult {
        val aantalHops = email.receivedHeaders.hops().size

        return ExtractieResult.Gemeten(
            waarde = aantalHops,
            bewijs = "Onderweg naar de ontvanger is de email $aantalHops keer doorgegeven."
        )
    }
}
