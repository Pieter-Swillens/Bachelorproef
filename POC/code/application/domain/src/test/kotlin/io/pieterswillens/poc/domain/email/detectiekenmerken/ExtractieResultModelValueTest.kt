package io.pieterswillens.poc.domain.email.detectiekenmerken

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Given an getModelValue operation on ExtractieResult")
class ExtractieResultModelValueTest {

    @Test
    fun `when result is NietAfwijkend then the value modelValue is 0`() {
        val extractieResult = ExtractieResult.NietAfwijkend

        val modelValue = extractieResult.toModelWaarde()

        assertThat(modelValue).isEqualTo(0.0)
    }

    @Test
    fun `when result is Afwijkend then the value modelValue is 1`() {
        val extractieResult = ExtractieResult.Afwijkend("Random bewijs")

        val modelValue = extractieResult.toModelWaarde()

        assertThat(modelValue).isEqualTo(1.0)
    }

    @Test
    fun `when result is NietBepaalbaar then the value modelValue is null`() {
        val extractieResult = ExtractieResult.NietBepaalbaar

        val modelValue = extractieResult.toModelWaarde()

        assertThat(modelValue).isNull()
    }

    @Test
    fun `when result is Gemeten then the value modelValue is gemeten value`() {
        val gemetenWaarde = 11
        val extractieResult = ExtractieResult.Gemeten(gemetenWaarde, "bewijs")

        val modelValue = extractieResult.toModelWaarde()

        assertThat(modelValue).isEqualTo(gemetenWaarde.toDouble())
    }
}