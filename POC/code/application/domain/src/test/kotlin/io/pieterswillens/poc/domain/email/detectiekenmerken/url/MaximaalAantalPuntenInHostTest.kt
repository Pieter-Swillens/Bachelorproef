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

@DisplayName("Given an extractor to determine the maximum number of dots in the host")
class MaximaalAantalPuntenInHostTest {

    private val extractor = MaximaalAantalPuntenInHost

    @Test
    fun `then the extractor identifies itself as C4`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.C4_MAXIMAAL_AANTAL_PUNTEN_IN_HOST)
    }

    @ParameterizedTest
    @ArgumentsSource(DotCounts::class)
    fun `then only the dots in the host are counted`(url: String, aantal: Int) {
        assertThat((evaluate(url) as ExtractieResult.Gemeten).waarde).isEqualTo(aantal)
    }

    @Test
    fun `then the host with the most dots is measured`() {
        val result = evaluate(
            "https://example.com",
            "https://c.b.a.example.com",
            "https://a.example.com"
        ) as ExtractieResult.Gemeten

        assertThat(result.waarde).isEqualTo(4)
    }

    @Test
    fun `then the result cannot be determined without URLs`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined when no URL has a host`() {
        assertThat(evaluate("http://@/a.b.c")).isEqualTo(ExtractieResult.NietBepaalbaar)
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

    class DotCounts : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("http://localhost/a.b", 0),
            Arguments.of("https://example.com", 1),
            Arguments.of("https://www.example.com", 2),
            Arguments.of("https://example.com./pad", 1),
            Arguments.of("https://jan.peeters@example.com:8080/a.b.c?d=e.f#g.h", 1),
            Arguments.of("http://203.0.113.5/login", 3)
        )
    }

    class Explanations : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(
                "http://localhost",
                "Geen enkele link in de email heeft een punt in de naam van de website."
            ),
            Arguments.of(
                "https://example.com",
                "Een link in de email heeft 1 punt in de naam van de website."
            ),
            Arguments.of(
                "https://www.example.com",
                "Een link in de email heeft 2 punten in de naam van de website."
            )
        )
    }
}
