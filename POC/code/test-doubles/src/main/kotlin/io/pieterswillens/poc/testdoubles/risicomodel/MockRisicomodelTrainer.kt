package io.pieterswillens.poc.testdoubles.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.HyperParameters
import io.pieterswillens.poc.domain.risicomodel.ModelArtefact
import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainer
import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainingResponse
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.GestandardiseerdeTrainingsData

class MockRisicomodelTrainer: RisicomodelTrainer {
    var trainingsData: Set<GestandardiseerdeTrainingsData>? = null
        private set

    override fun train(trainingsData: Set<GestandardiseerdeTrainingsData>): RisicomodelTrainingResponse {
        this.trainingsData = trainingsData
        return RisicomodelTrainingResponse.Ok(
            gewichten = DetectiekenmerkId.entries.associateWith { DEFAULT_KENMERK_GEWICHT },
            artefact = ModelArtefact("modelArtefact".toByteArray()),
            hyperParameters = HyperParameters(1.0, emptyList())
        )
    }

    private companion object {
        private const val DEFAULT_KENMERK_GEWICHT = 0.0
    }
}
