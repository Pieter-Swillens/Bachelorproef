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

@DisplayName("Given an extractor to determine the difference between Date and the oldest Received timestamp")
class VerschilTussenDateEnOudsteReceivedTijdstempelTest {

    private val extractor = VerschilTussenDateEnOudsteReceivedTijdstempel
    private val verzendDatum = Instant.parse("2026-07-07T12:00:00Z")

    @Test
    fun `then the extractor identifies itself as B5`() {
        assertThat(extractor.id).isEqualTo(DetectiekenmerkId.B5_VERSCHIL_TUSSEN_DATE_EN_OUDSTE_RECEIVED_TIJDSTEMPEL)
    }

    @ParameterizedTest
    @ArgumentsSource(UrenVerschillen::class)
    fun `then the difference is measured in hours, positive when Date precedes the registration`(
        registratie: String,
        verwachteUren: Double
    ) {
        assertThat(meet(verzendDatum, Instant.parse(registratie)).waarde).isEqualTo(verwachteUren)
    }

    @Test
    fun `then the oldest timestamp is used, regardless of the order of the headers`() {
        val result = meet(
            verzendDatum,
            Instant.parse("2026-07-07T18:00:00Z"),
            Instant.parse("2026-07-07T13:00:00Z"),
            null,
            Instant.parse("2026-07-07T15:00:00Z")
        )

        assertThat(result.waarde).isEqualTo(1.0)
    }

    @Test
    fun `then the result cannot be determined without a Date`() {
        val result = evaluate(null, Instant.parse("2026-07-07T13:00:00Z"))

        assertThat(result).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined without Received headers`() {
        assertThat(evaluate(verzendDatum)).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @Test
    fun `then the result cannot be determined when no Received header has a readable timestamp`() {
        assertThat(evaluate(verzendDatum, null)).isEqualTo(ExtractieResult.NietBepaalbaar)
    }

    @ParameterizedTest
    @ArgumentsSource(Vergelijkingen::class)
    fun `then the bewijs explains the measurement in everyday language`(registratie: String, vergelijking: String) {
        val result = meet(verzendDatum, Instant.parse(registratie))

        assertThat(result.bewijs).isEqualTo(
            "De verzenddatum die de afzender opgaf, $vergelijking het moment waarop de email voor het eerst onderweg werd geregistreerd."
        )
    }

    private fun meet(verzendDatum: Instant?, vararg tijdstippen: Instant?) =
        evaluate(verzendDatum, *tijdstippen) as ExtractieResult.Gemeten

    private fun evaluate(verzendDatum: Instant?, vararg tijdstippen: Instant?): ExtractieResult {
        val snapshot = EmailSnapshotTestBuilder()
            .with(receivedHeaders = tijdstippen.mapIndexed { index, tijdstip ->
                ReceivedHeader.from("from mail$index.example.com by mx.example.com", tijdstip)
            })
            .build()
            .copy(verzendDatum = verzendDatum)

        return extractor.evaluate(Email.fromSnapshot(snapshot))
    }

    class UrenVerschillen : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("2026-07-07T12:00:00Z", 0.0),
            Arguments.of("2026-07-07T13:30:00Z", 1.5),
            Arguments.of("2026-07-09T12:00:00Z", 48.0),
            Arguments.of("2026-07-07T10:00:00Z", -2.0)
        )
    }

    class Vergelijkingen : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> = Stream.of(
            Arguments.of("2026-07-07T12:00:30Z", "komt overeen met"),
            Arguments.of("2026-07-07T12:01:00Z", "ligt 1 minuut vóór"),
            Arguments.of("2026-07-07T12:45:00Z", "ligt 45 minuten vóór"),
            Arguments.of("2026-07-07T13:00:00Z", "ligt 1 uur vóór"),
            Arguments.of("2026-07-09T11:00:00Z", "ligt 47 uur vóór"),
            Arguments.of("2026-07-09T12:00:00Z", "ligt 2 dagen vóór"),
            Arguments.of("2026-07-07T10:00:00Z", "ligt 2 uur ná")
        )
    }
}
