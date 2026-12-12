package io.pieterswillens.poc.tribuo.adapter

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainingResponse
import io.pieterswillens.poc.testdoubles.risicomodel.GestandaardiseerdeTrainingsDataTestBuilder
import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfig
import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfigProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given a Tribuo RisicoscoreCalculator and a model trained on clearly separable data")
class TribuoRisicoscoreCalculatorTest {

    private val config = TribuoConfig(TribuoConfigProperties(costs = listOf(10.0), numberOfFolds = 3, minimumRecall = 0.0))
    private val calculator = config.tribuoRisicoscoreCalculator()

    private val modelArtefact = (config.tribuoRisicomodelTrainer().train(GestandaardiseerdeTrainingsDataTestBuilder.buildSeparable()) as RisicomodelTrainingResponse.Ok).artefact

    @Test
    fun `when the kenmerken resemble those of phishing emails then the risicoscore is high`() {
        val score = calculator.calculate(modelArtefact, profielMetWaarde(1.0))

        assertThat(score.value).isGreaterThan(0.5)
    }

    @Test
    fun `when the kenmerken resemble those of legitimate emails then the risicoscore is low`() {
        val score = calculator.calculate(modelArtefact, profielMetWaarde(-1.0))

        assertThat(score.value).isLessThan(0.5)
    }

    @Test
    fun `when the same model is used repeatedly then the same risicoscore is returned`() {
        val eerste = calculator.calculate(modelArtefact, profielMetWaarde(1.0))
        val tweede = calculator.calculate(modelArtefact, profielMetWaarde(1.0))

        assertThat(tweede).isEqualTo(eerste)
    }

    private fun profielMetWaarde(waarde: Double) = DetectiekenmerkId.entries.associateWith { waarde }
}
