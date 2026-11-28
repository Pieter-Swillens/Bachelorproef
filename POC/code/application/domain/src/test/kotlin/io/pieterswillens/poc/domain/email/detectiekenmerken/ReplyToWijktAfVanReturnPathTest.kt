package io.pieterswillens.poc.domain.email.detectiekenmerken

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.testdoubles.email.MockRegistreerbaarDomeinService
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
import io.pieterswillens.poc.vocabulary.EmailAdres
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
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

@DisplayName("Given an extractor to check whether ReplyTo and Return-Path headers refer to the same organisation")
class ReplyToWijktAfVanReturnPathTest {

    private val registreerbaarDomeinService = MockRegistreerbaarDomeinService()
    private val extractor = ReplyToWijktAfVanReturnPath(registreerbaarDomeinService)

    @Nested
    internal inner class `when registreerbaar domein in Reply-To header is the same as the one in the Return-Path header`{

        private lateinit var result: ExtractieResult

        fun setUp(email: Email) {
            result = extractor.evaluate(email)
        }

        @ParameterizedTest
        @ArgumentsSource(NietAfwijkendExamplesTestParams::class)
        fun `then extractor should report NietAfwijkend`(email: Email) {
            setUp(email)

            assertThat(result).isEqualTo(ExtractieResult.NietAfwijkend)
        }
    }

    @Nested
    internal inner class `when registreerbaar domein in ReplyTo header is not the same as the one in the ReturnPath header`{

        private lateinit var result: ExtractieResult
        private val email = Email.fromSnapshot(
            EmailSnapshotTestBuilder().with(
                replyToEmail = EmailAdres.from("test@valid.com"),
                returnPathEmail = EmailAdres.from("test@phishing.com")
            ).build()
        )

        @BeforeEach
        fun setUp() {
            result = extractor.evaluate(email)
        }

        @Test
        fun `then extractor should report Afwijkend and provide evidence for the inconsistency`() {
            assertThat(result).isInstanceOfSatisfying(ExtractieResult.Afwijkend::class.java) {
                assertThat(it.bewijs).isEqualTo("Het adres van de ontvanger van een antwoord (${email.replyToEmail}) komt niet overeen met de ontvanger van de foutmelding indien het de email niet afgeleverd kan worden (${email.returnPath}).")
            }
        }
    }

    @Nested
    internal inner class `when necessary data to evaluate condition is missing or invalid`{

        private lateinit var result: ExtractieResult

        fun setUp(email: Email) {
            result = extractor.evaluate(email)
        }

        @ParameterizedTest
        @ArgumentsSource(NietBepaalbareExamplesTestParams::class)
        fun `then extractor should report NietBepaalbaar`(email: Email) {
            setUp(email)

            assertThat(result).isEqualTo(ExtractieResult.NietBepaalbaar)
        }
    }

    class NietAfwijkendExamplesTestParams: ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            replyToEmail = EmailAdres.from("test@email.be"),
                            returnPathEmail = EmailAdres.from("test@email.be")
                        ).build()
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            replyToEmail = EmailAdres.from("test@email.be"),
                            returnPathEmail = EmailAdres.from("nogeentest@email.be")
                        ).build()
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            replyToEmail = EmailAdres.from("test@email.be"),
                            returnPathEmail = EmailAdres.from("test@subdomein.email.be")
                        ).build()
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            replyToEmail = EmailAdres.from("test@EMAIL.be"),
                            returnPathEmail = EmailAdres.from("test@email.BE")
                        ).build()
                    )
                ),
            )
        }
    }

    class NietBepaalbareExamplesTestParams: ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            replyToEmail = EmailAdres.from("test@localhost"),
                            returnPathEmail = EmailAdres.from("test@email.be")
                        ).build()
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            replyToEmail = EmailAdres.from("test@email.be"),
                            returnPathEmail = EmailAdres.from("test@localhost")
                        ).build()
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            replyToEmail = EmailAdres.from("test@email!be"),
                            returnPathEmail = EmailAdres.from("test@email.be")
                        ).build()
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().with(
                            replyToEmail = EmailAdres.from("test@email.be"),
                            returnPathEmail = EmailAdres.from("test@email!be")
                        ).build()
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().build()
                            .copy(
                            replyToEmail = null,
                            returnPathEmail = EmailAdres.from("test@email!be")
                        )
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().build()
                            .copy(
                            replyToEmail = EmailAdres.from("test@email.be"),
                            returnPathEmail = null
                        )
                    )
                ),
                Arguments.of(
                    Email.fromSnapshot(
                        EmailSnapshotTestBuilder().build()
                            .copy(
                                replyToEmail = null,
                                returnPathEmail = null
                            )
                    )
                )
            )
        }
    }
}