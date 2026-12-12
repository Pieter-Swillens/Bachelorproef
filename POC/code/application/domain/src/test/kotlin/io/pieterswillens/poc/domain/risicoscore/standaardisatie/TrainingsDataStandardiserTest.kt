package io.pieterswillens.poc.tribuo.adapter

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.risicomodel.TrainingsData
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieFitter
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.TrainingsDataStanardiser
import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.EmailId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("Given a TrainingsDataStandardiser")
class TrainingsDataStandardiserTest {

    @Nested
    internal inner class `when receiving a set of TrainingsData containing Afwijkende and NietAfwijkende ExtractieResults`{

        val rawData = listOf(
            mapOf(DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietAfwijkend),
            mapOf(DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietAfwijkend),
            mapOf(DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.Afwijkend("irrelevant")),
            mapOf(DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietAfwijkend)
        )
        val standardisationMetrics = StandardisatieFitter.fit(rawData)

        @Test
        fun `then the raw data should be standardized accordingly`() {
            val standardizedData = TrainingsDataStanardiser.standaardiseer(createTrainingsDataset(rawData), standardisationMetrics)
            val actualValues = standardizedData.map {
                it.gestandardiseerdKenmerkenprofiel[DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO]
            }

            assertThat(actualValues)
                .hasSize(4)
                .satisfies({
                    assertThat(it[0]).isCloseTo(-0.577, within(0.001))
                    assertThat(it[1]).isCloseTo(-0.577, within(0.001))
                    assertThat(it[2]).isCloseTo(1.732, within(0.001))
                    assertThat(it[3]).isCloseTo(-0.577, within(0.001))
                })
        }
    }

    @Nested
    internal inner class `when receiving a set of TrainingsData containing Gemeten ExtractieResults`{

        val rawData = listOf(
            mapOf(DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(2, "bewijs")),
            mapOf(DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(4, "bewijs")),
            mapOf(DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(6, "bewijs"))
        )
        val standardisationMetrics = StandardisatieFitter.fit(rawData)

        @Test
        fun `then the raw data should be standardized accordingly`() {
            val standardizedData = TrainingsDataStanardiser.standaardiseer(createTrainingsDataset(rawData), standardisationMetrics)
            val actualValues = standardizedData.map {
                it.gestandardiseerdKenmerkenprofiel[DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN]
            }

            assertThat(actualValues)
                .hasSize(3)
                .satisfies({
                    assertThat(it[0]).isCloseTo(-1.225, within(0.001))
                    assertThat(it[1]).isCloseTo(0.0, within(0.001))
                    assertThat(it[2]).isCloseTo(1.225, within(0.001))
                })
        }
    }

    @Nested
    internal inner class `when receiving a set of TrainingsData containing a NietBepaalbaarKenmerk`{

        val rawData = listOf(
            mapOf(DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(2, "bewijs")),
            mapOf(DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(4, "bewijs")),
            mapOf(DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.Gemeten(6, "bewijs")),
            mapOf(DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN to ExtractieResult.NietBepaalbaar)
        )
        val standardisationMetrics = StandardisatieFitter.fit(rawData)

        @Test
        fun `then the NietBepaalbaar kenmerk should be standardized to baseline 0`() {
            val standardizedData = TrainingsDataStanardiser.standaardiseer(createTrainingsDataset(rawData), standardisationMetrics)
            val actualValues = standardizedData.map {
                it.gestandardiseerdKenmerkenprofiel[DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN]
            }

            assertThat(actualValues)
                .hasSize(4)
                .satisfies({ assertThat(it[3]).isEqualTo(0.0) })
        }
    }

    @Nested
    internal inner class `when receiving a set of where the ExtractieResult of a kenmerk are the same`{

        val rawData = listOf(
            mapOf(DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietAfwijkend),
            mapOf(DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietAfwijkend),
            mapOf(DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietAfwijkend),
            mapOf(DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO to ExtractieResult.NietAfwijkend)
        )
        val standardisationMetrics = StandardisatieFitter.fit(rawData)

        @Test
        fun `then the kenmerken should be standardized to baseline 0`() {
            val standardizedData = TrainingsDataStanardiser.standaardiseer(createTrainingsDataset(rawData), standardisationMetrics)
            val actualValues = standardizedData.map {
                it.gestandardiseerdKenmerkenprofiel[DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO]
            }

            assertThat(actualValues)
                .hasSize(4)
                .satisfies({
                    assertThat(it[0]).isEqualTo(0.0)
                    assertThat(it[1]).isEqualTo(0.0)
                    assertThat(it[2]).isEqualTo(0.0)
                    assertThat(it[3]).isEqualTo(0.0)
                })
        }
    }

    private fun createTrainingsDataset(
        kenmerkprofielen: List<Map<DetectiekenmerkId, ExtractieResult>>
    ) = kenmerkprofielen.map {
        TrainingsData(
            emailId = EmailId.createNew(),
            emailAard = EmailAard.entries.random(),
            kenmerkenprofiel = it
        )
    }.toSet()
}
