package io.pieterswillens.poc.domain.risicomodel.standaardisatie

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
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
                gestandardiseerdKenmerkenprofiel = KenmerkenprofielStandardiser.standaardiseer(item.kenmerkenprofiel, standardisatieMetrieken)
            )
        }.toSet()
    }

}

data class GestandardiseerdeTrainingsData(
    val emailId: EmailId,
    val emailAard: EmailAard,
    val gestandardiseerdKenmerkenprofiel: Map<DetectiekenmerkId, Double>
)
