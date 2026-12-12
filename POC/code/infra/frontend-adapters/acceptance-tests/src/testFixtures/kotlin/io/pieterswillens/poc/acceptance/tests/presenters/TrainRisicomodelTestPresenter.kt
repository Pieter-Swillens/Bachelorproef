package io.pieterswillens.poc.acceptance.tests.presenters

import io.pieterswillens.poc.api.TrainRisicomodelPresenter
import io.pieterswillens.poc.testdoubles.TestUtils
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

class TrainRisicomodelTestPresenter: TrainRisicomodelPresenter {
    lateinit var presentedRisicomodelId: RisicomodelId

    override fun risicoModelGetraind(risicoModelId: RisicomodelId) {
        presentedRisicomodelId = risicoModelId
    }

    override fun nogGeenDatasetAangemaakt() = TestUtils.fail()
    override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() = TestUtils.fail()
    override fun geenModelVoldoetAanPrestatieEisen() = TestUtils.fail()
}