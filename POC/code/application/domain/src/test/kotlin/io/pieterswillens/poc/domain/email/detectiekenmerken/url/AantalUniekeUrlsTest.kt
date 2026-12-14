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

@DisplayName("Given an extractor to determine the number of unique URLs")
class AantalUniekeUrlsTest {

    private val extractor = AantalUniekeUrls

    @Test
    fun `then the extractor identifies itself as C1`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.C1_AANTAL_UNIEKE_URLS)
    }

    @Test
    fun `then an email without URLs is measured as zero`() {
        val result = meet()

        assertThat(result.waarde).isEqualTo(0)
        assertThat(result.bewijs).isEqualTo("De email bevat geen links.")
    }

    @ParameterizedTest
    @ArgumentsSource(SameUrls::class)
    fun `then URLs that point to the same location are counted once`(eerste: String, tweede: String) {
        assertThat(meet(eerste, tweede).waarde).isEqualTo(1)
    }

    @ParameterizedTest
    @ArgumentsSource(DifferentUrls::class)
    fun `then URLs that point to different locations are counted separately`(eerste: String, tweede: String) {
        assertThat(meet(eerste, tweede).waarde).isEqualTo(2)
    }

    @Test
    fun `then the bewijs explains the measurement in everyday language`() {
        assertThat(meet("https://a.example.com").bewijs).isEqualTo("De email bevat 1 verschillende link.")
        assertThat(meet("https://a.example.com", "https://b.example.com").bewijs)
            .isEqualTo("De email bevat 2 verschillende links.")
    }

    private fun meet(vararg urls: String): ExtractieResult.Gemeten {
        val snapshot = EmailSnapshotTestBuilder()
            .with(urls = urls.map { Url.from(it) })
            .build()

        return extractor.evaluate(Email.fromSnapshot(snapshot)) as ExtractieResult.Gemeten
    }

    class SameUrls : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("https://example.com/pad", "https://example.com/pad"),
            Arguments.of("https://example.com/pad", "HTTPS://Example.COM/pad"),
            Arguments.of("https://example.com/pad#boven", "https://example.com/pad#onder"),
            Arguments.of("https://jan@Example.com", "https://jan@example.com")
        )
    }

    class DifferentUrls : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("http://example.com", "https://example.com"),
            Arguments.of("https://a.example.com", "https://b.example.com"),
            Arguments.of("https://example.com/Pad", "https://example.com/pad"),
            Arguments.of("https://example.com/?id=1", "https://example.com/?id=2"),
            Arguments.of("https://Jan@example.com", "https://jan@example.com")
        )
    }
}
