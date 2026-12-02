package io.pieterswillens.poc.domain.risicomodel

import io.pieterswillens.poc.vocabulary.EmailAard
import io.pieterswillens.poc.vocabulary.risicomodel.Risicoscore
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.util.stream.Stream

@DisplayName("Given a risicobeoordeling")
class RisicobeoordelingTest {

    @ParameterizedTest
    @ArgumentsSource(TestParams::class)
    fun `when the risicoscore is compared with the beslissingsdrempel then the emailAard is predicted`(
        score: Double,
        verwachteAard: EmailAard
    ) {
        val beoordeling = Risicobeoordeling(score = Risicoscore(score), bijdragendeKenmerken = emptyList())

        assertThat(beoordeling.voorspeldeAard).isEqualTo(verwachteAard)
    }

    class TestParams: ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of("0.0", EmailAard.LEGITIEM),
                Arguments.of("0.49", EmailAard.LEGITIEM),
                Arguments.of("0.5", EmailAard.PHISHING),
                Arguments.of("0.99", EmailAard.PHISHING),
                Arguments.of("1.0", EmailAard.PHISHING)

            )
        }
    }
}
