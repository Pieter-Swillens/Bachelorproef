package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.GestandardiseerdeTrainingsData

interface RisicomodelTrainer {
    fun train(trainingsData: Set<GestandardiseerdeTrainingsData>): RisicomodelTrainingResponse
}

sealed interface RisicomodelTrainingResponse {
    data class Ok(
        val gewichten: Map<DetectiekenmerkId, Double>,
        val artefact: ModelArtefact
    ) : RisicomodelTrainingResponse
}

data class ModelArtefact(
    val bytes: ByteArray,
)
