package io.pieterswillens.poc.use.cases.risicomodel

import io.pieterswillens.poc.api.TrainRisicomodel
import io.pieterswillens.poc.api.TrainRisicomodelPresenter
import io.pieterswillens.poc.domain.EventPublisher
import io.pieterswillens.poc.domain.risicomodel.GeefTrainingsDatasetService
import io.pieterswillens.poc.domain.risicomodel.Risicomodel
import io.pieterswillens.poc.domain.risicomodel.RisicomodelRepository
import io.pieterswillens.poc.domain.risicomodel.RisicomodelTrainer
import io.pieterswillens.poc.domain.risicomodel.events.RisicoModelGetraind
import io.pieterswillens.poc.domain.risicomodel.presenter.TrainRisicomodelDomainPresenter
import io.pieterswillens.poc.use.cases.Command
import io.pieterswillens.poc.use.cases.UseCase

class TrainRisicoModelUseCase(
    private val risicomodelTrainer: RisicomodelTrainer,
    private val risicomodelRepository: RisicomodelRepository,
    private val geefTrainingsDatasetService: GeefTrainingsDatasetService,
    private val eventPublisher: EventPublisher
) : TrainRisicomodel, UseCase<TrainRisicoModelCommand, TrainRisicomodelPresenter> {

    override fun trainRisicomodel(presenter: TrainRisicomodelPresenter) {
        execute(TrainRisicoModelCommand, presenter)
    }

    override fun execute(
        command: TrainRisicoModelCommand, presenter: TrainRisicomodelPresenter
    ) {
        Risicomodel.train(
            geefTrainingsDatasetService = geefTrainingsDatasetService,
            risicomodelTrainer = risicomodelTrainer,
            presenter = presenter.asDomainPresenter()
        )?.let { risicomodel ->
            risicomodelRepository.save(risicomodel)
            eventPublisher.publish(RisicoModelGetraind(risicomodel.risicomodelId))
            presenter.risicoModelGetraind(risicomodel.risicomodelId)
        }
    }

    private fun TrainRisicomodelPresenter.asDomainPresenter() = object : TrainRisicomodelDomainPresenter {
        override fun nogGeenDatasetAangemaakt() {
            this@asDomainPresenter.nogGeenDatasetAangemaakt()
        }

        override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() {
            this@asDomainPresenter.datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn()
        }

        override fun geenModelVoldoetAanPrestatieEisen() {
            this@asDomainPresenter.geenModelVoldoetAanPrestatieEisen()
        }
    }
}

data object TrainRisicoModelCommand : Command
