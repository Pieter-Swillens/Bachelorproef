package io.pieterswillens.poc.use.cases.risicomodel

import io.pieterswillens.poc.api.*
import io.pieterswillens.poc.domain.risicomodel.GeefEvaluatieDatasetService
import io.pieterswillens.poc.domain.risicomodel.RisicomodelRepository
import io.pieterswillens.poc.domain.risicomodel.RisicoscoreCalculator
import io.pieterswillens.poc.domain.risicomodel.evaluatie.Evaluatierapport
import io.pieterswillens.poc.domain.risicomodel.presenter.EvalueerRisicomodelDomainPresenter
import io.pieterswillens.poc.use.cases.Command
import io.pieterswillens.poc.use.cases.UseCase
import io.pieterswillens.poc.vocabulary.dataset.Seed

class EvalueerRisicomodelUseCase(
    private val risicomodelRepository: RisicomodelRepository,
    private val geefEvaluatieDatasetService: GeefEvaluatieDatasetService,
    private val risicoscoreCalculator: RisicoscoreCalculator
) : EvalueerRisicomodel, UseCase<EvalueerRisicomodelCommand, EvalueerRisicomodelPresenter> {

    override fun evalueerRisicomodel(
        seed: Seed,
        presenter: EvalueerRisicomodelPresenter
    ) = execute(command = EvalueerRisicomodelCommand(seed), presenter = presenter)

    override fun execute(command: EvalueerRisicomodelCommand, presenter: EvalueerRisicomodelPresenter) {
        val risicomodel = risicomodelRepository.getLatest() ?: return presenter.nogGeenRisicomodelGetraind()

        risicomodel.evalueer(
            geefEvaluatieDatasetService = geefEvaluatieDatasetService,
            risicoscoreCalculator = risicoscoreCalculator,
            seed = command.seed,
            presenter = presenter.asDomainPresenter()
        )?.let { rapport ->
            presenter.risicomodelGeevalueerd(rapport.toEvaluatieResultaat())
        }
    }

    private fun EvalueerRisicomodelPresenter.asDomainPresenter() = object : EvalueerRisicomodelDomainPresenter {
        override fun nogGeenDatasetAangemaakt() = this@asDomainPresenter.nogGeenDatasetAangemaakt()
        override fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn() =
            this@asDomainPresenter.datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn()
    }

    private fun Evaluatierapport.toEvaluatieResultaat() = EvaluatieResultaat(
        classificatie = ClassificatieResultaat(
            truePositives = confusionmatrix.truePositives,
            falsePositives = confusionmatrix.falsePositives,
            trueNegatives = confusionmatrix.trueNegatives,
            falseNegatives = confusionmatrix.falseNegatives,
            fpr = confusionmatrix.fpr,
            recall = confusionmatrix.recall,
            precision = confusionmatrix.precision,
            accuracy = confusionmatrix.accuracy,
            f1 = confusionmatrix.f1
        ),
        uitleg = UitlegResultaat(
            steekproefGrootte = uitlegControle.steekproefGrootte,
            gecontroleerdeBijdragen = uitlegControle.gecontroleerdeBijdragen,
            tekortkomingen = uitlegControle.tekortkomingen.map {
                UitlegTekortkomingResultaat(
                    bestandsnaam = it.bestandsnaam,
                    kenmerk = it.kenmerk.name,
                    reden = it.reden
                )
            }
        )
    )
}

data class EvalueerRisicomodelCommand(val seed: Seed): Command
