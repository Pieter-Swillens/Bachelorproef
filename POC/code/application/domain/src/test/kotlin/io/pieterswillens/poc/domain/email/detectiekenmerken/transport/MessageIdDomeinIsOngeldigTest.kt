package io.pieterswillens.poc.domain.email.detectiekenmerken.transport

import io.pieterswillens.poc.domain.email.Email
import io.pieterswillens.poc.domain.email.detectiekenmerken.ExtractieResult
import io.pieterswillens.poc.testdoubles.email.MockRegistreerbaarDomeinService
import io.pieterswillens.poc.testdoubles.email.testbuilders.EmailSnapshotTestBuilder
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

@DisplayName("Given an extractor to check whether the Message-ID domain is invalid")
class MessageIdDomeinIsOngeldigTest {

    private val registreerbaarDomeinService = MockRegistreerbaarDomeinService()
    private val extractor = MessageIdDomeinIsOngeldig(registreerbaarDomeinService)

    @Nested
    internal inner class `when the Message-ID domain is valid` {

        @ParameterizedTest
        @ArgumentsSource(GeldigDomeinExamplesTestParams::class)
        fun `then extractor should report NietAfwijkend`(email: Email) {
            val result = extractor.evaluate(email)

            assertThat(result).isEqualTo(ExtractieResult.NietAfwijkend)
        }
    }

    @Nested
    internal inner class `when the Message-ID domain is invalid` {

        @ParameterizedTest
        @ArgumentsSource(OngeldigDomeinExamplesTestParams::class)
        fun `then extractor should report Afwijkend`(email: Email) {
            val result = extractor.evaluate(email)

            assertThat(result)
                .isInstanceOf(ExtractieResult.Afwijkend::class.java)
        }
    }

    @Nested
    internal inner class `when the Message-ID is incorrectly structured` {

        @ParameterizedTest
        @ArgumentsSource(OngeldigOpgebouwdExamplesTestParams::class)
        fun `then extractor should report NietBepaalbaar`(email: Email) {
            val result = extractor.evaluate(email)

            assertThat(result).isEqualTo(ExtractieResult.NietBepaalbaar)
        }
    }

    class GeldigDomeinExamplesTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@hogent.be>")).build())),
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@example.com>")).build())),
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@mail.hogent.be>")).build())),
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@HOGENT.BE>")).build()))
            )
        }
    }

    class OngeldigDomeinExamplesTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@localhost>")).build())), // Geen publiek suffix
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@com>")).build())) // Domein bestaat enkel uit een publiek suffix
            )
        }
    }

    class OngeldigOpgebouwdExamplesTestParams : ArgumentsProvider {
        override fun provideArguments(
            parameters: ParameterDeclarations,
            context: ExtensionContext
        ): Stream<out Arguments> {
            return Stream.of(
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("123@hogent.be")).build())), // Hoekhaken ontbreken
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@>")).build())), // Domein ontbreekt
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123hogent.be>")).build())), // @ ontbreekt
                Arguments.of(Email.fromSnapshot(EmailSnapshotTestBuilder().with(emailMessageId = EmailMessageId.from("<123@@hogent.be>")).build())) // Meerdere @-tekens
            )
        }
    }

}
