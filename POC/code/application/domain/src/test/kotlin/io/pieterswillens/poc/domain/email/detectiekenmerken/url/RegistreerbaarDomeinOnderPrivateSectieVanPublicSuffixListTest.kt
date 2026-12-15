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

@DisplayName("Given an extractor to check whether a registrable domain is under the private section of the Public Suffix List")
class RegistreerbaarDomeinOnderPrivateSectieVanPublicSuffixListTest {

    private val extractor = RegistreerbaarDomeinOnderPrivateSectieVanPublicSuffixList(MockRegistreerbaarDomeinService())

    @Test
    fun `then the extractor identifies itself as C9`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.C9_REGISTREERBAAR_DOMEIN_ONDER_PRIVATE_SECTIE_VAN_PUBLIC_SUFFIX_LIST)
    }

    @ParameterizedTest
    @ArgumentsSource(PrivateSectionUrls::class)
    fun `then a URL to a platform in the private section is Afwijkend`(url: String) {
        assertThat(evaluate(url)).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @ParameterizedTest
    @ArgumentsSource(OrdinaryUrls::class)
    fun `then a URL to an ordinary registrable domain is NietAfwijkend`(url: String) {
        assertThat(evaluate(url)).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then a single URL in the private section is enough`() {
        val result = evaluate("https://example.com", "http://203.0.113.5", "https://jan.github.io")

        assertThat(result).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then URLs without a registrable domain are ignored`() {
        assertThat(evaluate("http://203.0.113.5", "https://example.com")).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then the result cannot be determined without URLs`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(UrlsWithoutRegistrableDomain::class)
    fun `then the result cannot be determined when no URL has a registrable domain`(url: String) {
        assertThat(evaluate(url)).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the bewijs explains the deviation in everyday language`() {
        val result = evaluate("https://www.jan.github.io/pad")

        assertThat(result).isEqualTo(
            ExtractieResult.Afwijkend(
                "Een link in de email gaat naar een website op een platform waar iedereen een eigen website of subdomein kan aanmaken (jan.github.io)."
            )
        )
    }

    private fun evaluate(vararg urls: String): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(urls = urls.map { Url.from(it) })
            .build()

        return extractor.evaluate(Email.fromSnapshot(snapshot))
    }

    class PrivateSectionUrls : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://jan.github.io"),
            Arguments.of("https://login.jan.github.io/pad"),
            Arguments.of("https://jan.blogspot.com"),
            Arguments.of("https://mijn-app.herokuapp.com")
        )
    }

    class OrdinaryUrls : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://example.com"),
            Arguments.of("https://www.example.com/github.io"),
            Arguments.of("https://github.io.example.com"),
            Arguments.of("https://jan@example.com")
        )
    }

    class UrlsWithoutRegistrableDomain : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("http://203.0.113.5/login"),
            Arguments.of("http://localhost"),
            Arguments.of("https://github.io"),
            Arguments.of("http://@/a.github.io")
        )
    }
}
