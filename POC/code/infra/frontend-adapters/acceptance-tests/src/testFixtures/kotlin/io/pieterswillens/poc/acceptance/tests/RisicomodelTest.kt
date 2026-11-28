package io.pieterswillens.poc.acceptance.tests

import io.pieterswillens.poc.acceptance.tests.presenters.TrainRisicomodelTestPresenter
import io.pieterswillens.poc.acceptance.tests.traits.RisicomodelTraits
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

interface RisicomodelTest: RisicomodelTraits {

    @Test
    fun `when testing the flow of a risicomodel`() {
        givenAGeregistreerdeDataset()
        val savedRisicomodelId = whenTrainingARisicomodel()
        thenTheRisicomodelShouldBeSaved(savedRisicomodelId)
    }

    fun whenTrainingARisicomodel(): RisicomodelId {
        val presenter = TrainRisicomodelTestPresenter()
        context.trainRisicomodel.trainRisicomodel(presenter = presenter)
        return presenter.presentedRisicomodelId
    }

    fun thenTheRisicomodelShouldBeSaved(savedRisicomodelId: RisicomodelId) {
        val savedRisicomodel = context.risicomodelRepository.get(savedRisicomodelId)

        assertThat(savedRisicomodel).isNotNull()
    }
}