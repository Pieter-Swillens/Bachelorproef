package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.testdoubles.email.MockRegistreerbaarDomeinService
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.EmailAdres
import io.pieterswillens.poc.vocabulary.EmailMessageId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.extension.ExtensionContext
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.ArgumentsProvider
import org.junit.jupiter.params.provider.ArgumentsSource
import org.junit.jupiter.params.support.ParameterDeclarations
import java.util.stream.Stream

@DisplayName("Given an extractor to check whether the Message-ID domain differs from the From domain")
class MessageIdDomeinWijktAfVanFromDomeinTest {

    private val registreerbaarDomeinService = MockRegistreerbaarDomeinService()
    private val extractor = MessageIdDomeinWijktAfVanFromDomein(registreerbaarDomeinService)

    @Nested
    internal inner class `when the registrable domains are the same` {

        @ParameterizedTest
        @ArgumentsSource(NietAfwijkendExamplesTestParams::class)
        fun `then extractor should report NietAfwijkend`(email: Email) {
            val result = extractor.evaluate(email)

            assertThat(result).isEqualTo(ExtractieResult.NietAfwijkend)
        }
    }

    @Nested
    internal inner class `when the registrable domains are different` {

        @ParameterizedTest
        @ArgumentsSource(AfwijkendExamplesTestParams::class)
        fun `then extractor should report Afwijkend`(email: Email) {
            val result = extractor.evaluate(email)

            assertThat(result).isInstanceOf(ExtractieResult.Afwijkend::class.java)
        }
    }

    @Nested
    internal inner class `when necessary data to evaluate condition is missing or invalid` {

        @ParameterizedTest
        @ArgumentsSource(NietBepaalbareExamplesTestParams::class)
        fun `then extractor should report NietBepaalbaar`(email: Email) {
            val result = extractor.evaluate(email)

            assertThat(result).isEqualTo(ExtractieResult.NietBepaalbaar)
        }
    }

    class NietAfwijkendExamplesTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                // Exact hetzelfde domein
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            fromEmail = EmailAdres.from("test@hogent.be"),
                            emailMessageId = EmailMessageId.from("<123@hogent.be>")
                        ).build()
                    )
                ),

                // Message-ID gebruikt een subdomein
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            fromEmail = EmailAdres.from("test@hogent.be"),
                            emailMessageId = EmailMessageId.from("<123@mail.hogent.be>")
                        ).build()
                    )
                ),

                // Message-ID gebruikt een ander subdomein
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            fromEmail = EmailAdres.from("test@hogent.be"),
                            emailMessageId = EmailMessageId.from("<123@smtp.hogent.be>")
                        ).build()
                    )
                ),

                // Hoofdletters maken geen verschil
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            fromEmail = EmailAdres.from("test@HOGENT.be"),
                            emailMessageId = EmailMessageId.from("<123@mail.HOGENT.BE>")
                        ).build()
                    )
                ),

                // Verschillende subdomeinen, zelfde registreerbaar domein
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            fromEmail = EmailAdres.from("test@student.hogent.be"),
                            emailMessageId = EmailMessageId.from("<123@mail.hogent.be>")
                        ).build()
                    )
                )
            )
        }
    }

    class AfwijkendExamplesTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            fromEmail = EmailAdres.from("test@hogent.be"),
                            emailMessageId = EmailMessageId.from("<123@example.com>")
                        ).build()
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            fromEmail = EmailAdres.from("test@hogent.be"),
                            emailMessageId = EmailMessageId.from("<123@mailprovider.com>")
                        ).build()
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            fromEmail = EmailAdres.from("test@example.com"),
                            emailMessageId = EmailMessageId.from("<123@hogent.be>")
                        ).build()
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            fromEmail = EmailAdres.from("test@hogent.be"),
                            emailMessageId = EmailMessageId.from("<123@phishing.com>")
                        ).build()
                    )
                )
            )
        }
    }

    class NietBepaalbareExamplesTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                // Ongeldig From-domein
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            fromEmail = EmailAdres.from("test@localhost"),
                            emailMessageId = EmailMessageId.from("<123@hogent.be>")
                        ).build()
                    )
                ),

                // Ongeldig Message-ID-domein
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            fromEmail = EmailAdres.from("test@hogent.be"),
                            emailMessageId = EmailMessageId.from("<123@localhost>")
                        ).build()
                    )
                )
            )
        }
    }
}
