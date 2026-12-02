package io.pieterswillens.poc.use.cases.risicomodel

import io.pieterswillens.poc.api.EvaluatieResultaat
import io.pieterswillens.poc.api.EvalueerRisicomodelPresenter
import io.pieterswillens.poc.testdoubles.TestUtils
import io.pieterswillens.poc.testdoubles.dataset.MockDatasetRepository
import io.pieterswillens.poc.testdoubles.dataset.MockGeefEvaluatieDatasetService
import io.pieterswillens.poc.testdoubles.dataset.testbuilder.DatasetTestBuilder
import io.pieterswillens.poc.testdoubles.risicomodel.MockRisicomodelRepository
import io.pieterswillens.poc.testdoubles.risicomodel.MockRisicoscoreCalculator
import io.pieterswillens.poc.testdoubles.risicomodel.RisicomodelTestBuilder
import io.pieterswillens.poc.vocabulary.dataset.Seed
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("Given a use case to evalueer the risicomodel")
class EvalueerRisicomodelUseCaseTest {

    private val risicomodelRepository = MockRisicomodelRepository()
    private val datasetRepository = MockDatasetRepository()
    private val geefEvaluatieDatasetService = MockGeefEvaluatieDatasetService(datasetRepository)
    private val risicoscoreCalculator = MockRisicoscoreCalculator()
    private val useCase = EvalueerRisicomodelUseCase(
        risicomodelRepository = risicomodelRepository,
        geefEvaluatieDatasetService = geefEvaluatieDatasetService,
        risicoscoreCalculator = risicoscoreCalculator
    )

    private val risicomodel = RisicomodelTestBuilder().build()
    private val dataset = DatasetTestBuilder().build()

    @BeforeEach
    fun setUp() {
        risicomodelRepository.save(risicomodel)
        datasetRepository.save(dataset)
    }

    @Nested
    internal inner class `when evaluating the risicomodel`: FailingEvalueerRisicomodelPresenter() {

        private lateinit var presentedResultaat: EvaluatieResultaat

        @BeforeEach
        fun setUp() {
            risicoscoreCalculator.scoreToReturn(Risicoscore(0.9))
            useCase.execute(EvalueerRisicomodelCommand(Seed.DEFAULT), this)
        }

        @Test
        fun `then every email of the evaluatieset of the latest dataset is classified by the latest risicomodel`() {
            val classificatie = presentedResultaat.classificatie

            assertThat(risicoscoreCalculator.ontvangenModelArtefact).isSameAs(risicomodel.modelArtefact)
            assertThat(classificatie.truePositives + classificatie.falsePositives).isEqualTo(dataset.evaluatieSet.size)
            assertThat(classificatie.trueNegatives + classificatie.falseNegatives).isEqualTo(0)
        }

        @Test
        fun `then the uitleg is checked on the evaluatieset`() {
            assertThat(presentedResultaat.uitleg.steekproefGrootte).isEqualTo(dataset.evaluatieSet.size)
            assertThat(presentedResultaat.uitleg.voldoetAanUitgangspunten).isTrue()
        }

        override fun risicomodelGeevalueerd(evaluatieResultaat: EvaluatieResultaat) {
            this.presentedResultaat = evaluatieResultaat
        }
    }

    @Nested
    internal inner class `when no risicomodel has been trained`: FailingEvalueerRisicomodelPresenter() {

        private var nogGeenRisicomodelGetraindCalled = false

        @BeforeEach
        fun setUp() {
            risicomodelRepository.clear()
            useCase.execute(EvalueerRisicomodelCommand(Seed.DEFAULT), this)
        }

        @Test
        fun `then nogGeenRisicomodelGetraind is presented`() {
            assertThat(nogGeenRisicomodelGetraindCalled).isTrue()
        }

        @Test
        fun `then the evaluatieset is not classified`() {
            assertThat(risicoscoreCalculator.ontvangenModelArtefact).isNull()
        }

        override fun nogGeenRisicomodelGetraind() {
            this.nogGeenRisicomodelGetraindCalled = true
        }
    }

    @Nested
    internal inner class `when the dataset does not exist`: FailingEvalueerRisicomodelPresenter() {

        private var nogGeenDatasetAangemaaktCalled = false

        @BeforeEach
        fun setUp() {
            datasetRepository.clear()
            useCase.execute(EvalueerRisicomodelCommand(Seed.DEFAULT), this)
        }

        @Test
        fun `then nogGeenDatasetAangemaakt is presented`() {
            assertThat(nogGeenDatasetAangemaaktCalled).isTrue()
        }

        override fun nogGeenDatasetAangemaakt() {
            this.nogGeenDatasetAangemaaktCalled = true
        }
    }

    @Nested
    internal inner class `when the evaluatieset contains emails for which the detectiekenmerken are not yet berekend`: FailingEvalueerRisicomodelPresenter() {

        private var datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijnCalled = false

        @BeforeEach
        fun setUp() {
            geefEvaluatieDatasetService.detectiekenmerkenNogNietBerekend = true
            useCase.execute(EvalueerRisicomodelCommand(Seed.DEFAULT), this)
        }

        @Test
        fun `then datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn is presented`() {
            assertThat(datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijnCalled).isTrue()
        }

        override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() {
            this.datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijnCalled = true
        }
    }

    open class FailingEvalueerRisicomodelPresenter: EvalueerRisicomodelPresenter {
        override fun risicomodelGeevalueerd(evaluatieResultaat: EvaluatieResultaat) = TestUtils.fail()
        override fun nogGeenRisicomodelGetraind() = TestUtils.fail()
        override fun nogGeenDatasetAangemaakt() = TestUtils.fail()
        override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() = TestUtils.fail()
    }
}
