package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.presenter.TrainRisicomodelDomainPresenter
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieFitter
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieParameter
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.TrainingsDataStanardiser
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

class Risicomodel private constructor(
    val risicomodelId: RisicomodelId,
    val standardisatieParameters: Map<DetectiekenmerkId, StandardisatieParameter>,
    val detectiekenmerkGewichten: Map<DetectiekenmerkId, Double>,
    val modelArtefact: ModelArtefact,
    val hyperParameters: HyperParameters
) {
    companion object {
        fun train(
            geefTrainingsDatasetService: GeefTrainingsDatasetService,
            risicomodelTrainer: RisicomodelTrainer,
            presenter: TrainRisicomodelDomainPresenter
        ): Risicomodel? {
            return when (val geefTrainingsDataResponse = geefTrainingsDatasetService.geefTrainingsSet()) {
                GeefTrainingsDatasetResponse.DatasetNotFound -> {
                    presenter.nogGeenDatasetAangemaakt()
                    null
                }
                GeefTrainingsDatasetResponse.DetectiekenmerkenNogNietBerekend -> {
                    presenter.datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn()
                    null
                }
                is GeefTrainingsDatasetResponse.Ok -> trainModel(geefTrainingsDataResponse.trainingsData, risicomodelTrainer)
            }
        }

        private fun trainModel(trainingsdata: Set<TrainingsData>, risicomodelTrainer: RisicomodelTrainer): Risicomodel {
            val standardisatieMetrieken = StandardisatieFitter.fit(trainingsdata.map { it.kenmerkenprofiel })
            val gestandardiseerdeTrainingsData = TrainingsDataStanardiser.standaardiseer(
                trainingsData = trainingsdata,
                standardisatieMetrieken = standardisatieMetrieken
            )

            return when (val response = risicomodelTrainer.train(gestandardiseerdeTrainingsData)) {
                is RisicomodelTrainingResponse.Ok -> Risicomodel(
                    risicomodelId = RisicomodelId.createNew(),
                    standardisatieParameters = standardisatieMetrieken,
                    detectiekenmerkGewichten = response.gewichten,
                    modelArtefact = response.artefact,
                    hyperParameters = response.hyperParameters,
                )
            }
        }

        fun fromSnapshot(snapshot: RisicomodelSnapshot): Risicomodel {
            return Risicomodel(
                risicomodelId = snapshot.risicomodelId,
                standardisatieParameters = snapshot.standardisatieParameters,
                detectiekenmerkGewichten = snapshot.detectiekenmerkGewichten,
                modelArtefact = snapshot.modelArtefact,
                hyperParameters = snapshot.hyperParameters
            )
        }
    }
}
