package io.pieterswillens.poc.domain.risicomodel.evaluatie

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.risicomodel.Beslissingsdrempel
import io.pieterswillens.poc.domain.risicomodel.BijdragendKenmerk
import io.pieterswillens.poc.domain.risicomodel.EvaluatieData
import io.pieterswillens.poc.domain.risicomodel.Risicobeoordeling
import io.pieterswillens.poc.testdoubles.risicomodel.EvaluatieDataTestBuilder
import io.pieterswillens.poc.vocabulary.dataset.Seed
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore
import io.pieterswillens.poc.vocabulary.risicomodel.UitlegTekortkomingReden
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given a check on the uitleg of the risicobeoordelingen")
class UitlegControleTest {

    @Test
    fun `when every contributing kenmerk is afwijkend and refers to bewijs then the uitleg meets the uitgangspunten`() {
        val beoordelingen = mapOf(
            aMail("a.eml") to aBeoordeling(
                A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.Afwijkend("bewijs 1"),
                A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Afwijkend("bewijs 4")
            )
        )

        val controle = UitlegControle.controleer(beoordelingen, Seed.DEFAULT)

        assertThat(controle.gecontroleerdeBijdragen).isEqualTo(2)
        assertThat(controle.tekortkomingen).isEmpty()
        assertThat(controle.voldoetAanUitgangspunten).isTrue()
    }

    @Test
    fun `when no kenmerk contributes then there is nothing to check and the uitleg meets the uitgangspunten`() {
        val controle = UitlegControle.controleer(mapOf(aMail("a.eml") to aBeoordeling()), Seed.DEFAULT)

        assertThat(controle.steekproefGrootte).isEqualTo(1)
        assertThat(controle.gecontroleerdeBijdragen).isEqualTo(0)
        assertThat(controle.voldoetAanUitgangspunten).isTrue()
    }

    @Test
    fun `when a contributing kenmerk is niet afwijkend then it is not established in the email`() {
        val mail = aMail("a.eml")

        val controle = UitlegControle.controleer(
            mapOf(mail to aBeoordeling(A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietAfwijkend)),
            Seed.DEFAULT
        )

        assertThat(controle.tekortkomingen).containsExactly(
            UitlegTekortkoming(mail.emailId, "a.eml", A1_FROM_WIJKT_AF_VAN_REPLY_TO, UitlegTekortkomingReden.KENMERK_NIET_VASTGESTELD)
        )
        assertThat(controle.voldoetAanUitgangspunten).isFalse()
    }

    @Test
    fun `when a contributing kenmerk is niet bepaalbaar then it is not established in the email`() {
        val controle = UitlegControle.controleer(
            mapOf(aMail("a.eml") to aBeoordeling(A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietBepaalbaar)),
            Seed.DEFAULT
        )

        assertThat(controle.tekortkomingen.map { it.reden }).containsExactly(UitlegTekortkomingReden.KENMERK_NIET_VASTGESTELD)
    }

    @Test
    fun `when a contributing kenmerk is gemeten without bewijs then it does not refer to concrete bewijs`() {
        val controle = UitlegControle.controleer(
            mapOf(aMail("a.eml") to aBeoordeling(A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(3, bewijs = ""))),
            Seed.DEFAULT
        )

        assertThat(controle.tekortkomingen.map { it.reden }).containsExactly(UitlegTekortkomingReden.GEEN_CONCREET_BEWIJS)
    }

    @Test
    fun `when a contributing kenmerk is gemeten with bewijs then there is no tekortkoming`() {
        val controle = UitlegControle.controleer(
            mapOf(aMail("a.eml") to aBeoordeling(A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(3, "bewijs"))),
            Seed.DEFAULT
        )

        assertThat(controle.tekortkomingen).isEmpty()
    }

    @Test
    fun `when the evaluatieset is larger than the steekproef then only a steekproef of 50 emails is checked`() {
        val controle = UitlegControle.controleer(beoordelingenMetTekortkoming(aantal = 120), Seed.DEFAULT)

        assertThat(controle.steekproefGrootte).isEqualTo(50)
        assertThat(controle.tekortkomingen).hasSize(50)
    }

    @Test
    fun `when the evaluatieset is smaller than the steekproef then all emails are checked`() {
        val controle = UitlegControle.controleer(beoordelingenMetTekortkoming(aantal = 10), Seed.DEFAULT)

        assertThat(controle.steekproefGrootte).isEqualTo(10)
    }

    @Test
    fun `when the same seed is used then the same steekproef is drawn`() {
        val beoordelingen = beoordelingenMetTekortkoming(aantal = 120)

        val eerste = UitlegControle.controleer(beoordelingen, Seed.DEFAULT)
        val tweede = UitlegControle.controleer(beoordelingen, Seed.DEFAULT)

        assertThat(eerste).isEqualTo(tweede)
    }

    @Test
    fun `when another seed is used then another steekproef is drawn`() {
        val beoordelingen = beoordelingenMetTekortkoming(aantal = 120)

        val eerste = UitlegControle.controleer(beoordelingen, Seed(1))
        val tweede = UitlegControle.controleer(beoordelingen, Seed(2))

        assertThat(eerste).isNotEqualTo(tweede)
    }

    private fun beoordelingenMetTekortkoming(aantal: Int): Map<EvaluatieData, Risicobeoordeling> =
        (1..aantal).associate {
            aMail("email-$it.eml") to aBeoordeling(A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(it, bewijs = ""))
        }

    private fun aMail(bestandsnaam: String) = EvaluatieDataTestBuilder().with(bestandsnaam = bestandsnaam).build()

    private fun aBeoordeling(vararg bijdragen: Pair<DetectiekenmerkId, ExtractieResult>) = Risicobeoordeling(
        score = Risicoscore(0.5),
        bijdragendeKenmerken = bijdragen.map { (kenmerk, resultaat) -> BijdragendKenmerk(kenmerk, bijdrage = 1.0, resultaat = resultaat) },
        beslissingsdrempel = Beslissingsdrempel(0.5)
    )
}
