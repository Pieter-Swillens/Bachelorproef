package io.pieterswillens.poc.domain.email.detectiekenmerken.url

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.testdoubles.email.MockVerdachteWoordenService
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

@DisplayName("Given an extractor to determine the maximum number of suspicious words in a URL")
class MaximaalAantalVerdachteWoordenInUrlTest {

    private val verdachteWoordenService = MockVerdachteWoordenService("login", "secure", "update", "wachtwoord", "app")
    private val extractor = MaximaalAantalVerdachteWoordenInUrl(verdachteWoordenService)

    @Test
    fun `then the extractor identifies itself as C7`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.C7_MAXIMAAL_AANTAL_VERDACHTE_WOORDEN_IN_URL)
    }

    @ParameterizedTest
    @ArgumentsSource(SuspiciousWordCounts::class)
    fun `then the suspicious words in the user info, host and path are counted`(url: String, aantal: Int) {
        assertThat((evaluate(url) as ExtractieResult.Gemeten).waarde).isEqualTo(aantal)
    }

    @Test
    fun `then the url with the most suspicious words is measured`() {
        val result = evaluate(
            "https://login.example.com",
            "https://secure-login-update.example.com",
            "https://example.com/app"
        ) as ExtractieResult.Gemeten

        assertThat(result.waarde).isEqualTo(3)
    }

    @Test
    fun `then suspicious words spread over different urls are not added up`() {
        val result = evaluate("https://example.com/login", "https://example.com/update") as ExtractieResult.Gemeten

        assertThat(result.waarde).isEqualTo(1)
    }

    @Test
    fun `then the words of the list are matched regardless of their case`() {
        val extractor = MaximaalAantalVerdachteWoordenInUrl(MockVerdachteWoordenService("LogIn"))

        val result = extractor.evaluate(anEmail("https://example.com/login")) as ExtractieResult.Gemeten

        assertThat(result.waarde).isEqualTo(1)
    }

    @Test
    fun `then an empty list of suspicious words finds nothing`() {
        val extractor = MaximaalAantalVerdachteWoordenInUrl(MockVerdachteWoordenService())

        val result = extractor.evaluate(anEmail("https://login.example.com/update")) as ExtractieResult.Gemeten

        assertThat(result.waarde).isEqualTo(0)
    }

    @Test
    fun `then the list of suspicious words is only requested once`() {
        evaluate("https://login.example.com")
        evaluate("https://example.com/update")

        assertThat(verdachteWoordenService.timesCalled).isEqualTo(1)
    }

    @Test
    fun `then the result cannot be determined without URLs`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined when no URL has a host`() {
        assertThat(evaluate("http://@/login")).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(Explanations::class)
    fun `then the bewijs names the suspicious words in everyday language`(url: String, bewijs: String) {
        assertThat((evaluate(url) as ExtractieResult.Gemeten).bewijs).isEqualTo(bewijs)
    }

    @Test
    fun `then the bewijs is about the url with the most suspicious words`() {
        val result = evaluate(
            "https://example.com/login",
            "https://secure-login.example.com",
            "https://example.com/update"
        ) as ExtractieResult.Gemeten

        assertThat(result.bewijs).contains("(secure, login)").doesNotContain("update")
    }

    private fun evaluate(vararg urls: String): ExtractieResult = extractor.evaluate(anEmail(*urls))

    private fun anEmail(vararg urls: String): Email =
        Email.fromSnapshot(EmailSnapshotTestBuilder().with(urls = urls.map { Url.from(it) }).build())

    class SuspiciousWordCounts : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://example.com", 0),
            Arguments.of("https://example.com/login", 1),
            Arguments.of("https://secure-login.example.com", 2),
            Arguments.of("https://secure.example.com/login/update", 3),
            Arguments.of("https://wachtwoord:login@example.com", 2),
            Arguments.of("https://gebruiker:wachtwoord@example.com", 1),
            Arguments.of("https://login.example.com/login/login", 1),
            Arguments.of("https://LOGIN.example.com/Secure", 2),
            Arguments.of("https://example.com/login2update", 2),
            Arguments.of("https://example.com\\login", 1),
            Arguments.of("http://203.0.113.5/login", 1),
            Arguments.of("https://example.com/?next=login#update", 0),
            Arguments.of("https://example.com/loginpagina", 0),
            Arguments.of("https://happy.example.com/application", 0)
        )
    }

    class Explanations : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of(
                "https://example.com",
                "Geen enkele link in de email bevat een verdacht woord in de naam van de website, het pad of de gebruikersgegevens."
            ),
            Arguments.of(
                "https://example.com/login",
                "Een link in de email bevat 1 verdacht woord (login) in de naam van de website, het pad of de gebruikersgegevens."
            ),
            Arguments.of(
                "https://wachtwoord@secure-login.example.com/update",
                "Een link in de email bevat 4 verdachte woorden (wachtwoord, secure, login, update) in de naam van de website, het pad of de gebruikersgegevens."
            )
        )
    }
}
