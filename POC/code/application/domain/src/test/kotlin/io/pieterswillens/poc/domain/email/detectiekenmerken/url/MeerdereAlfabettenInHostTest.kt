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

@DisplayName("Given an extractor to check whether the host of a URL uses multiple alfabetten")
class MeerdereAlfabettenInHostTest {

    private val extractor = MeerdereAlfabettenInHost

    @Test
    fun `then the extractor identifies itself as C11`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.C11_MEERDERE_ALFABETTEN_IN_HOST)
    }

    @ParameterizedTest
    @ArgumentsSource(MixedAlfabetten::class)
    fun `then a host with characters from multiple alfabetten is Afwijkend`(url: String) {
        assertThat(evaluate(url)).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @ParameterizedTest
    @ArgumentsSource(SingleAlfabet::class)
    fun `then a host with characters from a single alfabet is NietAfwijkend`(url: String) {
        assertThat(evaluate(url)).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then only the host is taken into account`() {
        assertThat(evaluate("https://example.com/p\u0430ypal?q=\u043F\u0440\u0438\u0432\u0435\u0442"))
            .isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then a single URL with a mixed host is enough`() {
        assertThat(evaluate("https://example.com", "https://p\u0430ypal.com"))
            .isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then the result cannot be determined without URLs`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(HostsWithoutLetters::class)
    fun `then the result cannot be determined when no host contains letters`(url: String) {
        assertThat(evaluate(url)).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then hosts without letters do not prevent a result for the other hosts`() {
        assertThat(evaluate("http://203.0.113.5", "https://example.com")).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then the bewijs names the host and the alfabetten`() {
        assertThat(evaluate("https://p\u0430ypal.com/login")).isEqualTo(
            ExtractieResult.Afwijkend("De naam van de website in een link (p\u0430ypal.com) gebruikt tekens uit 2 verschillende alfabetten: Latin, Cyrillic.")
        )
    }

    private fun evaluate(vararg urls: String): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(urls = urls.map { Url.from(it) })
            .build()

        return extractor.evaluate(Email.fromSnapshot(snapshot))
    }

    class MixedAlfabetten : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://p\u0430ypal.com"),
            Arguments.of("https://g\u03BF\u03BFgle.com/login"),
            Arguments.of("https://login.p\u0430ypal.example"),
            Arguments.of("https://xn--pypal-4ve.com"),
            Arguments.of("https://XN--PYPAL-4VE.COM"),
            Arguments.of("https://jan@p\u0430ypal.com:8080")
        )
    }

    class SingleAlfabet : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://student.hogent.be"),
            Arguments.of("https://mijn-bank24.be"),
            Arguments.of("https://café-zürich.ch"),
            Arguments.of("https://почта.рф"),
            Arguments.of("https://xn--80a1acny.xn--p1ai")
        )
    }

    class HostsWithoutLetters : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("http://203.0.113.5/login"),
            Arguments.of("http://@/p\u0430ypal")
        )
    }
}
