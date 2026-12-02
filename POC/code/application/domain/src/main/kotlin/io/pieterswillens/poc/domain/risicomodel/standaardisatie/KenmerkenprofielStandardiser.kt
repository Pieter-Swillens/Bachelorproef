package io.pieterswillens.poc.domain.risicomodel.standaardisatie

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult

object KenmerkenprofielStandardiser {

    fun standaardiseer(
        kenmerkenprofiel: Map<DetectiekenmerkId, ExtractieResult>,
        standardisatieMetrieken: Map<DetectiekenmerkId, StandardisatieParameter>
    ): Map<DetectiekenmerkId, Double> {
        return kenmerkenprofiel.map { entry ->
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
