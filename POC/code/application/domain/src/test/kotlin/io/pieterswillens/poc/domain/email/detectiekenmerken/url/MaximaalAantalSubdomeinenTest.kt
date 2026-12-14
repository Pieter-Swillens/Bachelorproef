package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.testdoubles.email.MockRegistreerbaarDomeinService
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

@DisplayName("Given an extractor to determine the maximum number of subdomains")
class MaximaalAantalSubdomeinenTest {

    private val extractor = MaximaalAantalSubdomeinen(MockRegistreerbaarDomeinService())

    @Test
    fun `then the extractor identifies itself as C3`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.C3_MAXIMAAL_AANTAL_SUBDOMEINEN)
    }

    @ParameterizedTest
    @ArgumentsSource(SubdomainCounts::class)
    fun `then the labels before the registrable domain are counted, except a leading www`(url: String, aantal: Int) {
        assertThat((evaluate(url) as ExtractieResult.Gemeten).waarde).isEqualTo(aantal)
    }

    @Test
    fun `then the URL with the most subdomains is measured`() {
        val result = evaluate(
            "https://a.example.com",
            "https://c.b.a.example.com",
            "https://example.com"
        ) as ExtractieResult.Gemeten

        assertThat(result.waarde).isEqualTo(3)
    }

    @Test
    fun `then the result cannot be determined without URLs`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(UrlsWithoutDomain::class)
    fun `then the result cannot be determined when no URL has a registrable domain`(url: String) {
        assertThat(evaluate(url)).isEqualTo(ExtractieResult.NietBepaalbaar)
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

    class SubdomainCounts : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://example.com", 0),
            Arguments.of("https://www.example.com", 0),
            Arguments.of("https://WWW.example.com", 0),
            Arguments.of("https://login.example.com", 1),
            Arguments.of("https://www.login.example.com", 1),
            Arguments.of("https://login.www.example.com", 2),
            Arguments.of("https://b.a.example.com:8080/x.y.z?q=a.b", 2),
            Arguments.of("https://a.b.c@login.example.com./pad", 1),
            Arguments.of("https://login.example.com\\@a.b.c.evil.com", 1),
            Arguments.of("https://login.example.com?next=a.b.c.d", 1)
        )
    }

    class UrlsWithoutDomain : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("http://203.0.113.5/login"),
            Arguments.of("http://[2001:db8::1]/login"),
            Arguments.of("http://localhost/login"),
            Arguments.of("http://@/login")
        )
    }

    class Explanations : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(
                "https://example.com",
                "Geen enkele link in de email heeft extra delen vóór de domeinnaam."
            ),
            Arguments.of(
                "https://login.example.com",
                "Een link in de email heeft 1 extra deel vóór de domeinnaam."
            ),
            Arguments.of(
                "https://b.a.example.com",
                "Een link in de email heeft 2 extra delen vóór de domeinnaam."
            )
        )
    }
}
