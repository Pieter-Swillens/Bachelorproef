package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore
import io.pieterswillens.poc.vocabulary.risicomodel.UitlegTekortkomingReden

data class Risicobeoordeling(
    val score: Risicoscore,
    val bijdragendeKenmerken: List<BijdragendKenmerk>,
    val beslissingsdrempel: Beslissingsdrempel
) {
    val voorspeldeAard: EmailAard
        get() = beslissingsdrempel.voorspelEmailAard(score)
}

data class BijdragendKenmerk(
    val kenmerk: DetectiekenmerkId,
    val bijdrage: Double,
    val resultaat: ExtractieResult
) {
    fun uitlegTekortkoming(): UitlegTekortkomingReden? = when (resultaat) {
        is ExtractieResult.Afwijkend -> if (resultaat.bewijs.isBlank()) UitlegTekortkomingReden.GEEN_CONCREET_BEWIJS else null
        is ExtractieResult.Gemeten -> UitlegTekortkomingReden.GEEN_CONCREET_BEWIJS
        ExtractieResult.NietAfwijkend, ExtractieResult.NietBepaalbaar -> UitlegTekortkomingReden.KENMERK_NIET_VASTGESTELD
    }
}