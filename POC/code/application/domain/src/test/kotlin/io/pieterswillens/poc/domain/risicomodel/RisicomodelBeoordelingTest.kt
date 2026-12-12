package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId.*
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieParameter
import io.pieterswillens.poc.testdoubles.risicomodel.MockRisicoscoreCalculator
import io.pieterswillens.poc.testdoubles.risicomodel.RisicomodelTestBuilder
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given a risicomodel to beoordeel the kenmerkenprofiel of an email")
class RisicomodelBeoordelingTest {

    private val risicoscoreCalculator = MockRisicoscoreCalculator()
    private val risicomodel = RisicomodelTestBuilder().with(
        standardisatieParameters = DetectiekenmerkId.entries.associateWith { StandardisatieParameter(gemiddelde = 0.2, standaardafwijking = 0.4) },
        detectiekenmerkGewichten = mapOf(
            A1_FROM_WIJKT_AF_VAN_REPLY_TO to 2.0,
            A2_FROM_WIJKT_AF_VAN_RETURN_PATH to -2.0,
            A3_REPLY_TO_AF_VAN_RETURN_PATH to 0.0,
            A4_AANTAL_VERSCHILLENDE_DOMEINEN to 1.0
        )
    ).build()

    @Test
    fun `when the risicoscore is calculated then the berekenaar receives the model and the gestandaardiseerde kenmerkenprofiel`() {
        risicomodel.beoordeel(
            profiel(A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.Afwijkend("bewijs")),
            risicoscoreCalculator
        )

        assertThat(risicoscoreCalculator.ontvangenModelArtefact).isEqualTo(risicomodel.modelArtefact)
        assertThat(risicoscoreCalculator.ontvangenKenmerkenprofiel!!.getValue(A1_FROM_WIJKT_AF_VAN_REPLY_TO)).isCloseTo(2.0, within(0.001))
    }

    @Test
    fun `when a kenmerk with a positive weight is afwijkend then it contributes to the risicoscore`() {
        val beoordeling = risicomodel.beoordeel(
            profiel(A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.Afwijkend("bewijs")),
            risicoscoreCalculator
        )

        assertThat(beoordeling.bijdragendeKenmerken).hasSize(1)
        assertThat(beoordeling.bijdragendeKenmerken.single().kenmerk).isEqualTo(A1_FROM_WIJKT_AF_VAN_REPLY_TO)
        assertThat(beoordeling.bijdragendeKenmerken.single().bijdrage).isCloseTo(4.0, within(0.001))
        assertThat(beoordeling.bijdragendeKenmerken.single().resultaat).isEqualTo(ExtractieResult.Afwijkend("bewijs"))
    }

    @Test
    fun `when a kenmerk with a positive weight is niet afwijkend then it does not contribute to the risicoscore`() {
        val beoordeling = risicomodel.beoordeel(
            profiel(A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietAfwijkend),
            risicoscoreCalculator
        )

        assertThat(beoordeling.bijdragendeKenmerken).isEmpty()
    }

    @Test
    fun `when a kenmerk is niet bepaalbaar then it does not contribute to the risicoscore`() {
        val beoordeling = risicomodel.beoordeel(profiel(), risicoscoreCalculator)

        assertThat(beoordeling.bijdragendeKenmerken).isEmpty()
    }

    @Test
    fun `when a kenmerk with a negative weight is niet afwijkend then it contributes to the risicoscore`() {
        val beoordeling = risicomodel.beoordeel(
            profiel(A2_FROM_WIJKT_AF_VAN_RETURN_PATH to ExtractieResult.NietAfwijkend),
            risicoscoreCalculator
        )

        assertThat(beoordeling.bijdragendeKenmerken.single().kenmerk).isEqualTo(A2_FROM_WIJKT_AF_VAN_RETURN_PATH)
        assertThat(beoordeling.bijdragendeKenmerken.single().resultaat).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `when multiple kenmerken contribute then the largest contribution comes first`() {
        val beoordeling = risicomodel.beoordeel(
            profiel(
                A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.Afwijkend("bewijs"),
                A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(3, "bewijs")
            ),
            risicoscoreCalculator
        )

        assertThat(beoordeling.bijdragendeKenmerken.map { it.kenmerk }).containsExactly(
            A4_AANTAL_VERSCHILLENDE_DOMEINEN,
            A1_FROM_WIJKT_AF_VAN_REPLY_TO
        )
    }

    @Test
    fun `when beoordeeld then the beslissingsdrempel of the risicomodel predicts the emailAard`() {
        val strengRisicomodel = RisicomodelTestBuilder().with(beslissingsdrempel = Beslissingsdrempel(0.8)).build()
        risicoscoreCalculator.scoreToReturn(Risicoscore(0.6))

        val beoordeling = strengRisicomodel.beoordeel(profiel(), risicoscoreCalculator)

        assertThat(beoordeling.voorspeldeAard).isEqualTo(EmailAard.LEGITIEM)
    }

    private fun profiel(vararg resultaten: Pair<DetectiekenmerkId, ExtractieResult>) =
        DetectiekenmerkId.entries.associateWith { ExtractieResult.NietBepaalbaar } + resultaten
}
