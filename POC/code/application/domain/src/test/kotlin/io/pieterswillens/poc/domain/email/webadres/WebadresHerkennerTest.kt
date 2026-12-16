package io.pieterswillens.poc.domain.email.webadres

import io.pieterswillens.poc.domain.email.ports.BepaalRegistreerbaarDomeinResponse
import io.pieterswillens.poc.domain.email.ports.RegistreerbaarDomeinService
import io.pieterswillens.poc.testdoubles.email.MockRegistreerbaarDomeinService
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

@DisplayName("Given a recognizer of web addresses in a visible text")
class WebadresHerkennerTest {

    private val herkenner = WebadresHerkenner(MockRegistreerbaarDomeinService())

    @ParameterizedTest
    @ArgumentsSource(TekstenMetWebadres::class)
    fun `then a web address in the text is recognized`(tekst: String, verwachteHost: String) {
        assertThat(herkenner.webadressenIn(tekst)).extracting<String> { it.value }.containsExactly(verwachteHost)
    }

    @ParameterizedTest
    @ArgumentsSource(TekstenZonderWebadres::class)
    fun `then a text without a web address recognizes nothing`(tekst: String) {
        assertThat(herkenner.webadressenIn(tekst)).isEmpty()
    }

    @Test
    fun `then every web address in the text is recognized in order`() {
        val webadressen = herkenner.webadressenIn("Ga naar www.example.com of https://paypal.com/login en mail info@example.org")

        assertThat(webadressen).extracting<String> { it.value }.containsExactly("www.example.com", "paypal.com")
    }

    @Test
    fun `then a word that looks like a domain without being a registrable domain is not a web address`() {
        val zonderPdfAlsSuffix = object : RegistreerbaarDomeinService by MockRegistreerbaarDomeinService() {
            override fun bepaalRegistreerbaarDomein(domeinnaam: Url.Domeinnaam) =
                if (domeinnaam.value.endsWith(".pdf")) {
                    BepaalRegistreerbaarDomeinResponse.Ongeldig
                } else {
                    MockRegistreerbaarDomeinService().bepaalRegistreerbaarDomein(domeinnaam)
                }
        }

        val webadressen = WebadresHerkenner(zonderPdfAlsSuffix).webadressenIn("Download bestand.pdf van example.com")

        assertThat(webadressen).extracting<String> { it.value }.containsExactly("example.com")
    }

    class TekstenMetWebadres : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://www.paypal.com/signin", "www.paypal.com"),
            Arguments.of("HTTP://PAYPAL.COM", "PAYPAL.COM"),
            Arguments.of("www.paypal.com", "www.paypal.com"),
            Arguments.of("paypal.com", "paypal.com"),
            Arguments.of("paypal.com:8080/pad", "paypal.com"),
            Arguments.of("(paypal.com)", "paypal.com"),
            Arguments.of("Ga naar paypal.com.", "paypal.com"),
            Arguments.of("Bekijk op\u00A0paypal.com", "paypal.com"),
            Arguments.of("http://203.0.113.5/login", "203.0.113.5"),
            Arguments.of("https://paypal.com@phishing.com", "phishing.com")
        )
    }

    class TekstenZonderWebadres : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(""),
            Arguments.of("Klik hier"),
            Arguments.of("PayPal"),
            Arguments.of("Versie v1.2"),
            Arguments.of("Mail naar support@paypal.com"),
            Arguments.of("www."),
            Arguments.of("https://")
        )
    }
}
