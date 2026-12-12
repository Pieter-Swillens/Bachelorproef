package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.EmailAdres
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.util.stream.Stream

@DisplayName("Given an extractor to determine the length of the from domein")
class LengteVanFromDomeinTest {

    private val extractor = LengteVanFromDomein

    @Nested
    internal inner class `when extracting the length of the from domein` {

        @ParameterizedTest
        @ArgumentsSource(TestParams::class)
        fun `then extractor should report Gemeten with the amount of characters`(fromEmail: EmailAdres, expectedWaarde: Int) {
            val email = Email.fromSnapshot(
                EmailSnapshotTestBuilder()
                    .with(fromEmail = fromEmail)
                    .build()
            )

            val result = extractor.evaluate(email)

            assertThat(result).isInstanceOfSatisfying(ExtractieResult.Gemeten::class.java) { assertThat(it.waarde).isEqualTo(expectedWaarde) }
        }
    }

    @Test
    fun `then the bewijs names the from domein and what was measured`() {
        val email = Email.fromSnapshot(
            EmailSnapshotTestBuilder().with(fromEmail = EmailAdres.from("info@hogent.be")).build()
        )

        val result = extractor.evaluate(email) as ExtractieResult.Gemeten

        assertThat(result.bewijs).isEqualTo("Het domein van de afzender (hogent.be) is 9 tekens lang.")
    }

    class TestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(EmailAdres.from("info@hogent.be"), 9),
                Arguments.of(EmailAdres.from("een.heel.lang.lokaal.deel@hogent.be"), 9),
                Arguments.of(EmailAdres.from("info@student.hogent.be"), 17),
                Arguments.of(EmailAdres.from("root@localhost"), 9),
                Arguments.of(EmailAdres.from("info@яндекс.com"), 10),
                Arguments.of(EmailAdres.from("info@xn--d1acpjx3f.com"), 10),
            )
        }
    }
}