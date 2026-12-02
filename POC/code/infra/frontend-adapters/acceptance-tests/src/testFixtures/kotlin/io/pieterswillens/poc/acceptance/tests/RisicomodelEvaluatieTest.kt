package io.pieterswillens.poc.acceptance.tests

import io.pieterswillens.poc.acceptance.tests.presenters.EvalueerRisicomodelTestPresenter
import io.pieterswillens.poc.acceptance.tests.traits.RisicomodelTraits
import io.pieterswillens.poc.api.EvaluatieResultaat
import io.pieterswillens.poc.vocabulary.dataset.Seed
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

interface RisicomodelEvaluatieTest: RisicomodelTraits {

    @Test
    fun `when testing the flow of the evaluation of a risicomodel`() {
        givenEenGetraindRisicomodel()
        val evaluatieResultaat = whenEvaluatingTheRisicomodel()
        thenEveryEmailOfTheEvaluatieSetShouldBeClassified(evaluatieResultaat)
    }

    fun whenEvaluatingTheRisicomodel(): EvaluatieResultaat {
        val presenter = EvalueerRisicomodelTestPresenter()
        context.evalueerRisicomodel.evalueerRisicomodel(seed = Seed.DEFAULT, presenter = presenter)
        return presenter.presentedEvaluatieResultaat
    }

    fun thenEveryEmailOfTheEvaluatieSetShouldBeClassified(evaluatieResultaat: EvaluatieResultaat) {
        val evaluatieSet = context.datasetRepository.getLatest()!!.evaluatieSet
        val classificatie = evaluatieResultaat.classificatie

        assertThat(classificatie.truePositives + classificatie.falsePositives + classificatie.trueNegatives + classificatie.falseNegatives)
            .isEqualTo(evaluatieSet.size)
    }
}
