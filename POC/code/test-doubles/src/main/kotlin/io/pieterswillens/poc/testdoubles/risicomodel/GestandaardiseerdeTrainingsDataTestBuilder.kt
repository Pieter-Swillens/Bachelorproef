package io.pieterswillens.poc.testdoubles.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.GestandardiseerdeTrainingsData
import io.pieterswillens.poc.testdoubles.email.KenmerkenprofielTestBuilder
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.EmailId

object GestandaardiseerdeTrainingsDataTestBuilder {

    private var size = 70

    fun ofSize(size: Int): GestandaardiseerdeTrainingsDataTestBuilder {
        this.size = size
        return this
    }

    fun build(): Set<GestandardiseerdeTrainingsData> {
        return (1..size).map {
            GestandardiseerdeTrainingsData(
                emailId = EmailId.createNew(),
                emailAard = EmailAard.entries.random(),
                gestandardiseerdKenmerkenprofiel = KenmerkenprofielTestBuilder.buildStandardized()
            )
        }.toSet()
    }

    fun buildSeparable(aantalPerAard: Int = 35): Set<GestandardiseerdeTrainingsData> =
        (1..aantalPerAard).flatMap {
            listOf(
                EmailAard.PHISHING.metWaarde(1.0),
                EmailAard.LEGITIEM.metWaarde(-1.0)
            )
        }.toSet()

    fun buildIndistinguishable(aantalPerAard: Int = 35): Set<GestandardiseerdeTrainingsData> =
        (1..aantalPerAard).flatMap {
            listOf(
                EmailAard.PHISHING.metWaarde(1.0),
                EmailAard.LEGITIEM.metWaarde(1.0)
            )
        }.toSet()

    private fun EmailAard.metWaarde(waarde: Double) = GestandardiseerdeTrainingsData(
        emailId = EmailId.createNew(),
        emailAard = this,
        gestandardiseerdKenmerkenprofiel = DetectiekenmerkId.entries.associateWith { waarde }
    )
}
