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

@DisplayName("Given an extractor to check whether the host of a URL is an IP address")
class HostIsEenIpAdresTest {

    private val extractor = HostIsEenIpAdres

    @Test
    fun `then the extractor identifies itself as C10`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.C10_HOST_IS_EEN_IP_ADRES)
    }

    @ParameterizedTest
    @ArgumentsSource(IpAddresses::class)
    fun `then a host that is an IP address is Afwijkend`(url: String) {
        assertThat(evaluate(url)).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @ParameterizedTest
    @ArgumentsSource(NoIpAddresses::class)
    fun `then a host that is no IP address is NietAfwijkend`(url: String) {
        assertThat(evaluate(url)).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then a single URL with an IP address is enough`() {
        val result = evaluate("https://example.com", "http://203.0.113.5/login")

        assertThat(result).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then the result cannot be determined without URLs`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined when no URL has a host`() {
        assertThat(evaluate("http://@/203.0.113.5")).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(Explanations::class)
    fun `then the bewijs explains the deviation in everyday language`(url: String, host: String) {
        assertThat(evaluate(url)).isEqualTo(
            ExtractieResult.Afwijkend("Een link in de email verwijst naar een IP-adres ($host) in plaats van naar de naam van een website.")
        )
    }

    private fun evaluate(vararg urls: String): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(urls = urls.map { Url.from(it) })
            .build()

        return extractor.evaluate(Email.fromSnapshot(snapshot))
    }

    class IpAddresses : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("http://203.0.113.5/login"),
            Arguments.of("https://203.0.113.5:8443"),
            Arguments.of("http://jan:geheim@203.0.113.5"),
            Arguments.of("http://203.0.113.5./login"),
            Arguments.of("http://0xCB.0x0.0x71.0x5"),
            Arguments.of("http://0xCB007105"),
            Arguments.of("http://3405803781"),
            Arguments.of("http://0313.0.0161.05"),
            Arguments.of("http://203.113.5"),
            Arguments.of("http://203.7405"),
            Arguments.of("http://[2001:db8::1]/login"),
            Arguments.of("http://[::1]"),
            Arguments.of("http://[::ffff:203.0.113.5]")
        )
    }

    class NoIpAddresses : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://example.com"),
            Arguments.of("https://203.example.com"),
            Arguments.of("https://example.com/203.0.113.5"),
            Arguments.of("https://203.0.113.5.example.com"),
            Arguments.of("https://203.0.113.5@example.com"),
            Arguments.of("http://localhost"),
            Arguments.of("http://203.0.113.256"),
            Arguments.of("http://1.2.3.4.5"),
            Arguments.of("http://0189.1.1.1"),
            Arguments.of("http://4294967296"),
            Arguments.of("http://0x.example.com"),
            Arguments.of("http://[not-an-address]")
        )
    }

    class Explanations : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("http://203.0.113.5/login", "203.0.113.5"),
            Arguments.of("http://3405803781", "3405803781"),
            Arguments.of("http://[2001:db8::1]/login", "[2001:db8::1]")
        )
    }
}
