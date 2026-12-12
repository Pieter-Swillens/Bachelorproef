package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.GestandardiseerdeTrainingsData

interface RisicomodelTrainer {
    fun train(trainingsData: Set<GestandardiseerdeTrainingsData>): RisicomodelTrainingResponse
}

sealed interface RisicomodelTrainingResponse {
    data class Ok(
        val gewichten: Map<DetectiekenmerkId, Double>,
        val artefact: ModelArtefact,
        val hyperParameters: HyperParameters,
        val beslissingsdrempel: Beslissingsdrempel
    ) : RisicomodelTrainingResponse

    data object GeenModelVoldoetAanPrestatieEisen : RisicomodelTrainingResponse
}

data class HyperParameters(
    val gebruikteCost: Double,
    val crossValidatieResultaten: List<CrossValidatieResult>
)

data class CrossValidatieResult(
    val cost: Double,
    val drempelkeuze: Drempelkeuze?
)

data class ModelArtefact(
    val bytes: ByteArray,
)
