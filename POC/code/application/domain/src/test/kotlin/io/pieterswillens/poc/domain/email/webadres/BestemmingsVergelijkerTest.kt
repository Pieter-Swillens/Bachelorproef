package io.pieterswillens.poc.domain.email.webadres

import io.pieterswillens.poc.testdoubles.email.MockRegistreerbaarDomeinService
import io.pieterswillens.poc.vocabulary.Url
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.util.stream.Stream

@DisplayName("Given a comparer of the destinations two domain names point to")
class BestemmingsVergelijkerTest {

    private val vergelijker = BestemmingsVergelijker(MockRegistreerbaarDomeinService())

    @ParameterizedTest
    @ArgumentsSource(DomeinnamenMetDezelfdeBestemming::class)
    fun `then domain names with the same registrable domain point to the same destination`(eerste: String, tweede: String) {
        assertThat(vergelijker.wijzenNaarDezelfdeBestemming(domeinnaam(eerste), domeinnaam(tweede))).isTrue()
    }

    @ParameterizedTest
    @ArgumentsSource(DomeinnamenMetEenAndereBestemming::class)
    fun `then domain names with another registrable domain point to another destination`(eerste: String, tweede: String) {
        assertThat(vergelijker.wijzenNaarDezelfdeBestemming(domeinnaam(eerste), domeinnaam(tweede))).isFalse()
    }

    private fun domeinnaam(host: String) = Url.from("https://$host").domeinnaam!!

    class DomeinnamenMetDezelfdeBestemming : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("paypal.com", "paypal.com"),
            Arguments.of("www.paypal.com", "paypal.com"),
            Arguments.of("login.paypal.com", "www.paypal.com"),
            Arguments.of("PAYPAL.COM", "paypal.com"),
            Arguments.of("203.0.113.5", "203.0.113.5"),
            Arguments.of("bücher.de", "xn--bcher-kva.de")
        )
    }

    class DomeinnamenMetEenAndereBestemming : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("paypal.com", "phishing.com"),
            Arguments.of("paypal.com", "paypal.com.phishing.com"),
            Arguments.of("paypal.com", "203.0.113.5"),
            Arguments.of("203.0.113.5", "203.0.113.6"),
            Arguments.of("paypal.com", "paypal.nl")
        )
    }
}
