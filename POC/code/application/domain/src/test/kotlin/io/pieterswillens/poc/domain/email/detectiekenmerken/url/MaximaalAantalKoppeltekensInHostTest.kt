package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.Url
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

@DisplayName("Given an extractor to determine the maximum number of hyphens in the host")
class MaximaalAantalKoppeltekensInHostTest {

    private val extractor = MaximaalAantalKoppeltekensInHost

    @Test
    fun `then the extractor identifies itself as C5`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.C5_MAXIMAAL_AANTAL_KOPPELTEKENS_IN_HOST)
    }

    @ParameterizedTest
    @ArgumentsSource(HyphenCounts::class)
    fun `then only the hyphens in the host are counted`(url: String, aantal: Int) {
        assertThat((evaluate(url) as ExtractieResult.Gemeten).waarde).isEqualTo(aantal)
    }

    @Test
    fun `then the host with the most hyphens is measured`() {
        val result = evaluate(
            "https://example.com",
            "https://a-b-c-d.example.com",
            "https://a-b.example.com"
        ) as ExtractieResult.Gemeten

        assertThat(result.waarde).isEqualTo(3)
    }

    @Test
    fun `then the result cannot be determined without URLs`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined when no URL has a host`() {
        assertThat(evaluate("http://@/a-b-c")).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(Explanations::class)
    fun `then the bewijs explains the measurement in everyday language`(url: String, bewijs: String) {
        assertThat((evaluate(url) as ExtractieResult.Gemeten).bewijs).isEqualTo(bewijs)
    }

    private fun evaluate(vararg urls: String): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(urls = urls.map { Url.from(it) })
            .build()

        return extractor.evaluate(Email.fromSnapshot(snapshot))
    }

    class HyphenCounts : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://example.com", 0),
            Arguments.of("https://mijn-bank.be", 1),
            Arguments.of("https://secure-mijn-bank-login.be", 3),
            Arguments.of("https://mijn-bank.secure-login.be", 2),
            Arguments.of("https://mijn-bank.be./pad", 1),
            Arguments.of("https://jan-peeters@mijn-bank.be:8080/een-pad?a-b=c-d#e-f", 1),
            Arguments.of("https://example.com/a-b-c", 0),
            Arguments.of("http://203.0.113.5/login-nu", 0),
            Arguments.of("https://xn--d1acpjx3f.com", 0), // яндекс.com
            Arguments.of("https://xn--bcher-shop-9db.example", 1) // bücher-shop.example
        )
    }

    class Explanations : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(
                "https://example.com",
                "Geen enkele link in de email heeft een koppelteken in de naam van de website."
            ),
            Arguments.of(
                "https://mijn-bank.be",
                "Een link in de email heeft 1 koppelteken in de naam van de website."
            ),
            Arguments.of(
                "https://mijn-bank-login.be",
                "Een link in de email heeft 2 koppeltekens in de naam van de website."
            )
        )
    }
}
