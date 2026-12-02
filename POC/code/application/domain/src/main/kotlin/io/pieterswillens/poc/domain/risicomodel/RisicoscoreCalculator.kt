package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore

fun interface RisicoscoreCalculator {
    fun calculate(
        modelArtefact: ModelArtefact,
        gestandaardiseerdKenmerkenprofiel: Map<DetectiekenmerkId, Double>
    ): Risicoscore
}
