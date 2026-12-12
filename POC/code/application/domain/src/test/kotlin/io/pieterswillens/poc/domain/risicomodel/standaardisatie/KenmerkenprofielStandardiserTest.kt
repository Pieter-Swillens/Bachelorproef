package io.pieterswillens.poc.domain.risicomodel.standaardisatie

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId.*
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given a KenmerkenprofielStandardiser")
class KenmerkenprofielStandardiserTest {

    private val standardisatieMetrieken = mapOf(
        A1_FROM_WIJKT_AF_VAN_REPLY_TO to StandardisatieParameter(gemiddelde = 0.25, standaardafwijking = 0.5),
        A2_FROM_WIJKT_AF_VAN_RETURN_PATH to StandardisatieParameter(gemiddelde = 0.25, standaardafwijking = 0.5),
        A4_AANTAL_VERSCHILLENDE_DOMEINEN to StandardisatieParameter(gemiddelde = 1.0, standaardafwijking = 2.0),
    )

    @Test
    fun `when standardising a kenmerkenprofiel then each modelwaarde is turned into a z-score`() {
        val resultaat = KenmerkenprofielStandardiser.standaardiseer(
            kenmerkenprofiel = mapOf(
                A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.Afwijkend("bewijs"),
                A2_FROM_WIJKT_AF_VAN_RETURN_PATH to ExtractieResult.NietAfwijkend,
                A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(3, "bewijs"),
            ),
            standardisatieMetrieken = standardisatieMetrieken
        )

        assertThat(resultaat.getValue(A1_FROM_WIJKT_AF_VAN_REPLY_TO)).isCloseTo(1.5, within(0.0001))
        assertThat(resultaat.getValue(A2_FROM_WIJKT_AF_VAN_RETURN_PATH)).isCloseTo(-0.5, within(0.0001))
        assertThat(resultaat.getValue(A4_AANTAL_VERSCHILLENDE_DOMEINEN)).isCloseTo(1.0, within(0.0001))
    }

    @Test
    fun `when a kenmerk is niet bepaalbaar then its z-score is zero`() {
        val resultaat = KenmerkenprofielStandardiser.standaardiseer(
            kenmerkenprofiel = mapOf(A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietBepaalbaar),
            standardisatieMetrieken = standardisatieMetrieken
        )

        assertThat(resultaat.getValue(A1_FROM_WIJKT_AF_VAN_REPLY_TO)).isEqualTo(0.0)
    }
}
