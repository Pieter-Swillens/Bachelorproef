package io.pieterswillens.poc.acceptance.tests.presenters

import io.pieterswillens.poc.api.EvaluatieResultaat
import io.pieterswillens.poc.api.EvalueerRisicomodelPresenter
import io.pieterswillens.poc.testdoubles.TestUtils

class EvalueerRisicomodelTestPresenter: EvalueerRisicomodelPresenter {
    lateinit var presentedEvaluatieResultaat: EvaluatieResultaat

    override fun risicomodelGeevalueerd(evaluatieResultaat: EvaluatieResultaat) {
        presentedEvaluatieResultaat = evaluatieResultaat
    }

    override fun nogGeenRisicomodelGetraind() = TestUtils.fail()
    override fun nogGeenDatasetAangemaakt() = TestUtils.fail()
    override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() = TestUtils.fail()
}
