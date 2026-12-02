package io.pieterswillens.poc.domain.risicomodel.evaluatie

import io.pieterswillens.poc.vocabulary.EmailAard

data class Voorspelling(
    val werkelijkeAard: EmailAard,
    val voorspeldeAard: EmailAard
)

data class Confusionmatrix(
    val truePositives: Int,
    val falsePositives: Int,
    val trueNegatives: Int,
    val falseNegatives: Int
) {
    val fpr: Double? get() = ratio(falsePositives, falsePositives + trueNegatives)
    val recall: Double? get() = ratio(truePositives, truePositives + falseNegatives)
    val precision: Double? get() = ratio(truePositives, truePositives + falsePositives)
    val accuracy: Double? get() = ratio(truePositives + trueNegatives, truePositives + falsePositives + trueNegatives + falseNegatives)
    val f1: Double? get() = ratio(2 * truePositives, 2 * truePositives + falsePositives + falseNegatives)

    companion object {
        fun from(voorspellingen: List<Voorspelling>) = Confusionmatrix(
            truePositives = voorspellingen.count { it.werkelijkeAard == EmailAard.PHISHING && it.voorspeldeAard == EmailAard.PHISHING },
            falsePositives = voorspellingen.count { it.werkelijkeAard == EmailAard.LEGITIEM && it.voorspeldeAard == EmailAard.PHISHING },
            trueNegatives = voorspellingen.count { it.werkelijkeAard == EmailAard.LEGITIEM && it.voorspeldeAard == EmailAard.LEGITIEM },
            falseNegatives = voorspellingen.count { it.werkelijkeAard == EmailAard.PHISHING && it.voorspeldeAard == EmailAard.LEGITIEM },
        )

        private fun ratio(teller: Int, noemer: Int): Double? = if (noemer == 0) null else teller.toDouble() / noemer
    }
}
