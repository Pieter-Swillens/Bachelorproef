package io.pieterswillens.poc.use.cases.risicomodel

import io.pieterswillens.poc.api.TrainRisicomodelPresenter
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.GeefTrainingsDatasetResponse
import io.pieterswillens.poc.domain.risicomodel.events.RisicoModelGetraind
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieFitter
import io.pieterswillens.poc.testdoubles.MockEventPublisher
import io.pieterswillens.poc.testdoubles.TestUtils
import io.pieterswillens.poc.testdoubles.dataset.MockDatasetRepository
import io.pieterswillens.poc.testdoubles.dataset.MockGeefTrainingsDatasetService
import io.pieterswillens.poc.testdoubles.dataset.testbuilder.DatasetTestBuilder
import io.pieterswillens.poc.testdoubles.risicomodel.MockRisicomodelRepository
import io.pieterswillens.poc.testdoubles.risicomodel.MockRisicomodelTrainer
import io.pieterswillens.poc.vocabulary.dataset.DatasetId
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("Given a use case to train the detection model model")
class TrainRisicomodelUseCaseTest {

    private val eventPublisher = MockEventPublisher()
    private val datasetRepository = MockDatasetRepository()
    private val geefTrainingsDatasetService = MockGeefTrainingsDatasetService(datasetRepository)
    private val risicoModelRepository = MockRisicomodelRepository()
    private val risicoModelTrainer = MockRisicomodelTrainer()
    private val useCase = TrainRisicoModelUseCase(
        risicomodelTrainer = risicoModelTrainer,
        risicomodelRepository = risicoModelRepository,
        geefTrainingsDatasetService = geefTrainingsDatasetService,
        eventPublisher = eventPublisher
    )

    private val datasetId = DatasetId.createNew()

    @BeforeEach
    fun setUp() {
        datasetRepository.save(
            DatasetTestBuilder().with(datasetId = datasetId).build()
        )
    }

    @Nested
    internal inner class `when training the model`: FailingTrainRisicoModelPresenter() {

        private var risicoModelGetraindCalled = false
        private lateinit var risicoModelId: RisicomodelId

        @BeforeEach
        fun setUp() {
            useCase.execute(TrainRisicoModelCommand, this)
        }

        @Test
        fun `then the model is saved`() {
            val geefTrainingsDataResponse = geefTrainingsDatasetService.geefTrainingsSet() as GeefTrainingsDatasetResponse.Ok
            val expectedStandardisationMetrics = StandardisatieFitter.fit(geefTrainingsDataResponse.trainingsData.map { it.kenmerkenprofiel })

            assertThat(risicoModelRepository.storedItems.values).anySatisfy { risicoModel ->
                assertThat(risicoModel.risicomodelId).isEqualTo(risicoModelId)
                assertThat(risicoModel.standardisatieParameters).isEqualTo(expectedStandardisationMetrics)
                assertThat(risicoModel.detectiekenmerkGewichten).containsOnlyKeys(DetectiekenmerkId.entries)
                assertThat(risicoModel.modelArtefact).isNotNull()
                assertThat(risicoModel.hyperParameters).isNotNull()
                assertThat(risicoModel.beslissingsdrempel).isEqualTo(MockRisicomodelTrainer.BESLISSINGSDREMPEL)
            }
        }

        @Test
        fun `then the risicoModelTrainer is called`() {
            assertThat(risicoModelTrainer.trainingsData).isNotNull()
        }

        @Test
        fun `then a RisicoModelGetraind is published`() {
            assertThat(eventPublisher.lastStoredEvent).isEqualTo(RisicoModelGetraind(risicoModelId = risicoModelId))
        }

        @Test
        fun `then risicoModelGetraind is presented`() {
            assertThat(risicoModelGetraindCalled).isTrue()
        }

        override fun risicoModelGetraind(risicoModelId: RisicomodelId) {
            this.risicoModelGetraindCalled = true
            this.risicoModelId = risicoModelId
        }
    }

    @Nested
    internal inner class `when the dataset does not exist`: FailingTrainRisicoModelPresenter() {

        private var datasetNotFoundCalled = false

        @BeforeEach
        fun setUp() {
            datasetRepository.clear()
            useCase.execute(TrainRisicoModelCommand, this)
        }

        @Test
        fun `then no model is saved`() {
            assertThat(risicoModelRepository.storedItems).isEmpty()
        }

        @Test
        fun `then the risicoModelTrainer is not called`() {
            assertThat(risicoModelTrainer.trainingsData).isNull()
        }

        @Test
        fun `then a no RisicoModelGetraind is published`() {
            assertThat(eventPublisher.hasNoEventPublished()).isTrue()
        }

        @Test
        fun `then datasetNotFound is presented`() {
            assertThat(datasetNotFoundCalled).isTrue()
        }

        override fun nogGeenDatasetAangemaakt() {
            this.datasetNotFoundCalled = true
        }
    }

    @Nested
    internal inner class `when the dataset contains emails for which the detectiekenmerken are not yet berekend`: FailingTrainRisicoModelPresenter() {

        private var datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijnCalled = false

        @BeforeEach
        fun setUp() {
            geefTrainingsDatasetService.detectiekenmerkenNogNietBerekend = true
            useCase.execute(TrainRisicoModelCommand, this)
        }

        @Test
        fun `then no model is saved`() {
            assertThat(risicoModelRepository.storedItems).isEmpty()
        }

        @Test
        fun `then the risicoModelTrainer is not called`() {
            assertThat(risicoModelTrainer.trainingsData).isNull()
        }

        @Test
        fun `then a no RisicoModelGetraind is published`() {
            assertThat(eventPublisher.hasNoEventPublished()).isTrue()
        }

        @Test
        fun `then datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn is presented`() {
            assertThat(datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijnCalled).isTrue()
        }

        override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() {
            this.datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijnCalled = true
        }
    }

    @Nested
    internal inner class `when no model satisfies the prestatie-eisen`: FailingTrainRisicoModelPresenter() {

        private var geenModelVoldoetAanPrestatieEisenCalled = false

        @BeforeEach
        fun setUp() {
            risicoModelTrainer.geenModelVoldoetAanPrestatieEisen = true
            useCase.execute(TrainRisicoModelCommand, this)
        }

        @Test
        fun `then no model is saved`() {
            assertThat(risicoModelRepository.storedItems).isEmpty()
        }

        @Test
        fun `then a no RisicoModelGetraind is published`() {
            assertThat(eventPublisher.hasNoEventPublished()).isTrue()
        }

        @Test
        fun `then geenModelVoldoetAanPrestatieEisen is presented`() {
            assertThat(geenModelVoldoetAanPrestatieEisenCalled).isTrue()
        }

        override fun geenModelVoldoetAanPrestatieEisen() {
            this.geenModelVoldoetAanPrestatieEisenCalled = true
        }
    }

    open class FailingTrainRisicoModelPresenter: TrainRisicomodelPresenter {
        override fun risicoModelGetraind(risicoModelId: RisicomodelId) = TestUtils.fail()
        override fun nogGeenDatasetAangemaakt() = TestUtils.fail()
        override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() = TestUtils.fail()
        override fun geenModelVoldoetAanPrestatieEisen() = TestUtils.fail()
    }
}
