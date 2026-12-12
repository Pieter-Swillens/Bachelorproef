package io.pieterswillens.poc.tribuo.adapter

import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieFitter
import io.pieterswillens.poc.domain.risicomodel.standaardisatie.StandardisatieParameter
import io.pieterswillens.poc.testdoubles.email.KenmerkenprofielTestBuilder
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("Given a fitter to determine the values to standardise a dataset")
class StandardisatieFitterTest {

    @Nested
    internal inner class  `when fitting for Afwijkend and NietAfwijkend results` {
        private val detectiekenmerkId = DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO

        private val dataset: MutableList<Map<DetectiekenmerkId, ExtractieResult>> = mutableListOf(
            mapOf(detectiekenmerkId to ExtractieResult.NietAfwijkend),
            mapOf(detectiekenmerkId to ExtractieResult.NietAfwijkend),
            mapOf(detectiekenmerkId to ExtractieResult.NietAfwijkend),
            mapOf(detectiekenmerkId to ExtractieResult.Afwijkend("irrelevant")),
            mapOf(detectiekenmerkId to ExtractieResult.Afwijkend("irrelevant")),
            mapOf(detectiekenmerkId to ExtractieResult.Afwijkend("irrelevant")),
            mapOf(detectiekenmerkId to ExtractieResult.Afwijkend("irrelevant")),
        )

        @Test
        fun `then it should correctly calculate gemiddelde and spreiding`() {
            assert(StandardisatieFitter.fit(dataset))
        }

        @Test
        fun `then NietBepaalbaar result should be ignored in the calculation`() {
            dataset.add(mapOf(detectiekenmerkId to ExtractieResult.NietBepaalbaar))

            assert(StandardisatieFitter.fit(dataset))
        }

        @Test
        fun `then result of another id should be ignored in the calculation`() {
            val anotherDetectiekenmerkId = DetectiekenmerkId.A3_REPLY_TO_AF_VAN_RETURN_PATH
            dataset.add(mapOf(anotherDetectiekenmerkId to ExtractieResult.NietBepaalbaar))

            assert(StandardisatieFitter.fit(dataset))
        }

        private fun assert(actualResult: Map<DetectiekenmerkId, StandardisatieParameter>) {
            assertThat(actualResult).anySatisfy { id, parameter ->
                assertThat(id).isEqualTo(detectiekenmerkId)
                assertThat(parameter.gemiddelde).isCloseTo(0.571, within(0.001))
                assertThat(parameter.standaardafwijking).isCloseTo(0.495, within(0.001))
            }
        }
    }

    @Nested
    internal inner class `when fitting for Gemeten results`{
        private val detectiekenmerkId = DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN

        private val dataset: MutableList<Map<DetectiekenmerkId, ExtractieResult>> = mutableListOf(
            mapOf(detectiekenmerkId to ExtractieResult.Gemeten(2, "bewijs")),
            mapOf(detectiekenmerkId to ExtractieResult.Gemeten(4, "bewijs")),
            mapOf(detectiekenmerkId to ExtractieResult.Gemeten(6, "bewijs"))
        )

        @Test
        fun `then it should correctly calculate gemiddelde and spreiding`() {
            assert(StandardisatieFitter.fit(dataset))
        }

        @Test
        fun `then NietBepaalbaar result should be ignored in the calculation`() {
            dataset.add(mapOf(detectiekenmerkId to ExtractieResult.NietBepaalbaar))

            assert(StandardisatieFitter.fit(dataset))
        }

        @Test
        fun `then result of another id should be ignored in the calculation`() {
            val anotherDetectiekenmerkId = DetectiekenmerkId.A1_FROM_WIJKT_AF_VAN_REPLY_TO
            dataset.add(mapOf(anotherDetectiekenmerkId to ExtractieResult.NietBepaalbaar))

            assert(StandardisatieFitter.fit(dataset))
        }

        private fun assert(actualResult: Map<DetectiekenmerkId, StandardisatieParameter>) {
            assertThat(actualResult).anySatisfy { id, parameter ->
                assertThat(id).isEqualTo(detectiekenmerkId)
                assertThat(parameter.gemiddelde).isEqualTo(4.0)
                assertThat(parameter.standaardafwijking).isCloseTo(1.633, within(0.001))
            }
        }
    }

    @Nested
    internal inner class `when fitting a constant feature`{
        private val detectiekenmerkId = DetectiekenmerkId.A4_AANTAL_VERSCHILLENDE_DOMEINEN
        private val dataset: MutableList<Map<DetectiekenmerkId, ExtractieResult>> = mutableListOf(
            mapOf(detectiekenmerkId to ExtractieResult.Gemeten(2, "bewijs")),
            mapOf(detectiekenmerkId to ExtractieResult.Gemeten(2, "bewijs")),
            mapOf(detectiekenmerkId to ExtractieResult.Gemeten(2, "bewijs"))
        )

        @Test
        fun `then standaardafwijking is set to 1 to prevent division by 0 while calculating the z score`() {
            val actualResult = StandardisatieFitter.fit(dataset)

            assertThat(actualResult).anySatisfy { id, parameter ->
                assertThat(id).isEqualTo(detectiekenmerkId)
                assertThat(parameter.gemiddelde).isEqualTo(2.0)
                assertThat(parameter.standaardafwijking).isEqualTo(1.0)
            }
        }
    }

    @Nested
    internal inner class `when fitting the trainingdata`{
        @Test
        fun `then the result contains StandardisationMetric for each known DetectiekenmerkId`() {
            val actualResult = StandardisatieFitter.fit(listOf(KenmerkenprofielTestBuilder.build()))

            assertThat(actualResult.keys)
                .containsExactlyInAnyOrderElementsOf(DetectiekenmerkId.entries)
        }
    }
}