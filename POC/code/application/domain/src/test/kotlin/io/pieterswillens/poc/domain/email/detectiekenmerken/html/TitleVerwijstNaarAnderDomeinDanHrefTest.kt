package io.pieterswillens.poc.domain.email.detectiekenmerken.html

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.testdoubles.email.MockRegistreerbaarDomeinService
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.Hyperlink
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

@DisplayName("Given an extractor to determine whether the title of a link shows another domain than its href")
class TitleVerwijstNaarAnderDomeinDanHrefTest {

    private val extractor = TitleVerwijstNaarAnderDomeinDanHref(MockRegistreerbaarDomeinService())

    @Test
    fun `then the extractor identifies itself as D3`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.D3_TITLE_VERWIJST_NAAR_ANDER_DOMEIN_DAN_HREF)
    }

    @ParameterizedTest
    @ArgumentsSource(TitelsDieBijDeBestemmingPassen::class)
    fun `then a title that fits the destination is niet afwijkend`(titel: String?, bestemming: String) {
        assertThat(evaluate(titel to bestemming)).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @ParameterizedTest
    @ArgumentsSource(TitelsMetEenAnderWebadres::class)
    fun `then a title that shows another web address is afwijkend`(titel: String, bestemming: String) {
        assertThat(evaluate(titel to bestemming)).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then the visible text of the link plays no role`() {
        val snapshot = EmailSnapshotTestBuilder()
            .with(hyperlinks = listOf(Hyperlink(Url.from("https://phishing.com"), "www.paypal.com", "https://phishing.com/uitleg")))
            .build()

        assertThat(extractor.evaluate(Email.fromSnapshot(snapshot))).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then a link without title does not hide a deviating link`() {
        val result = evaluate(
            null to "https://example.com",
            "https://www.paypal.com" to "https://phishing.com"
        )

        assertThat(result).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then one deviating link is enough to be afwijkend`() {
        val result = evaluate(
            "www.example.com" to "https://example.com",
            "www.paypal.com" to "https://phishing.com",
            "example.org" to "https://example.org/pad"
        )

        assertThat(result).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then every web address in the title has to belong to the destination`() {
        assertThat(evaluate("example.com of phishing.com" to "https://example.com"))
            .isInstanceOf(ExtractieResult.Afwijkend::class.java)
        assertThat(evaluate("example.com of www.example.com/contact" to "https://example.com"))
            .isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then the result cannot be determined without links`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined when no link has a host`() {
        assertThat(evaluate("https://www.paypal.com" to "http://@/pad")).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(Explanations::class)
    fun `then the bewijs explains in everyday language why the tooltip is deceiving`(
        titel: String,
        bestemming: String,
        bewijs: String
    ) {
        assertThat(evaluate(titel to bestemming)).isEqualTo(ExtractieResult.Afwijkend(bewijs))
    }

    @Test
    fun `then the bewijs is about the first deviating link`() {
        val result = evaluate(
            "example.com" to "https://example.com",
            "www.eerste.com" to "https://phishing.com",
            "www.tweede.com" to "https://malware.com"
        ) as ExtractieResult.Afwijkend

        assertThat(result.bewijs).contains("eerste.com", "phishing.com").doesNotContain("tweede").doesNotContain("malware")
    }

    private fun evaluate(vararg links: Pair<String?, String>): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(hyperlinks = links.map { (titel, bestemming) -> Hyperlink(Url.from(bestemming), "Klik hier", titel) })
            .build()

        return extractor.evaluate(Email.fromSnapshot(snapshot))
    }

    class TitelsDieBijDeBestemmingPassen : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(null, "https://paypal.com"),
            Arguments.of("", "https://paypal.com"),
            Arguments.of("   ", "https://paypal.com"),
            Arguments.of("Open uw account", "https://paypal.com"),
            Arguments.of("https://www.paypal.com/uitleg", "https://paypal.com/login"),
            Arguments.of("paypal.com", "https://www.paypal.com"),
            Arguments.of("login.paypal.com", "https://paypal.com"),
            Arguments.of("PAYPAL.COM", "https://paypal.com"),
            Arguments.of("Ga naar paypal.com om in te loggen", "https://paypal.com"),
            Arguments.of("(www.paypal.com)", "https://paypal.com"),
            Arguments.of("http://203.0.113.5/login", "http://203.0.113.5/start"),
            Arguments.of("bücher.de", "https://xn--bcher-kva.de"),
            Arguments.of("Versie v1.2", "https://paypal.com")
        )
    }

    class TitelsMetEenAnderWebadres : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://www.paypal.com", "https://phishing.com/login"),
            Arguments.of("www.paypal.com", "https://phishing.com"),
            Arguments.of("paypal.com", "https://phishing.com"),
            Arguments.of("Ga naar www.paypal.com", "https://phishing.com"),
            Arguments.of("https://paypal.com", "https://paypal.com.phishing.com"),
            Arguments.of("https://paypal.com", "http://203.0.113.5"),
            Arguments.of("http://203.0.113.5", "https://paypal.com"),
            Arguments.of("http://203.0.113.5", "http://203.0.113.6"),
            Arguments.of("example.com of phishing.com", "https://example.com")
        )
    }

    class Explanations : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(
                "www.paypal.com",
                "https://phishing.com/login",
                "Een link in de email toont bij het aanwijzen met de muis het webadres www.paypal.com, " +
                    "maar gaat naar phishing.com."
            ),
            Arguments.of(
                "Ga naar https://www.paypal.com/signin",
                "http://203.0.113.5/signin",
                "Een link in de email toont bij het aanwijzen met de muis het webadres www.paypal.com, " +
                    "maar gaat naar 203.0.113.5."
            )
        )
    }
}
