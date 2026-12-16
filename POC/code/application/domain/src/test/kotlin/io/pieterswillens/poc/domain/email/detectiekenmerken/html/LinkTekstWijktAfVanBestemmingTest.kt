package io.pieterswillens.poc.domain.email.detectiekenmerken.html

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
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

@DisplayName("Given an extractor to determine whether the visible text of a link differs from its destination")
class LinkTekstWijktAfVanBestemmingTest {

    private val extractor = LinkTekstWijktAfVanBestemming(MockRegistreerbaarDomeinService())

    @Test
    fun `then the extractor identifies itself as D1`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.D1_LINKTEKST_WIJKT_AF_VAN_BESTEMMING)
    }

    @ParameterizedTest
    @ArgumentsSource(TekstDieDeBestemmingToont::class)
    fun `then a text that shows the destination is niet afwijkend`(tekst: String, bestemming: String) {
        assertThat(evaluate(tekst to bestemming)).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @ParameterizedTest
    @ArgumentsSource(TekstDieEenAnderWebadresToont::class)
    fun `then a text that shows another web address is afwijkend`(tekst: String, bestemming: String) {
        assertThat(evaluate(tekst to bestemming)).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @ParameterizedTest
    @ArgumentsSource(TekstZonderWebadres::class)
    fun `then a text without a web address hides the destination and is afwijkend`(tekst: String) {
        assertThat(evaluate(tekst to "https://paypal.com/login")).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @ParameterizedTest
    @ArgumentsSource(TekstZonderZichtbareTekens::class)
    fun `then a link without visible text is left out`(tekst: String) {
        assertThat(evaluate(tekst to "https://phishing.com")).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then a link without visible text does not hide a deviating link`() {
        val result = evaluate(
            "" to "https://example.com",
            "Klik hier" to "https://phishing.com"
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
    fun `then every web address in the text has to belong to the destination`() {
        assertThat(evaluate("example.com of phishing.com" to "https://example.com"))
            .isInstanceOf(ExtractieResult.Afwijkend::class.java)
        assertThat(evaluate("example.com of www.example.com/contact" to "https://example.com"))
            .isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then words that look like a domain but are not a registrable domain are not web addresses`() {
        val zonderPdfAlsSuffix = object : RegistreerbaarDomeinService by MockRegistreerbaarDomeinService() {
            override fun bepaalRegistreerbaarDomein(domeinnaam: Url.Domeinnaam) =
                if (domeinnaam.value.endsWith(".pdf")) {
                    BepaalRegistreerbaarDomeinResponse.Ongeldig
                } else {
                    MockRegistreerbaarDomeinService().bepaalRegistreerbaarDomein(domeinnaam)
                }
        }
        val snapshot = EmailSnapshotTestBuilder()
            .with(hyperlinks = listOf(link("Download bestand.pdf (v1.2) van example.com", "https://www.example.com")))
            .build()

        val result = LinkTekstWijktAfVanBestemming(zonderPdfAlsSuffix).evaluate(Email.fromSnapshot(snapshot))

        assertThat(result).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then the result cannot be determined without links`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined when no link has a host`() {
        assertThat(evaluate("Klik hier" to "http://@/pad")).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(Explanations::class)
    fun `then the bewijs explains in everyday language why the link is deceiving`(
        tekst: String,
        bestemming: String,
        bewijs: String
    ) {
        assertThat(evaluate(tekst to bestemming)).isEqualTo(ExtractieResult.Afwijkend(bewijs))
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

    @Test
    fun `then a long text is shortened at a word boundary in the bewijs`() {
        val langeTekst = "Klik hier om uw account direct te bevestigen en te voorkomen dat deze wordt geblokkeerd"

        val result = evaluate(langeTekst to "https://phishing.com") as ExtractieResult.Afwijkend

        assertThat(result.bewijs)
            .contains("\"Klik hier om uw account direct te bevestigen en te…\"")
            .doesNotContain("voorkome")
    }

    private fun link(tekst: String, bestemming: String) = Hyperlink(Url.from(bestemming), tekst, titel = null)

    private fun evaluate(vararg links: Pair<String, String>): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(hyperlinks = links.map { (tekst, bestemming) -> link(tekst, bestemming) })
            .build()

        return extractor.evaluate(Email.fromSnapshot(snapshot))
    }

    class TekstDieDeBestemmingToont : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("www.paypal.com", "https://www.paypal.com/signin"),
            Arguments.of("paypal.com", "https://www.paypal.com"),
            Arguments.of("https://www.paypal.com", "https://paypal.com/login"),
            Arguments.of("login.paypal.com", "https://paypal.com"),
            Arguments.of("PAYPAL.COM", "https://paypal.com"),
            Arguments.of("paypal.com", "HTTPS://PAYPAL.COM"),
            Arguments.of("Log in op paypal.com om verder te gaan", "https://paypal.com/login"),
            Arguments.of("(paypal.com)", "https://paypal.com"),
            Arguments.of("Ga naar www.paypal.com.", "https://paypal.com"),
            Arguments.of("https://www.paypal.com/signin?x=1.", "https://paypal.com"),
            Arguments.of("paypal.com:8080/pad", "https://paypal.com"),
            Arguments.of("Bekijk uw factuur op\u00A0paypal.com", "https://paypal.com"),
            Arguments.of("http://203.0.113.5/login", "http://203.0.113.5"),
            Arguments.of("bücher.de", "https://xn--bcher-kva.de"),
            Arguments.of("https://xn--bcher-kva.de", "https://bücher.de")
        )
    }

    class TekstDieEenAnderWebadresToont : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("www.paypal.com", "https://phishing.com/login"),
            Arguments.of("https://www.paypal.com", "https://paypal.com.phishing.com"),
            Arguments.of("paypal.com", "https://phishing.com"),
            Arguments.of("Log in op paypal.com", "https://phishing.com"),
            Arguments.of("paypal.com", "http://203.0.113.5"),
            Arguments.of("http://203.0.113.5", "https://paypal.com"),
            Arguments.of("https://paypal.com@phishing.com", "https://paypal.com"),
            Arguments.of("paypal.com", "https://paypal.com.phishing.com")
        )
    }

    class TekstZonderWebadres : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("Klik hier"),
            Arguments.of("Bekijk uw factuur"),
            Arguments.of("Log in"),
            Arguments.of("PayPal"),
            Arguments.of("Versie v1.2"),
            Arguments.of("Mail naar support@paypal.com"),
            Arguments.of("www.")
        )
    }

    class TekstZonderZichtbareTekens : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(""),
            Arguments.of("   "),
            Arguments.of("\u00A0")
        )
    }

    class Explanations : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(
                "Klik hier",
                "https://phishing.com/login",
                "Een link in de email met de tekst \"Klik hier\" laat niet zien waar de link naartoe gaat. " +
                    "De link gaat naar phishing.com."
            ),
            Arguments.of(
                "www.paypal.com",
                "https://phishing.com/login",
                "Een link in de email toont het webadres www.paypal.com, maar gaat naar phishing.com."
            ),
            Arguments.of(
                "Log in op https://www.paypal.com/signin",
                "http://203.0.113.5/signin",
                "Een link in de email toont het webadres www.paypal.com, maar gaat naar 203.0.113.5."
            )
        )
    }
}
