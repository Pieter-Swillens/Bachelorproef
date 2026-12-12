package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.EmailAdres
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

@DisplayName("Given an extractor to determine the number of digits in the from domain")
class AantalCijfersInFromDomeinTest {

    private val extractor = AantalCijfersInFromDomein

    @ParameterizedTest
    @ArgumentsSource(TestParams::class)
    fun `then extractor should report Gemeten with the number of digits`(
        fromEmail: EmailAdres,
        expectedWaarde: Int
    ) {
        val email = Email.fromSnapshot(
            EmailSnapshotTestBuilder()
                .with(fromEmail = fromEmail)
                .build()
        )

        val result = extractor.evaluate(email)

        assertThat(result).isInstanceOfSatisfying(ExtractieResult.Gemeten::class.java) { assertThat(it.waarde).isEqualTo(expectedWaarde) }
    }

    @Test
    fun `then the bewijs names the from domein and what was measured`() {
        val email = Email.fromSnapshot(
            EmailSnapshotTestBuilder().with(fromEmail = EmailAdres.from("info@h0gent.be")).build()
        )

        val result = extractor.evaluate(email) as ExtractieResult.Gemeten

        assertThat(result.bewijs).isEqualTo("Het domein van de afzender (h0gent.be) bevat 1 cijfer.")
    }

    class TestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(EmailAdres.from("info@hogent.be"), 0),
                Arguments.of(EmailAdres.from("info@hogent123.be"), 3),
                Arguments.of(EmailAdres.from("info@h0g3nt.be"), 2),
                Arguments.of(EmailAdres.from("info@123.456"), 6),
                Arguments.of(EmailAdres.from("info@localhost"), 0),
                Arguments.of(EmailAdres.from("info@server42.example123.com"), 5),
            )
        }
    }
}