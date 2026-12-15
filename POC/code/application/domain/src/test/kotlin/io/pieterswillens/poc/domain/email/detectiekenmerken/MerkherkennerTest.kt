package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.testdoubles.email.MockMerknaamService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.util.stream.Stream

@DisplayName("Given a recognizer for known brands in a text")
class MerkherkennerTest {

    private val merkherkenner = Merkherkenner(MockMerknaamService("PayPal", "Microsoft Teams", "ING", "bpost"))

    @ParameterizedTest
    @ArgumentsSource(NamedBrands::class)
    fun `then every named brand is returned with its original name`(tekst: String, verwachteMerknamen: List<String>) {
        assertThat(merkherkenner.genoemdeMerken(tekst).values).containsExactlyElementsOf(verwachteMerknamen)
    }

    @Test
    fun `then the brands are keyed by their name without separators`() {
        assertThat(merkherkenner.genoemdeMerken("Microsoft-Teams")).containsOnlyKeys("microsoftteams")
    }

    @Test
    fun `then a name without separators, diacritics or capitals is comparable`() {
        assertThat(merkherkenner.zonderScheidingstekens("Péter-Swillens 42!")).isEqualTo("peterswillens42")
    }

    class NamedBrands : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("Pieter Swillens", emptyList<String>()),
            Arguments.of("PAYPAL", listOf("PayPal")),
            Arguments.of("pay-pal Support", listOf("PayPal")),
            Arguments.of("Microsoft Teams Support", listOf("Microsoft Teams")),
            Arguments.of("microsoft_teams", listOf("Microsoft Teams")),
            Arguments.of("Pàypal", listOf("PayPal")),
            Arguments.of("PayPal via ING", listOf("PayPal", "ING")),
            Arguments.of("pingpong", emptyList<String>())
        )
    }
}
