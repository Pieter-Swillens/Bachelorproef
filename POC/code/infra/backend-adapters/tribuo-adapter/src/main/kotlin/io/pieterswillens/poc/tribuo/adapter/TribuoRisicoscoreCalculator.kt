package io.pieterswillens.poc.tribuo.adapter

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.ModelArtefact
import io.pieterswillens.poc.domain.risicomodel.RisicoscoreCalculator
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore
import org.tribuo.Model
import org.tribuo.classification.Label
import org.tribuo.classification.LabelFactory
import org.tribuo.impl.ArrayExample
import java.io.ByteArrayInputStream

class TribuoRisicoscoreCalculator : RisicoscoreCalculator {

    private val gedeserialiseerdeModellen = mutableMapOf<ModelArtefact, Model<Label>>()

    override fun calculate(
        modelArtefact: ModelArtefact,
        gestandaardiseerdKenmerkenprofiel: Map<DetectiekenmerkId, Double>
    ): Risicoscore {
        val model = gedeserialiseerdeModellen.getOrPut(modelArtefact) { modelArtefact.deserialiseer() }

        val example = ArrayExample(labelFactory.unknownOutput)
        gestandaardiseerdKenmerkenprofiel.forEach { (kenmerk, waarde) -> example.add(kenmerk.name, waarde) }

        val kansOpPhishing = model.predict(example).outputScores.getValue(PHISHING_LABEL).score
        return Risicoscore(kansOpPhishing)
    }

    private fun ModelArtefact.deserialiseer() = Model.deserializeFromStream(ByteArrayInputStream(bytes)) as Model<Label>

    private companion object {
        private const val PHISHING_LABEL = "PHISHING"

        private val labelFactory = LabelFactory()
    }
}
