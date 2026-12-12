package io.pieterswillens.poc.testdoubles.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.*
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieParameter
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

class RisicomodelTestBuilder {

    private var risicomodelId = RisicomodelId.createNew()
    private var standardisatieParameters = DetectiekenmerkId.entries.associateWith { StandardisatieParameter(gemiddelde = 0.0, standaardafwijking = 1.0) }
    private var detectiekenmerkGewichten = DetectiekenmerkId.entries.associateWith { 0.0 }
    private var modelArtefact = ModelArtefact("modelArtefact".toByteArray())

    private var beslissingsdrempel = Beslissingsdrempel(0.5)

    fun with(
        risicomodelId: RisicomodelId? = null,
        standardisatieParameters: Map<DetectiekenmerkId, StandardisatieParameter>? = null,
        detectiekenmerkGewichten: Map<DetectiekenmerkId, Double>? = null,
        modelArtefact: ModelArtefact? = null,
        beslissingsdrempel: Beslissingsdrempel? = null,
    ): RisicomodelTestBuilder {
        risicomodelId?.let { this.risicomodelId = it }
        standardisatieParameters?.let { this.standardisatieParameters = it }
        detectiekenmerkGewichten?.let { this.detectiekenmerkGewichten = it }
        modelArtefact?.let { this.modelArtefact = it }

        beslissingsdrempel?.let { this.beslissingsdrempel = it }

        return this
    }

    fun build(): Risicomodel = Risicomodel.fromSnapshot(
        RisicomodelSnapshot(
            risicomodelId = risicomodelId,
            standardisatieParameters = standardisatieParameters,
            detectiekenmerkGewichten = detectiekenmerkGewichten,
            modelArtefact = modelArtefact,
            hyperParameters = HyperParameters(gebruikteCost = 1.0, crossValidatieResultaten = emptyList()),
            beslissingsdrempel = beslissingsdrempel
        )
    )
}
