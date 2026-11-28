package io.pieterswillens.poc.domain.risicomodel.standaardisatie

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.risicomodel.TrainingsData
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.EmailId

object TrainingsDataStanardiser {

    fun standaardiseer(
        trainingsData: Set<TrainingsData>,
        standardisatieMetrieken: Map<DetectiekenmerkId, StandardisatieParameter>
    ): Set<GestandardiseerdeTrainingsData> {
        return trainingsData.map { item ->
            GestandardiseerdeTrainingsData(
                emailId = item.emailId,
                emailAard = item.emailAard,
                gestandardiseerdKenmerkenprofiel = item.kenmerkenprofiel.standardize(standardisatieMetrieken)
            )
        }.toSet()
    }

    private fun Map<DetectiekenmerkId, ExtractieResult>.standardize(standardisatieMetrieken: Map<DetectiekenmerkId, StandardisatieParameter>): Map<DetectiekenmerkId, Double> {
        return this.map { entry ->
            val metriek = standardisatieMetrieken[entry.key]!!
            val waarde = entry.value.toModelWaarde()

            val zScore = if (waarde == null) {
                0.0
            } else {
                (waarde - metriek.gemiddelde) / metriek.standaardafwijking
            }

            entry.key to zScore
        }.toMap()
    }

}

data class GestandardiseerdeTrainingsData(
    val emailId: EmailId,
    val emailAard: EmailAard,
    val gestandardiseerdKenmerkenprofiel: Map<DetectiekenmerkId, Double>
)
