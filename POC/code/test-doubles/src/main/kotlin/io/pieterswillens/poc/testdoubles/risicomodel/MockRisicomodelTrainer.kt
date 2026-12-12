package io.pieterswillens.poc.testdoubles.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.*
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.GestandardiseerdeTrainingsData

class MockRisicomodelTrainer: RisicomodelTrainer {
    var trainingsData: Set<GestandardiseerdeTrainingsData>? = null
        private set

    var geenModelVoldoetAanPrestatieEisen = false

    override fun train(trainingsData: Set<GestandardiseerdeTrainingsData>): RisicomodelTrainingResponse {
        this.trainingsData = trainingsData
        if (geenModelVoldoetAanPrestatieEisen) {
            return RisicomodelTrainingResponse.GeenModelVoldoetAanPrestatieEisen
        }
        return RisicomodelTrainingResponse.Ok(
            gewichten = DetectiekenmerkId.entries.associateWith { DEFAULT_KENMERK_GEWICHT },
            artefact = ModelArtefact("modelArtefact".toByteArray()),
            hyperParameters = HyperParameters(1.0, emptyList()),
            beslissingsdrempel = BESLISSINGSDREMPEL
        )
    }

    companion object {
        val BESLISSINGSDREMPEL = Beslissingsdrempel(0.7)
        private const val DEFAULT_KENMERK_GEWICHT = 0.0
    }
}
