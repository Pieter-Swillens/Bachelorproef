package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.risicomodel.evaluatie.Evaluatierapport
import io.pieterswillens.poc.domain.risicomodel.presenter.EvalueerRisicomodelDomainPresenter
import io.pieterswillens.poc.domain.risicomodel.presenter.TrainRisicomodelDomainPresenter
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.KenmerkenprofielStandardiser
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieFitter
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieParameter
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.TrainingsDataStanardiser
import io.pieterswillens.poc.vocabulary.dataset.Seed
import io.pieterswillens.poc.vocabulary.risicomodel.RisicomodelId

class Risicomodel private constructor(
    val risicomodelId: RisicomodelId,
    val standardisatieParameters: Map<DetectiekenmerkId, StandardisatieParameter>,
    val detectiekenmerkGewichten: Map<DetectiekenmerkId, Double>,
    val modelArtefact: ModelArtefact,
    val hyperParameters: HyperParameters,
    val beslissingsdrempel: Beslissingsdrempel
) {

    fun evalueer(
        geefEvaluatieDatasetService: GeefEvaluatieDatasetService,
        risicoscoreCalculator: RisicoscoreCalculator,
        seed: Seed,
        presenter: EvalueerRisicomodelDomainPresenter
    ): Evaluatierapport? {
        return when (val response = geefEvaluatieDatasetService.geefEvaluatieSet()) {
            GeefEvaluatieDatasetResponse.DatasetNotFound -> {
                presenter.nogGeenDatasetAangemaakt()
                null
            }
            GeefEvaluatieDatasetResponse.DetectiekenmerkenNogNietBerekend -> {
                presenter.datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn()
                null
            }
            is GeefEvaluatieDatasetResponse.Ok -> Evaluatierapport.opstellen(
                beoordelingen = response.evaluatieData.associateWith { beoordeel(it.kenmerkenprofiel, risicoscoreCalculator) },
                seed = seed
            )
        }
    }

    fun beoordeel(
        kenmerkenprofiel: Map<DetectiekenmerkId, ExtractieResult>,
        risicoscoreCalculator: RisicoscoreCalculator
    ): Risicobeoordeling {
        val gestandaardiseerdKenmerkenprofiel = KenmerkenprofielStandardiser.standaardiseer(kenmerkenprofiel, standardisatieParameters)

        return Risicobeoordeling(
            score = risicoscoreCalculator.calculate(modelArtefact, gestandaardiseerdKenmerkenprofiel),
            bijdragendeKenmerken = bepaalBijdragendeKenmerken(kenmerkenprofiel, gestandaardiseerdKenmerkenprofiel),
            beslissingsdrempel = beslissingsdrempel
        )
    }

    private fun bepaalBijdragendeKenmerken(
        kenmerkenprofiel: Map<DetectiekenmerkId, ExtractieResult>,
        gestandaardiseerdKenmerkenprofiel: Map<DetectiekenmerkId, Double>
    ): List<BijdragendKenmerk> {
        return gestandaardiseerdKenmerkenprofiel
            .mapNotNull { (kenmerk, zScore) -> kenmerk.asBijdragendKenmerk(zScore, kenmerkenprofiel) }
            .sortedByDescending { it.bijdrage }
    }

    fun DetectiekenmerkId.asBijdragendKenmerk(
        zScore: Double,
        kenmerkenprofiel: Map<DetectiekenmerkId, ExtractieResult>
    ): BijdragendKenmerk? {
        val gewicht = detectiekenmerkGewichten[this] ?: return null
        val bijdrageAanRisicoscore = gewicht * zScore

        val heeftPositiefGewicht = gewicht > 0.0
        val draagtMerkbaarBijAanRisicoscore = bijdrageAanRisicoscore >= MINIMALE_BIJDRAGE
        if (!heeftPositiefGewicht || !draagtMerkbaarBijAanRisicoscore) {
            return null
        }

        return BijdragendKenmerk(
            kenmerk = this,
            bijdrage = bijdrageAanRisicoscore,
            resultaat = kenmerkenprofiel.getValue(this)
        )
    }

    companion object {
        private const val MINIMALE_BIJDRAGE = 0.0005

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
                is GeefTrainingsDatasetResponse.Ok -> trainModel(geefTrainingsDataResponse.trainingsData, risicomodelTrainer, presenter)
            }
        }

        private fun trainModel(
            trainingsdata: Set<TrainingsData>,
            risicomodelTrainer: RisicomodelTrainer,
            presenter: TrainRisicomodelDomainPresenter
        ): Risicomodel? {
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
                    beslissingsdrempel = response.beslissingsdrempel
                )
                RisicomodelTrainingResponse.GeenModelVoldoetAanPrestatieEisen -> {
                    presenter.geenModelVoldoetAanPrestatieEisen()
                    null
                }
            }
        }
        fun fromSnapshot(snapshot: RisicomodelSnapshot): Risicomodel {
            return Risicomodel(
                risicomodelId = snapshot.risicomodelId,
                standardisatieParameters = snapshot.standardisatieParameters,
                detectiekenmerkGewichten = snapshot.detectiekenmerkGewichten,
                modelArtefact = snapshot.modelArtefact,
                hyperParameters = snapshot.hyperParameters,
                beslissingsdrempel = snapshot.beslissingsdrempel
            )
        }
    }
}
