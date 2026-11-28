package io.pieterswillens.poc.domain.risicomodel.standaardisatie

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import kotlin.math.pow
import kotlin.math.sqrt

object StandardisatieFitter {
    private const val MIN_SPREIDING = 0.001

    fun fit(profielen: List<Map<DetectiekenmerkId, ExtractieResult>>): Map<DetectiekenmerkId, StandardisatieParameter> =
        DetectiekenmerkId.entries.map { id ->
            val waarden = profielen.mapNotNull { it[id]?.toModelWaarde() }
            val gemiddelde = waarden.gemiddelde()
            val standaardafwijking = waarden.standaardafwijking(gemiddelde)

            id to StandardisatieParameter(
                gemiddelde = gemiddelde,
                standaardafwijking = if (standaardafwijking < MIN_SPREIDING) 1.0 else standaardafwijking
            )
        }.toMap()

    private fun List<Double>.gemiddelde() = if (this.isEmpty()) 0.0 else this.average()

    private fun List<Double>.standaardafwijking(mean: Double): Double {
        return if (this.isEmpty()) {
            0.0
        } else {
            val sumOfSquares = this.sumOf { (it - mean).pow(2) }
            sqrt(sumOfSquares / this.size)
        }
    }
}

data class StandardisatieParameter(
    val gemiddelde: Double,
    val standaardafwijking: Double
)
