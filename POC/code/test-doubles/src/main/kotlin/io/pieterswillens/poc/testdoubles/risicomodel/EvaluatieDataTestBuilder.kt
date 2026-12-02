package io.pieterswillens.poc.testdoubles.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.risicomodel.EvaluatieData
import io.pieterswillens.poc.testdoubles.email.KenmerkenprofielTestBuilder
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.EmailId

class EvaluatieDataTestBuilder {

    private var bestandsnaam = "email.eml"
    private var emailAard = EmailAard.LEGITIEM
    private var kenmerkenprofiel: Map<DetectiekenmerkId, ExtractieResult> = KenmerkenprofielTestBuilder.build()

    fun with(
        bestandsnaam: String? = null,
        emailAard: EmailAard? = null,
        kenmerkenprofiel: Map<DetectiekenmerkId, ExtractieResult>? = null,
    ): EvaluatieDataTestBuilder {
        bestandsnaam?.let { this.bestandsnaam = it }
        emailAard?.let { this.emailAard = it }
        kenmerkenprofiel?.let { this.kenmerkenprofiel = it }

        return this
    }

    fun build() = EvaluatieData(
        emailId = EmailId.createNew(),
        bestandsnaam = bestandsnaam,
        emailAard = emailAard,
        kenmerkenprofiel = kenmerkenprofiel
    )
}
