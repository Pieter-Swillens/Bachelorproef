package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.Detectiekenmerk
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.detectiekenmerken.alsLeesbareDuur
import kotlin.time.Duration.Companion.minutes

object ReceivedTijdstempelsZijnNietMonotoon : Detectiekenmerk {
    private val TOEGELATEN_KLOKVERSCHIL = 5.minutes

    override val id = DetectiekenmerkId.B6_RECEIVED_TIJDSTEMPELS_ZIJN_NIET_MONOTOON

    override fun evaluate(email: Email): ExtractieResult {
        val tijdstippenVanOudNaarNieuw = email.receivedHeaders.asReversed().mapNotNull { it.tijdstip }

        val grootsteTerugval = tijdstippenVanOudNaarNieuw
            .zipWithNext { vorige, volgende -> vorige - volgende }
            .maxOrNull()
            ?: return ExtractieResult.NietBepaalbaar

        if (grootsteTerugval <= TOEGELATEN_KLOKVERSCHIL) return ExtractieResult.NietAfwijkend

        return ExtractieResult.Afwijkend(
            bewijs = "De tijdstippen die onderweg werden geregistreerd, kloppen niet: een latere stap is ${grootsteTerugval.alsLeesbareDuur()} vroeger gedateerd dan de stap ervoor."
        )
    }
}
