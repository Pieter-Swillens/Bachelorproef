package io.pieterswillens.poc.testdoubles.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.ModelArtefact
import io.pieterswillens.poc.domain.risicomodel.RisicoscoreCalculator
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore

class MockRisicoscoreCalculator: RisicoscoreCalculator {
    private var toReturn = DEFAULT_RISICOSCORE

    var ontvangenModelArtefact: ModelArtefact? = null
        private set
    var ontvangenKenmerkenprofiel: Map<DetectiekenmerkId, Double>? = null
        private set

    override fun calculate(
        modelArtefact: ModelArtefact,
        gestandaardiseerdKenmerkenprofiel: Map<DetectiekenmerkId, Double>
    ): Risicoscore {
        this.ontvangenModelArtefact = modelArtefact
        this.ontvangenKenmerkenprofiel = gestandaardiseerdKenmerkenprofiel
        return toReturn
    }

    fun scoreToReturn(risicoscore: Risicoscore) {
        toReturn = risicoscore
    }

    private companion object {
        private val DEFAULT_RISICOSCORE = Risicoscore(0.5)
    }
}
