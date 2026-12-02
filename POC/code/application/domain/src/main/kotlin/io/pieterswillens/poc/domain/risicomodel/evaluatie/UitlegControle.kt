package io.pieterswillens.poc.domain.risicomodel.evaluatie

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.risicomodel.EvaluatieData
import io.pieterswillens.poc.domain.risicomodel.Risicobeoordeling
import io.pieterswillens.poc.vocabulary.EmailId
import io.pieterswillens.poc.vocabulary.dataset.Seed
import io.pieterswillens.poc.vocabulary.risicomodel.UitlegTekortkomingReden
import kotlin.random.Random

data class UitlegControle(
    val steekproefGrootte: Int,
    val gecontroleerdeBijdragen: Int,
    val tekortkomingen: List<UitlegTekortkoming>
) {
    val voldoetAanUitgangspunten: Boolean
        get() = tekortkomingen.isEmpty()

    companion object {
        const val MAXIMALE_STEEKPROEF = 50

        fun controleer(beoordelingen: Map<EvaluatieData, Risicobeoordeling>, seed: Seed): UitlegControle {
            val steekproef = trekSteekproef(beoordelingen, seed)

            return UitlegControle(
                steekproefGrootte = steekproef.size,
                gecontroleerdeBijdragen = steekproef.sumOf { (_, beoordeling) -> beoordeling.bijdragendeKenmerken.size },
                tekortkomingen = steekproef.flatMap { (data, beoordeling) -> data.tekortkomingenIn(beoordeling) }
            )
        }

        private fun trekSteekproef(beoordelingen: Map<EvaluatieData, Risicobeoordeling>, seed: Seed) =
            beoordelingen.entries
                .sortedBy { it.key.bestandsnaam }
                .shuffled(Random(seed.value))
                .take(MAXIMALE_STEEKPROEF)

        private fun EvaluatieData.tekortkomingenIn(beoordeling: Risicobeoordeling) =
            beoordeling.bijdragendeKenmerken.mapNotNull { bijdrage ->
                val reden = bijdrage.uitlegTekortkoming() ?: return@mapNotNull null
                UitlegTekortkoming(emailId, bestandsnaam, bijdrage.kenmerk, reden)
            }
    }
}

data class UitlegTekortkoming(
    val emailId: EmailId,
    val bestandsnaam: String,
    val kenmerk: DetectiekenmerkId,
    val reden: UitlegTekortkomingReden
)