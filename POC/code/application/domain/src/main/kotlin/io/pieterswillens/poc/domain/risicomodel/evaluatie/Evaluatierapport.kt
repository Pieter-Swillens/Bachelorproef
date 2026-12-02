package io.pieterswillens.poc.domain.risicomodel.evaluatie

import io.pieterswillens.poc.domain.risicomodel.EvaluatieData
import io.pieterswillens.poc.domain.risicomodel.Risicobeoordeling
import io.pieterswillens.poc.vocabulary.dataset.Seed

data class Evaluatierapport(
    val confusionmatrix: Confusionmatrix,
    val uitlegControle: UitlegControle
) {
    companion object {
        fun opstellen(beoordelingen: Map<EvaluatieData, Risicobeoordeling>, seed: Seed): Evaluatierapport {
            val voorspellingen = beoordelingen.map { it.toVoorspelling() }

            return Evaluatierapport(
                confusionmatrix = Confusionmatrix.from(voorspellingen),
                uitlegControle = UitlegControle.controleer(beoordelingen, seed)
            )
        }

        private fun Map.Entry<EvaluatieData, Risicobeoordeling>.toVoorspelling() = Voorspelling(key.emailAard, value.voorspeldeAard)
    }
}
