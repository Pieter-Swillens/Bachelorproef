package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.testdoubles.email.MockRegistreerbaarDomeinService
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

@DisplayName("Given an extractor to check whether the from domein is a geldig registreerbaar domein")
class FromDomeinGeenGeldigRegistreerbaarDomeinTest {

    private val extractor = FromDomeinGeenGeldigRegistreerbaarDomein(MockRegistreerbaarDomeinService())

    @Nested
    internal inner class `when the from domein is a geldig registreerbaar domein` {

        @ParameterizedTest
        @ArgumentsSource(GeldigeDomeinenTestParams::class)
        fun `then extractor should report NietAfwijkend`(fromEmail: EmailAdres) {
            val result = extractor.evaluate(anEmailFrom(fromEmail))

            assertThat(result).isEqualTo(ExtractieResult.NietAfwijkend)
        }
    }

    @Nested
    internal inner class `when the from domein is not a geldig registreerbaar domein` {

        @ParameterizedTest
        @ArgumentsSource(OngeldigeDomeinenTestParams::class)
        fun `then extractor should report Afwijkend with the from adres as bewijs`(fromEmail: EmailAdres) {
            val result = extractor.evaluate(anEmailFrom(fromEmail))

            assertThat(result).isEqualTo(
                ExtractieResult.Afwijkend("De afzender van de email (${fromEmail.value}) gebruikt geen geldig registreerbaar domein: ${fromEmail.domeinnaam.value}")
            )
        }
    }

    @Nested
    internal inner class `when only the reply-to and return path have no geldig registreerbaar domein` {

        @Test
        fun `then extractor should report NietAfwijkend`() {
            val ongeldig = EmailAdres.from("info@localhost")
            val email = Email.fromSnapshot(
                EmailSnapshotTestBuilder()
                    .with(replyToEmail = ongeldig, returnPathEmail = ongeldig)
                    .build()
            )

            val result = extractor.evaluate(email)

            assertThat(result).isEqualTo(ExtractieResult.NietAfwijkend)
        }
    }

    private fun anEmailFrom(fromEmail: EmailAdres) = Email.fromSnapshot(
        EmailSnapshotTestBuilder()
            .with(fromEmail = fromEmail)
            .build()
    )

    class GeldigeDomeinenTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(EmailAdres.from("info@hogent.be")),
                Arguments.of(EmailAdres.from("info@student.hogent.be")),
            )
        }
    }

    class OngeldigeDomeinenTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(EmailAdres.from("sac@correios")),
                Arguments.of(EmailAdres.from("root@localhost")),
            )
        }
    }
}
