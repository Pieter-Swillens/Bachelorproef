package io.pieterswillens.poc.cli.adapter.mocks

import io.pieterswillens.poc.api.*
import io.pieterswillens.poc.vocabulary.dataset.Seed

class MockEvalueerRisicomodel: EvalueerRisicomodel, MockApplicationApi<MockEvalueerRisicomodel.TestAction> {
    private var nextAction: TestAction? = null

    var usedSeed: Seed? = null
        private set
    var evaluatieResultaat: EvaluatieResultaat = DEFAULT_EVALUATIE_RESULTAAT

    override fun evalueerRisicomodel(seed: Seed, presenter: EvalueerRisicomodelPresenter) {
        this.usedSeed = seed
        when (nextAction) {
            TestAction.SUCCESSFULLY_EVALUATED -> presenter.risicomodelGeevalueerd(evaluatieResultaat)
            TestAction.NO_RISICOMODEL_AVAILABLE -> presenter.nogGeenRisicomodelGetraind()
            TestAction.NO_DATASET_AVAILABLE -> presenter.nogGeenDatasetAangemaakt()
            TestAction.NO_DETECTIEKENMERKEN_BEREKEND -> presenter.datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn()
            else -> error("Unknown MockEvalueerRisicomodel.TestAction: $nextAction")
        }
    }

    override fun setNextAction(action: TestAction) {
        this.nextAction = action
    }

    override fun reset() {
        nextAction = null
        usedSeed = null
        evaluatieResultaat = DEFAULT_EVALUATIE_RESULTAAT
    }

    enum class TestAction {
        SUCCESSFULLY_EVALUATED,
        NO_RISICOMODEL_AVAILABLE,
        NO_DATASET_AVAILABLE,
        NO_DETECTIEKENMERKEN_BEREKEND
    }

    companion object {
        val DEFAULT_EVALUATIE_RESULTAAT = EvaluatieResultaat(
            classificatie = ClassificatieResultaat(
                truePositives = 8,
                falsePositives = 1,
                trueNegatives = 9,
                falseNegatives = 2,
                fpr = 0.1,
                recall = 0.8,
                precision = 8.0 / 9,
                accuracy = 0.85,
                f1 = 16.0 / 19
            ),
            uitleg = UitlegResultaat(
                steekproefGrootte = 20,
                gecontroleerdeBijdragen = 5,
                tekortkomingen = emptyList()
            )
        )
    }
}
