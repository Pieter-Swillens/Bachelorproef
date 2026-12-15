package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.testdoubles.email.MockMerknaamService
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

@DisplayName("Given an extractor to check whether a brand is named in a URL outside its registrable domain")
class MerknaamInUrlBuitenRegistreerbaarDomeinTest {

    private val extractor = MerknaamInUrlBuitenRegistreerbaarDomein(
        registreerbaarDomeinService = MockRegistreerbaarDomeinService(),
        merknaamService = MockMerknaamService("PayPal", "Amazon", "Microsoft Teams", "bpost")
    )

    @Test
    fun `then the extractor identifies itself as C8`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.C8_MERKNAAM_IN_URL_BUITEN_REGISTREERBAAR_DOMEIN)
    }

    @ParameterizedTest
    @ArgumentsSource(BrandOutsideRegistrableDomain::class)
    fun `then a brand in the subdomains, path or userinfo of another domain is Afwijkend`(url: String) {
        assertThat(evaluate(url)).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @ParameterizedTest
    @ArgumentsSource(NoBrandOutsideRegistrableDomain::class)
    fun `then a URL without a brand outside its registrable domain is NietAfwijkend`(url: String) {
        assertThat(evaluate(url)).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then a single deviating URL is enough`() {
        val result = evaluate("https://www.paypal.com", "https://example.com", "https://evil.com/paypal")

        assertThat(result).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then the brand of the registrable domain does not excuse another brand`() {
        val result = evaluate("https://paypal.com/amazon")

        assertThat(result).isInstanceOfSatisfying(ExtractieResult.Afwijkend::class.java) {
            assertThat(it.bewijs).contains("Amazon").doesNotContain("PayPal")
        }
    }

    @Test
    fun `then the result cannot be determined without URLs`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined when no URL has a domain`() {
        assertThat(evaluate("http://@/paypal")).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(Explanations::class)
    fun `then the bewijs explains the deviation in everyday language`(url: String, bewijs: String) {
        assertThat(evaluate(url)).isEqualTo(ExtractieResult.Afwijkend(bewijs))
    }

    private fun evaluate(vararg urls: String): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(urls = urls.map { Url.from(it) })
            .build()

        return extractor.evaluate(Email.fromSnapshot(snapshot))
    }

    class BrandOutsideRegistrableDomain : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://paypal.evil.com"),
            Arguments.of("https://secure-paypal.evil.com"),
            Arguments.of("https://www.paypal.evil.com"),
            Arguments.of("https://evil.com/paypal/login"),
            Arguments.of("https://evil.com/account/PayPal"),
            Arguments.of("https://paypal.com@evil.com"),
            Arguments.of("https://evil.com/microsoft-teams"),
            Arguments.of("http://203.0.113.5/paypal/login"),
            Arguments.of("https://www.paypal.com.evil.com"),
            Arguments.of("https://evil.com/pàypal")
        )
    }

    class NoBrandOutsideRegistrableDomain : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://www.paypal.com"),
            Arguments.of("https://www.paypal.com/paypal/help"),
            Arguments.of("https://support.paypal.com/help"),
            Arguments.of("https://secure-paypal.com/login"),
            Arguments.of("https://paypal.com@paypal.com"),
            Arguments.of("https://evil.com/login"),
            Arguments.of("https://evil.com/?merk=paypal"),
            Arguments.of("https://evil.com/#paypal"),
            Arguments.of("https://paypalevil.com"),
            Arguments.of("https://evil.com/paypalx"),
            Arguments.of("http://203.0.113.5/login"),
            Arguments.of("http://localhost/login")
        )
    }

    class Explanations : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(
                "https://paypal.evil.com/login",
                "Een link in de email noemt het merk PayPal in de naam van de website, het pad of de gebruikersgegevens, maar gaat naar paypal.evil.com."
            ),
            Arguments.of(
                "https://evil.com/paypal/amazon",
                "Een link in de email noemt de merken PayPal, Amazon in de naam van de website, het pad of de gebruikersgegevens, maar gaat naar evil.com."
            )
        )
    }
}
