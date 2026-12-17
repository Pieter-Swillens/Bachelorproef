package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailDisplayName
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

@DisplayName("Given an extractor to check whether DisplayName differs from domain")
class DisplayNameWijktAfVanAdresTest {

    private val extractor = DisplayNameWijktAfVanAdres

    @Nested
    internal inner class `when the displayname of the sender can be found in the email adress` {

        private lateinit var result: ExtractieResult

        fun setUp(displayName: EmailDisplayName, emailAdres: EmailAdres) {
            val email = Email.fromSnapshot(
                anEmailSnapshot.copy(
                    fromEmail = emailAdres,
                    displayName = displayName
                )
            )

            result = extractor.evaluate(email)
        }

        @ParameterizedTest
        @ArgumentsSource(ValidExamplesTestParams::class)
        fun `then extractor should report NietAfwijkend`(displayName: EmailDisplayName, emailAdres: EmailAdres) {
            setUp(displayName, emailAdres)

            assertThat(result).isEqualTo(ExtractieResult.NietAfwijkend)
        }

    }

    @Nested
    internal inner class `when the displayname of the sender cannot be found in the email adress` {
        val email = Email.fromSnapshot(
            anEmailSnapshot.copy(
                fromEmail = EmailAdres.from("pieter.swillens@student.hogent.be"),
                displayName = EmailDisplayName.from("John Doe")
            )
        )

        @Test
        fun `then extractor should report Afwijkend`() {
            val result = extractor.evaluate(email)

            assertThat(result).isInstanceOfSatisfying(ExtractieResult.Afwijkend::class.java) {
                assertThat(it.bewijs).isEqualTo("De naam van de afzender (${email.displayName!!.value}) komt niet voor in het gebruikte email adres: ${email.fromEmail.value}")
            }
        }

    }

    @Nested
    internal inner class `when the displayname contains capitals, accents or initials` {

        private fun evaluate(displayName: String, emailAdres: String) = extractor.evaluate(
            Email.fromSnapshot(
                anEmailSnapshot.copy(
                    fromEmail = EmailAdres.from(emailAdres),
                    displayName = EmailDisplayName.from(displayName)
                )
            )
        )

        @Test
        fun `then a name in capitals is found`() {
            assertThat(evaluate("PIETER SWILLENS", "pieter.swillens@student.hogent.be")).isEqualTo(ExtractieResult.NietAfwijkend)
        }

        @Test
        fun `then accents are ignored`() {
            assertThat(evaluate("Piéter", "pieter@student.hogent.be")).isEqualTo(ExtractieResult.NietAfwijkend)
        }

        @Test
        fun `then a fragment of a word is not a match`() {
            assertThat(evaluate("GitHub", "submit@example.com")).isInstanceOf(ExtractieResult.Afwijkend::class.java)
        }

        @Test
        fun `then a single initial is not a match`() {
            assertThat(evaluate("John E. Doe", "pieter@student.hogent.be")).isInstanceOf(ExtractieResult.Afwijkend::class.java)
        }
    }

    @Nested
    internal inner class `when no displayname is present` {
        val email = Email.fromSnapshot(
            anEmailSnapshot.copy(
                fromEmail = EmailAdres.from("pieter.swillens@student.hogent.be"),
                displayName = null
            )
        )

        @Test
        fun `then extractor should report NietBepaalbaar`() {
            val result = extractor.evaluate(email)

            assertThat(result).isEqualTo(ExtractieResult.NietBepaalbaar)
        }
    }

    private val anEmailSnapshot = EmailSnapshotTestBuilder()
        .with(
            fromEmail = EmailAdres.from("pieter.swillens@student.hogent.be"),
            displayName = EmailDisplayName.from("Pieter Swillens")
        )
        .build()

    class ValidExamplesTestParams: ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(EmailDisplayName.from("Pieter Swillens"), EmailAdres.from("pieter.swillens@student.hogent.be")),
                Arguments.of(EmailDisplayName.from("Pieter Swillens"), EmailAdres.from("pieter_swillens@student.hogent.be")),
                Arguments.of(EmailDisplayName.from("Pieter Swillens"), EmailAdres.from("pieterswillens@student.hogent.be")),
                Arguments.of(EmailDisplayName.from("Pieter Swillens"), EmailAdres.from("swillens.pieter@student.hogent.be")),
                Arguments.of(EmailDisplayName.from("Pieter Swillens"), EmailAdres.from("PiEtErSWIlleNs@student.hogent.be")),
                Arguments.of(EmailDisplayName.from("Pieter Swillens"), EmailAdres.from("pieter11swillens@student.hogent.be")),
                Arguments.of(EmailDisplayName.from("Pieter Swillens"), EmailAdres.from("p.iet.erswil.len.s@student.hogent.be")),
                Arguments.of(EmailDisplayName.from("Pieter Swillens"), EmailAdres.from("pswillens@student.hogent.be")),
            )
        }
    }
}
