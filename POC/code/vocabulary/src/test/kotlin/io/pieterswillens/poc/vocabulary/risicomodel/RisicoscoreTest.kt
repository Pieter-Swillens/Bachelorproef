package io.pieterswillens.poc.vocabulary.risicomodel

import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@DisplayName("Given a risicoscore")
class RisicoscoreTest {

    @ParameterizedTest
    @ValueSource(doubles = [0.0, 0.42, 1.0])
    fun `when the value lies between 0 and 1 then the risicoscore is created`(value: Double) {
        assertThatCode { Risicoscore(value) }.doesNotThrowAnyException()
    }

    @ParameterizedTest
    @ValueSource(doubles = [-0.01, 1.01, Double.NaN])
    fun `when the value lies outside the range 0 to 1 then the risicoscore is not created`(value: Double) {
        assertThatThrownBy { Risicoscore(value) }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
