package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.DetectiekenmerkId
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.ReceivedHeader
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
import kotlin.time.Instant

@DisplayName("Given an extractor to determine whether the Received timestamps are not monotonic")
class ReceivedTijdstempelsZijnNietMonotoonTest {

    private val extractor = ReceivedTijdstempelsZijnNietMonotoon

    @Test
    fun `then the extractor identifies itself as B6`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.B6_RECEIVED_TIJDSTEMPELS_ZIJN_NIET_MONOTOON)
    }

    @Test
    fun `then timestamps that increase towards the receiver are not deviating`() {
        val result = evaluate("12:10:00", "12:05:00", "12:05:00", "12:00:00")

        assertThat(result).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then a step back of at most five minutes is tolerated as a clock difference`() {
        assertThat(evaluate("12:00:00", "12:05:00")).isEqualTo(ExtractieResult.NietAfwijkend)
    }

    @Test
    fun `then a step back of more than five minutes is deviating`() {
        assertThat(evaluate("12:00:00", "12:05:01")).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then headers without a readable timestamp are skipped`() {
        assertThat(evaluate("12:00:00", null, "12:30:00")).isInstanceOf(ExtractieResult.Afwijkend::class.java)
    }

    @Test
    fun `then the result cannot be determined without Received headers`() {
        assertThat(evaluate()).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined with only one readable timestamp`() {
        assertThat(evaluate("12:00:00", null)).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(Terugvallen::class)
    fun `then the bewijs explains the deviation in everyday language`(later: String, eerder: String, duur: String) {
        val result = evaluate(later, eerder) as ExtractieResult.Afwijkend

        assertThat(result.bewijs).isEqualTo(
            "De tijdstippen die onderweg werden geregistreerd, kloppen niet: " +
                "een latere stap is $duur vroeger gedateerd dan de stap ervoor."
        )
    }

    @Test
    fun `then the bewijs names the largest step back`() {
        val result = evaluate("11:00:00", "11:10:00", "12:00:00") as ExtractieResult.Afwijkend

        assertThat(result.bewijs).contains("50 minuten")
    }

    private fun evaluate(vararg tijden: String?): ExtractieResult {
        val headers = tijden.mapIndexed { index, tijd ->
            ReceivedHeader.from(
                "from mail$index.example.com by mx.example.com",
                tijd?.let { Instant.parse("2026-07-07T${it}Z") }
            )
        }
        val snapshot = EmailSnapshotTestBuilder().with(receivedHeaders = headers).build()

        return extractor.evaluate(Email.fromSnapshot(snapshot))
    }

    class Terugvallen : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("12:00:00", "12:13:45", "13 minuten"),
            Arguments.of("12:00:00", "15:00:00", "3 uur")
        )
    }
}
