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

@DisplayName("Given an extractor to determine the maximum URL length")
class MaximaleUrlLengteTest {

    private val extractor = MaximaleUrlLengte

    @Test
    fun `then the extractor identifies itself as C2`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.C2_MAXIMALE_URL_LENGTE)
    }

    @Test
    fun `then the result cannot be determined without URLs`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(UrlLengtes::class)
    fun `then every character of the URL is counted`(url: String, verwachteLengte: Int) {
        assertThat((evaluate(url) as ExtractieResult.Gemeten).waarde).isEqualTo(verwachteLengte)
    }

    @Test
    fun `then the longest URL is measured, regardless of the order`() {
        val result = evaluate("https://a.be", "https://langer.example.com", "https://ab.be") as ExtractieResult.Gemeten

        assertThat(result.waarde).isEqualTo(26)
        assertThat(result.bewijs).isEqualTo("De langste link in de email telt 26 tekens.")
    }

    private fun evaluate(vararg urls: String): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(urls = urls.map { Url.from(it) })
            .build()

        return extractor.evaluate(Email.fromSnapshot(snapshot))
    }

    class UrlLengtes : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://a.be", 12),
            Arguments.of("https://a.be/pad", 16),
            Arguments.of("https://a.be/?id=1", 18),
            Arguments.of("https://a.be/#top", 17),
            Arguments.of("https://jan@a.be", 16)
        )
    }
}
