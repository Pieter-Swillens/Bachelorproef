package io.pieterswillens.poc.tribuo.adapter

import io.pieterswillens.poc.domain.risicomodel.Beslissingsdrempel
import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainingResponse
import io.pieterswillens.poc.testdoubles.risicomodel.GestandaardiseerdeTrainingsDataTestBuilder
import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfig
import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfigProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given a Tribuo RisicoModelTrainer with predefined costs")
class TribuoCrossValidatieTest {
    private val costs = listOf(0.1, 1.0, 10.0)
    private val trainer = TribuoConfig(
        TribuoConfigProperties(costs = costs, numberOfFolds = 3, minimumRecall = 0.0)
    ).tribuoRisicomodelTrainer()

    @Test
    fun `when training then the model carries the beslissingsdrempel of the used cost`() {
        val response = trainer.train(GestandaardiseerdeTrainingsDataTestBuilder.buildSeparable()) as RisicomodelTrainingResponse.Ok

        val gebruiktResultaat = response.hyperParameters.crossValidatieResultaten
            .single { it.cost == response.hyperParameters.gebruikteCost }
        assertThat(response.beslissingsdrempel).isEqualTo(gebruiktResultaat.drempelkeuze!!.beslissingsdrempel)
    }

    @Test
    fun `when training then every cost is cross-validated`() {
        val response = trainer.train(GestandaardiseerdeTrainingsDataTestBuilder.buildSeparable())

        assertThat(response).isInstanceOfSatisfying(RisicomodelTrainingResponse.Ok::class.java) { response ->
            val selectie = response.hyperParameters
            val resultaten = selectie.crossValidatieResultaten

            assertThat(resultaten.map { it.cost }).containsExactlyElementsOf(costs)
            assertThat(resultaten.mapNotNull { it.drempelkeuze }).isNotEmpty()
                .allSatisfy { assertThat(it.fpr).isLessThanOrEqualTo(Beslissingsdrempel.MAXIMALE_FPR) }
        }
    }
}