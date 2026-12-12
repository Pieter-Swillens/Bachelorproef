package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.domain.risicomodel.evaluatie.Confusionmatrix
import io.pieterswillens.poc.domain.risicomodel.evaluatie.Voorspelling
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore

data class Beslissingsdrempel(val value: Double) {

    fun voorspelEmailAard(score: Risicoscore): EmailAard {
        return if (score.value >= value) EmailAard.PHISHING else EmailAard.LEGITIEM
    }

    companion object {
        const val MAXIMALE_FPR = 0.03

        fun bepaal(validatiescores: List<Validatiescore>): Drempelkeuze? =
            validatiescores
                .map { Beslissingsdrempel(it.risicoscore.value) }
                .sortedBy { it.value }
                .firstNotNullOfOrNull { it.alsToegestaneKeuze(validatiescores) }

        private fun Beslissingsdrempel.alsToegestaneKeuze(validatiescores: List<Validatiescore>): Drempelkeuze? {
            val confusionmatrix = Confusionmatrix.from(
                validatiescores.map { Voorspelling(it.werkelijkeAard, voorspelEmailAard(it.risicoscore)) }
            )
            val fpr = confusionmatrix.fpr ?: return null
            val recall = confusionmatrix.recall ?: return null

            return if (fpr <= MAXIMALE_FPR) Drempelkeuze(this, fpr, recall) else null
        }
    }
}

data class Validatiescore(
    val werkelijkeAard: EmailAard,
    val risicoscore: Risicoscore
)

data class Drempelkeuze(
    val beslissingsdrempel: Beslissingsdrempel,
    val fpr: Double,
    val recall: Double
)
