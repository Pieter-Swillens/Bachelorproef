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

@DisplayName("Given an extractor to determine how many different alfabetten are present in the from domein")
class TekensUitMeerdereAlfabettenInFromDomeinTest {

    private val extractor = TekensUitMeerdereAlfabettenInFromDomein

    @Nested
    internal inner class `when the from domein is written in a single alfabet` {

        @ParameterizedTest
        @ArgumentsSource(EenAlfabetTestParams::class)
        fun `then extractor should report Gemeten with waarde 1`(domeinnaam: String) {
            val result = extractor.evaluate(anEmailFrom("info@$domeinnaam"))

            assertThat(result).isInstanceOfSatisfying(ExtractieResult.Gemeten::class.java) { assertThat(it.waarde).isEqualTo(1) }
        }
    }

    @Nested
    internal inner class `when the from domein contains characters from multiple alfabetten` {

        @ParameterizedTest
        @ArgumentsSource(MeerdereAlfabettenTestParams::class)
        fun `then extractor should report Gemeten with the amount of different alfabetten`(domeinnaam: String, expectedWaarde: Int) {
            val result = extractor.evaluate(anEmailFrom("info@$domeinnaam"))

            assertThat(result).isInstanceOfSatisfying(ExtractieResult.Gemeten::class.java) { assertThat(it.waarde).isEqualTo(expectedWaarde) }
        }
    }

    @Nested
    internal inner class `when other parts of the email contain a different alfabet` {

        @Test
        fun `then only the from domein is taken into account`() {
            val cyrillisch = EmailAdres.from("info@почта.рф")
            val email = Email.fromSnapshot(
                EmailSnapshotTestBuilder()
                    .with(
                        fromEmail = EmailAdres.from("инфо@student.hogent.be"),
                        replyToEmail = cyrillisch,
                        returnPathEmail = cyrillisch,
                    )
                    .build()
            )

            val result = extractor.evaluate(email)

            assertThat(result).isInstanceOfSatisfying(ExtractieResult.Gemeten::class.java) { assertThat(it.waarde).isEqualTo(1) }
        }
    }

    @Nested
    internal inner class `when the from domein contains no letters` {

        @Test
        fun `then extractor should report NietBepaalbaar`() {
            val result = extractor.evaluate(anEmailFrom("info@[192.168.0.1]"))

            assertThat(result).isEqualTo(ExtractieResult.NietBepaalbaar)
        }
    }

    private fun anEmailFrom(emailAdres: String) = Email.fromSnapshot(
        EmailSnapshotTestBuilder()
            .with(fromEmail = EmailAdres.from(emailAdres))
            .build()
    )

    @Test
    fun `then the bewijs names the from domein and what was measured`() {
        val email = Email.fromSnapshot(
            EmailSnapshotTestBuilder().with(fromEmail = EmailAdres.from("info@hogеnt.be")).build()
        )

        val result = extractor.evaluate(email) as ExtractieResult.Gemeten

        assertThat(result.bewijs).isEqualTo("Het domein van de afzender (hogеnt.be) gebruikt tekens uit 2 alfabetten: Latin, Cyrillic.")
    }

    class EenAlfabetTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of("student.hogent.be"),
                Arguments.of("mijn-bank24.be"),
                Arguments.of("café-zürich.ch"),
                Arguments.of("почта.рф"),
                Arguments.of("xn--80a1acny.xn--p1ai"),
            )
        }
    }

    class MeerdereAlfabettenTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of("p\u0430ypal.com", 2), // Cyrillische а
                Arguments.of("g\u03BF\u03BFgle.com", 2), // Griekse ο
                Arguments.of("p\u0430yp\u03B1l.com", 3), // Cyrillische а en Griekse α
                Arguments.of("login.p\u0430ypal.example", 2),
                Arguments.of("яндекс.com", 2),
                Arguments.of("xn--pypal-4ve.com", 2), // punycode van pаypal.com
                Arguments.of("XN--PYPAL-4VE.COM", 2),
            )
        }
    }
}
