package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieParameter
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

data class RisicomodelSnapshot(
    val risicomodelId: RisicomodelId,
    val standardisatieParameters: Map<DetectiekenmerkId, StandardisatieParameter>,
    val detectiekenmerkGewichten: Map<DetectiekenmerkId, Double>,
    val modelArtefact: ModelArtefact,
    val hyperParameters: HyperParameters,
    val beslissingsdrempel: Beslissingsdrempel
)