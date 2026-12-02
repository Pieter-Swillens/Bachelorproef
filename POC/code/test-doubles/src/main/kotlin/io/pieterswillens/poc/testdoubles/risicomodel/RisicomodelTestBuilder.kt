package io.pieterswillens.poc.testdoubles.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.HyperParameters
import io.pieterswillens.poc.domain.risicomodel.ModelArtefact
import io.pieterswillens.poc.domain.risicomodel.Risicomodel
import io.pieterswillens.poc.domain.risicomodel.RisicomodelSnapshot
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieParameter
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

class RisicomodelTestBuilder {

    private var risicomodelId = RisicomodelId.createNew()
    private var standardisatieParameters = DetectiekenmerkId.entries.associateWith { StandardisatieParameter(gemiddelde = 0.0, standaardafwijking = 1.0) }
    private var detectiekenmerkGewichten = DetectiekenmerkId.entries.associateWith { 0.0 }
    private var modelArtefact = ModelArtefact("modelArtefact".toByteArray())

    fun with(
        risicomodelId: RisicomodelId? = null,
        standardisatieParameters: Map<DetectiekenmerkId, StandardisatieParameter>? = null,
        detectiekenmerkGewichten: Map<DetectiekenmerkId, Double>? = null,
        modelArtefact: ModelArtefact? = null,
    ): RisicomodelTestBuilder {
        risicomodelId?.let { this.risicomodelId = it }
        standardisatieParameters?.let { this.standardisatieParameters = it }
        detectiekenmerkGewichten?.let { this.detectiekenmerkGewichten = it }
        modelArtefact?.let { this.modelArtefact = it }

        return this
    }

    fun build(): Risicomodel = Risicomodel.fromSnapshot(
        RisicomodelSnapshot(
            risicomodelId = risicomodelId,
            standardisatieParameters = standardisatieParameters,
            detectiekenmerkGewichten = detectiekenmerkGewichten,
            modelArtefact = modelArtefact,
            hyperParameters = HyperParameters(gebruikteCost = 1.0, crossValidatieResultaten = emptyList())
        )
    )
}
