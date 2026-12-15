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

@DisplayName("Given an extractor to determine whether a URL hides its destination behind an at sign")
class ApenstaartInUrlTest {

    private val extractor = ApenstaartInUrl

    @Test
    fun `then the extractor identifies itself as C6`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.C6_APENSTAART_IN_URL)
    }

    @ParameterizedTest
    @ArgumentsSource(UrlsMetApenstaartVoorDeHost::class)
    fun `then an at sign before the host is afwijkend`(url: String) {
        assertThat(evaluate(url)).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @ParameterizedTest
    @ArgumentsSource(UrlsZonderApenstaartVoorDeHost::class)
    fun `then an url without an at sign before the host is niet afwijkend`(url: String) {
        assertThat(evaluate(url)).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then one url with an at sign before the host is enough to be afwijkend`() {
        val result = evaluate(
            "https://example.com",
            "https://voorbeeldbank.be@phishing.com",
            "https://example.org/pad"
        )

        assertThat(result).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then the result cannot be determined without URLs`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined when no URL has a host`() {
        assertThat(evaluate("http://@/a@b")).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(Explanations::class)
    fun `then the bewijs shows the link and where it really goes`(url: String, bewijs: String) {
        assertThat((evaluate(url) as ExtractieResult.Afwijkend).bewijs).isEqualTo(bewijs)
    }

    @Test
    fun `then the bewijs is about the first url with an at sign before the host`() {
        val result = evaluate(
            "https://example.com",
            "https://eerste@phishing.com",
            "https://tweede@malware.com"
        ) as ExtractieResult.Afwijkend

        assertThat(result.bewijs).contains("eerste@phishing.com").doesNotContain("tweede")
    }

    private fun evaluate(vararg urls: String): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(urls = urls.map { Url.from(it) })
            .build()

        return extractor.evaluate(Email.fromSnapshot(snapshot))
    }

    class UrlsMetApenstaartVoorDeHost : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://voorbeeldbank.be@phishing.com"),
            Arguments.of("https://voorbeeldbank.be@phishing.com/login"),
            Arguments.of("https://voorbeeldbank.be:443@phishing.com"),
            Arguments.of("https://gebruiker:wachtwoord@example.com"),
            Arguments.of("https://eerste@tweede@phishing.com"),
            Arguments.of("HTTPS://voorbeeldbank.be@PHISHING.COM")
        )
    }

    class UrlsZonderApenstaartVoorDeHost : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://example.com"),
            Arguments.of("https://medium.com/@jan"),
            Arguments.of("https://example.com/login?email=jan@example.com"),
            Arguments.of("https://example.com/pad#@fragment"),
            Arguments.of("https://example.com\\@phishing.com"),
            Arguments.of("https://@example.com"),
            Arguments.of("http://203.0.113.5/login")
        )
    }

    class Explanations : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(
                "https://voorbeeldbank.be@phishing.com",
                "Een link in de email bevat een @-teken in de naam van de website (voorbeeldbank.be@phishing.com). " +
                    "Alles vóór het @-teken wordt genegeerd: de link gaat naar phishing.com."
            ),
            Arguments.of(
                "https://voorbeeldbank.be:443@phishing.com/login?a=b",
                "Een link in de email bevat een @-teken in de naam van de website (voorbeeldbank.be:443@phishing.com). " +
                    "Alles vóór het @-teken wordt genegeerd: de link gaat naar phishing.com."
            ),
            Arguments.of(
                "https://eerste@tweede@phishing.com",
                "Een link in de email bevat een @-teken in de naam van de website (eerste@tweede@phishing.com). " +
                    "Alles vóór het @-teken wordt genegeerd: de link gaat naar phishing.com."
            )
        )
    }
}
