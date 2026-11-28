package io.pieterswillens.poc.tribuo.adapter

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainer
import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainingResponse
import io.pieterswillens.poc.testdoubles.risicomodel.GestandaardiseerdeTrainingsDataTestBuilder
import io.pieterswillens.poc.testdoubles.risicomodel.MockRisicomodelTrainer
import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfig
import io.pieterswillens.poc.tribuo.adapter.config.TribuoConfigProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

interface RisicomodelTrainerTest {
    val trainer: RisicomodelTrainer

    @Test
    fun `when the trainer receives a trainingset containing a valid trainingsdataset`() {
        val response = trainer.train(GestandaardiseerdeTrainingsDataTestBuilder.build())

        assertThat(response).isInstanceOfSatisfying(RisicomodelTrainingResponse.Ok::class.java) {
            assertThat(it.gewichten.keys).containsExactlyInAnyOrderElementsOf(DetectiekenmerkId.entries.toSet())
            assertThat(it.artefact.bytes).isNotEmpty()
        }
    }
}

@DisplayName("Given a Tribuo RisicoModelTrainer")
class TribuoRisicomodelTrainerTest: RisicomodelTrainerTest {
    override val trainer = TribuoConfig(TribuoConfigProperties()).tribuoRisicomodelTrainer()
}

@DisplayName("Given a Mock RisicoModelTrainer")
class MockRisicomodelTrainerTest: RisicomodelTrainerTest {
    override val trainer = MockRisicomodelTrainer()
}