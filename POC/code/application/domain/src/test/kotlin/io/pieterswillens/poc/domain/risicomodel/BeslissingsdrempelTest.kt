package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given validatiescores to bepaal a beslissingsdrempel")
class BeslissingsdrempelTest {

    @Test
    fun `when phishing and legitimate emails are separable then the drempel is the lowest phishing score`() {
        val keuze = Beslissingsdrempel.bepaal(legitiem(0.1, 0.2) + phishing(0.7, 0.9))

        assertThat(keuze).isEqualTo(Drempelkeuze(Beslissingsdrempel(0.7), fpr = 0.0, recall = 1.0))
    }

    @Test
    fun `when exactly the maximale fpr is reached then that drempel is still allowed`() {
        val scores = legitiem(*scoresVan(aantal = 97, score = 0.1), 0.8, 0.8, 0.8) + phishing(0.6, 0.9)

        val keuze = Beslissingsdrempel.bepaal(scores)!!

        assertThat(keuze).isEqualTo(Drempelkeuze(Beslissingsdrempel(0.6), fpr = 0.03, recall = 1.0))
    }

    @Test
    fun `when a lower drempel would exceed the maximale fpr then recall is given up`() {
        val scores = legitiem(*scoresVan(aantal = 96, score = 0.1), 0.8, 0.8, 0.8, 0.8) + phishing(0.6, 0.9)

        val keuze = Beslissingsdrempel.bepaal(scores)!!

        assertThat(keuze).isEqualTo(Drempelkeuze(Beslissingsdrempel(0.9), fpr = 0.0, recall = 0.5))
    }

    @Test
    fun `when every drempel exceeds the maximale fpr then there is no drempel`() {
        assertThat(Beslissingsdrempel.bepaal(legitiem(0.1, 0.9) + phishing(0.5, 0.9))).isNull()
    }

    @Test
    fun `when there are no legitimate emails then the fpr cannot be guaranteed so there is no drempel`() {
        assertThat(Beslissingsdrempel.bepaal(phishing(0.7, 0.9))).isNull()
    }

    @Test
    fun `when there are no phishing emails then there is no drempel`() {
        assertThat(Beslissingsdrempel.bepaal(legitiem(0.1, 0.2))).isNull()
    }

    private fun scoresVan(aantal: Int, score: Double) = DoubleArray(aantal) { score }
    private fun legitiem(vararg scores: Double) = scores.map { Validatiescore(EmailAard.LEGITIEM, Risicoscore(it)) }
    private fun phishing(vararg scores: Double) = scores.map { Validatiescore(EmailAard.PHISHING, Risicoscore(it)) }
}
