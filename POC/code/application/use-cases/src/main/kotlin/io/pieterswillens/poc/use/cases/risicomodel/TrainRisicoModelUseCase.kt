package io.pieterswillens.poc.use.cases.risicomodel

import io.pieterswillens.poc.domain.EventPublisher
import io.pieterswillens.poc.domain.risicomodel.GeefTrainingsDatasetService
import io.pieterswillens.poc.domain.risicomodel.RisicoModelRepository
import io.pieterswillens.poc.domain.risicomodel.Risicomodel
import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainer
import io.pieterswillens.poc.domain.risicomodel.events.RisicoModelGetraind
import io.pieterswillens.poc.domain.risicomodel.presenter.TrainRisicomodelDomainPresenter
import io.pieterswillens.poc.use.cases.Command
import io.pieterswillens.poc.use.cases.UseCase
import io.pieterswillens.poc.vocabulary.Presenter
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

class TrainRisicoModelUseCase(
    private val risicoModelTrainer: RisicomodelTrainer,
    private val risicoModelRepository: RisicoModelRepository,
    private val geefTrainingsDatasetService: GeefTrainingsDatasetService,
    private val eventPublisher: EventPublisher
) : UseCase<TrainRisicoModelCommand, TrainRisicoModelPresenter> {
    override fun execute(
        command: TrainRisicoModelCommand, presenter: TrainRisicoModelPresenter
    ) {
        Risicomodel.train(
            geefTrainingsDatasetService = geefTrainingsDatasetService,
            risicomodelTrainer = risicoModelTrainer,
            presenter = presenter.asDomainPresenter()
        )?.let { risicomodel ->
            risicoModelRepository.save(risicomodel)
            eventPublisher.publish(RisicoModelGetraind(risicomodel.risicomodelId))
            presenter.risicoModelGetraind(risicomodel.risicomodelId)
        }
    }

    private fun TrainRisicoModelPresenter.asDomainPresenter() = object : TrainRisicomodelDomainPresenter {
        override fun nogGeenDatasetAangemaakt() {
            this@asDomainPresenter.nogGeenDatasetAangemaakt()
        }

        override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() {
            this@asDomainPresenter.datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn()
        }
    }
}

data object TrainRisicoModelCommand : Command

interface TrainRisicoModelPresenter : Presenter {
    fun risicoModelGetraind(risicoModelId: RisicomodelId)
    fun nogGeenDatasetAangemaakt()
    fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn()
}
