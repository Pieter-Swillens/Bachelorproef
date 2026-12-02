package io.pieterswillens.poc.api

import io.pieterswillens.poc.vocabulary.Presenter
import io.pieterswillens.poc.vocabulary.dataset.Seed
import io.pieterswillens.poc.vocabulary.risicomodel.UitlegTekortkomingReden

fun interface EvalueerRisicomodel {
    fun evalueerRisicomodel(seed: Seed, presenter: EvalueerRisicomodelPresenter)
}

interface EvalueerRisicomodelPresenter: Presenter {
    fun risicomodelGeevalueerd(evaluatieResultaat: EvaluatieResultaat)
    fun nogGeenRisicomodelGetraind()
    fun nogGeenDatasetAangemaakt()
    fun datasetBevatEmailsWaarvanDetectiekenmerkenNogNietBerekendZijn()
}

data class EvaluatieResultaat(
    val classificatie: ClassificatieResultaat,
    val uitleg: UitlegResultaat
)

data class ClassificatieResultaat(
    val truePositives: Int,
    val falsePositives: Int,
    val trueNegatives: Int,
    val falseNegatives: Int,
    val fpr: Double?,
    val recall: Double?,
    val precision: Double?,
    val accuracy: Double?,
    val f1: Double?
)

data class UitlegResultaat(
    val steekproefGrootte: Int,
    val gecontroleerdeBijdragen: Int,
    val tekortkomingen: List<UitlegTekortkomingResultaat>
) {
    val voldoetAanUitgangspunten: Boolean
        get() = tekortkomingen.isEmpty()
}

data class UitlegTekortkomingResultaat(
    val bestandsnaam: String,
    val kenmerk: String,
    val reden: UitlegTekortkomingReden
)