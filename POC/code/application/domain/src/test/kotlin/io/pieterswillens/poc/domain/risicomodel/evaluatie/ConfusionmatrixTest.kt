package io.pieterswillens.poc.domain.risicomodel.evaluatie

import io.pieterswillens.poc.vocabulary.EmailAard.LEGITIEM
import io.pieterswillens.poc.vocabulary.EmailAard.PHISHING
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given the voorspellingen of a risicomodel")
class ConfusionmatrixTest {

    private val voorspellingen = listOf(
        Voorspelling(werkelijkeAard = PHISHING, voorspeldeAard = PHISHING),
        Voorspelling(werkelijkeAard = PHISHING, voorspeldeAard = PHISHING),
        Voorspelling(werkelijkeAard = PHISHING, voorspeldeAard = PHISHING),
        Voorspelling(werkelijkeAard = PHISHING, voorspeldeAard = LEGITIEM),
        Voorspelling(werkelijkeAard = PHISHING, voorspeldeAard = LEGITIEM),
        Voorspelling(werkelijkeAard = LEGITIEM, voorspeldeAard = PHISHING),
        Voorspelling(werkelijkeAard = LEGITIEM, voorspeldeAard = LEGITIEM),
        Voorspelling(werkelijkeAard = LEGITIEM, voorspeldeAard = LEGITIEM),
        Voorspelling(werkelijkeAard = LEGITIEM, voorspeldeAard = LEGITIEM),
        Voorspelling(werkelijkeAard = LEGITIEM, voorspeldeAard = LEGITIEM),
    )

    @Test
    fun `when the voorspellingen are compared with the werkelijke aard then phishing is the positive class`() {
        val matrix = Confusionmatrix.from(voorspellingen)

        assertThat(matrix.truePositives).isEqualTo(3)
        assertThat(matrix.falsePositives).isEqualTo(1)
        assertThat(matrix.trueNegatives).isEqualTo(4)
        assertThat(matrix.falseNegatives).isEqualTo(2)
    }

    @Test
    fun `when the metrieken are calculated then they are derived from the counts`() {
        val matrix = Confusionmatrix.from(voorspellingen)

        assertThat(matrix.fpr).isCloseTo(0.2, within(0.0001))
        assertThat(matrix.recall).isCloseTo(0.6, within(0.0001))
        assertThat(matrix.precision).isCloseTo(0.75, within(0.0001))
        assertThat(matrix.accuracy).isCloseTo(0.7, within(0.0001))
        assertThat(matrix.f1).isCloseTo(0.6667, within(0.0001))
    }

    @Test
    fun `when there are no legitimate emails then the fpr cannot be determined`() {
        val matrix = Confusionmatrix.from(listOf(Voorspelling(werkelijkeAard = PHISHING, voorspeldeAard = PHISHING)))

        assertThat(matrix.fpr).isNull()
        assertThat(matrix.recall).isEqualTo(1.0)
    }

    @Test
    fun `when there are no voorspellingen then no metriek can be determined`() {
        val matrix = Confusionmatrix.from(emptyList())

        assertThat(listOf(matrix.fpr, matrix.recall, matrix.precision, matrix.accuracy, matrix.f1)).containsOnlyNulls()
    }
}
