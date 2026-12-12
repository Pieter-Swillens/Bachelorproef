package io.pieterswillens.poc.cli.adapter.mocks

import io.pieterswillens.poc.api.TrainRisicomodel
import io.pieterswillens.poc.api.TrainRisicomodelPresenter
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

class MockTrainRisicomodel: TrainRisicomodel, MockApplicationApi<MockTrainRisicomodel.TestAction> {
    private var nextAction: TestAction? = null

    override fun trainRisicomodel(presenter: TrainRisicomodelPresenter) {
        when (nextAction) {
            TestAction.SUCCESSFULLY_TRAINED -> presenter.risicoModelGetraind(RisicomodelId.createNew())
            TestAction.NO_DATASET_AVAILABLE -> presenter.nogGeenDatasetAangemaakt()
            TestAction.NO_DETECTIEKENMERKEN_BEREKEND -> presenter.datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn()
            TestAction.NO_MODEL_SATISFIES_REQUIREMENTS -> presenter.geenModelVoldoetAanPrestatieEisen()
            else -> error("Unknown MockTrainRisicomodel.TestAction: $nextAction")
        }
    }

    override fun setNextAction(action: TestAction) {
        this.nextAction = action
    }

    override fun reset() {
        nextAction = null
    }

    enum class TestAction {
        SUCCESSFULLY_TRAINED,
        NO_DATASET_AVAILABLE,
        NO_DETECTIEKENMERKEN_BEREKEND,
        NO_MODEL_SATISFIES_REQUIREMENTS
    }
}